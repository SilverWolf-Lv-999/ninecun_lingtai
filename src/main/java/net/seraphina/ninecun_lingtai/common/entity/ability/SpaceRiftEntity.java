package net.seraphina.ninecun_lingtai.common.entity.ability;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.seraphina.ninecun_lingtai.common.ability.SpaceRiftTerrain;
import net.seraphina.ninecun_lingtai.common.network.ModNetwork;
import net.seraphina.ninecun_lingtai.common.network.packet.SpaceRiftTransitPacket;
import net.seraphina.ninecun_lingtai.utility.SpaceRiftGeometryUtility;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

public final class SpaceRiftEntity extends Entity implements IEntityAdditionalSpawnData {
    private static final String SOURCE_DIMENSION_KEY = "SourceDimension";
    private static final String TARGET_DIMENSION_KEY = "TargetDimension";
    private static final String SOURCE_X_KEY = "SourceX";
    private static final String SOURCE_Y_KEY = "SourceY";
    private static final String SOURCE_Z_KEY = "SourceZ";
    private static final String TARGET_X_KEY = "TargetX";
    private static final String TARGET_Y_KEY = "TargetY";
    private static final String TARGET_Z_KEY = "TargetZ";
    private static final String DIRECTION_X_KEY = "DirectionX";
    private static final String DIRECTION_Y_KEY = "DirectionY";
    private static final String DIRECTION_Z_KEY = "DirectionZ";
    private static final String AGE_KEY = "Age";
    private static final String TELEPORT_COOLDOWN_KEY = "ninecun_lingtai:space_rift_cooldown";
    private static final int LIFETIME_TICKS = 200;
    private static final TicketType<UUID> TICKET = TicketType.create("ninecun_space_rift", UUID::compareTo, 1200);

    private ResourceLocation sourceDimension;
    private ResourceLocation targetDimension;
    private Vec3 sourcePosition = Vec3.ZERO;
    private Vec3 targetPosition = Vec3.ZERO;
    private Vec3 direction = new Vec3(0.0D, 0.0D, 1.0D);
    private int age;
    private boolean forced;
    private SpaceRiftTerrain terrain;
    private SpaceRiftTerrain sourceTerrain;
    private final Map<UUID, Approach> approaches = new HashMap<>();
    private final byte[][] outgoingChunks = new byte[9][];

    private static final class Approach {
        Vec3 previousEye;
        int lastSeen;
        int nextChunk;
    }

    public SpaceRiftTerrain terrain() {
        return this.terrain;
    }

    public void setTerrain(SpaceRiftTerrain terrain, SpaceRiftTerrain sourceTerrain) {
        this.terrain = terrain;
        this.sourceTerrain = sourceTerrain;
    }

    public SpaceRiftTerrain sourceTerrain() {
        return sourceTerrain;
    }

    public ResourceLocation targetDimension() {
        return targetDimension;
    }

    public SpaceRiftEntity(EntityType<? extends SpaceRiftEntity> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setInvulnerable(true);
    }

    public void initialize(
            ResourceLocation sourceDimension,
            ResourceLocation targetDimension,
            Vec3 sourcePosition,
            Vec3 targetPosition,
            Vec3 direction
    ) {
        this.sourceDimension = sourceDimension;
        this.targetDimension = targetDimension;
        this.sourcePosition = sourcePosition;
        this.targetPosition = targetPosition;
        this.direction = normalize(direction);
        this.setYRot((float) Math.toDegrees(Math.atan2(-this.direction.x, this.direction.z)));
        this.setXRot((float) Math.toDegrees(Math.asin(-this.direction.y)));
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
    }

    public Vec3 getRiftDirection() {
        return this.direction;
    }

    public Vec3 getRiftDestination() {
        return this.targetPosition;
    }

    public float getProgress(float partialTick) {
        return Math.min(1.0F, (this.age + partialTick) / (float) LIFETIME_TICKS);
    }

    @Override
    public void tick() {
        super.tick();
        this.noPhysics = true;
        this.setNoGravity(true);
        if (this.level().isClientSide) {
            this.age++;
            return;
        }
        if (this.level() instanceof ServerLevel serverLevel && targetDimension != null) updatePassage(serverLevel);
        this.age++;
        if (this.age >= LIFETIME_TICKS) {
            discard();
        }
    }

    private void updatePassage(ServerLevel from) {
        ServerLevel to = from.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, targetDimension));
        if (to == null) return;
        Vec3 normal = direction.reverse();
        Vec3 center = position().add(SpaceRiftGeometryUtility.centerOffset(normal));
        for (ServerPlayer player : from.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(16))) {
            Approach approach = approaches.computeIfAbsent(player.getUUID(), key -> new Approach());
            approach.lastSeen = age;
            Vec3 eye = player.getEyePosition();
            Vec3 previous = approach.previousEye;
            if (Math.abs(eye.subtract(center).dot(normal)) > 1.0E-8) approach.previousEye = eye;
            if (eye.distanceToSqr(center) <= 100 && approach.nextChunk < 9) {
                prefetch(player, to, approach);
            }
            long now = from.getServer().overworld().getGameTime();
            if (previous == null || player.getPersistentData().getLong(TELEPORT_COOLDOWN_KEY) > now
                    || !SpaceRiftGeometryUtility.crosses(previous, eye, center, normal, age)) continue;
            Vec3 arrival = SpaceRiftGeometryUtility.mapPosition(player.position(), sourcePosition, targetPosition);
            var bounds = player.getBoundingBox().move(arrival.subtract(player.position()));
            if (bounds.minY < to.getMinBuildHeight() || bounds.maxY > to.getMaxBuildHeight()
                    || !to.getWorldBorder().isWithinBounds(bounds)
                    || !to.hasChunksAt(BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ),
                            BlockPos.containing(bounds.maxX, bounds.maxY, bounds.maxZ))
                    || !to.noCollision(player, bounds)) continue;
            ModNetwork.sendRiftTransit(player, new SpaceRiftTransitPacket(getUUID(), targetDimension,
                    SpaceRiftTransitPacket.Stage.CROSSING, null));
            Vec3 motion = player.getDeltaMovement();
            player.teleportTo(to, arrival.x, arrival.y, arrival.z, player.getYRot(), player.getXRot());
            if (player.serverLevel() != to) continue;
            player.setDeltaMovement(motion);
            player.getPersistentData().putLong(TELEPORT_COOLDOWN_KEY, now + 2);
            ModNetwork.sendRiftTransit(player, new SpaceRiftTransitPacket(getUUID(), targetDimension,
                    SpaceRiftTransitPacket.Stage.ARRIVED, null));
            approach.previousEye = null;
        }
        approaches.values().removeIf(approach -> approach.lastSeen != age);
    }

    private void prefetch(ServerPlayer player, ServerLevel to, Approach approach) {
        ChunkPos center = new ChunkPos(BlockPos.containing(targetPosition));
        int index = approach.nextChunk;
        int cell = index == 0 ? 4 : index <= 4 ? index - 1 : index;
        int x = center.x + cell % 3 - 1;
        int z = center.z + cell / 3 - 1;
        if (to == player.serverLevel() && player.chunkPosition().getChessboardDistance(new ChunkPos(x, z)) <= 2) {
            approach.nextChunk++;
            return;
        }
        if (outgoingChunks[index] == null) {
            var chunk = to.getChunkSource().getChunkNow(x, z);
            if (chunk == null) return;
            outgoingChunks[index] = SpaceRiftTransitPacket.snapshot(new ClientboundLevelChunkWithLightPacket(
                    chunk, to.getLightEngine(), null, null));
        }
        approach.nextChunk++;
        if (outgoingChunks[index].length > 0) {
            ModNetwork.sendRiftTransit(player, new SpaceRiftTransitPacket(getUUID(), targetDimension,
                    SpaceRiftTransitPacket.Stage.CHUNK, outgoingChunks[index]));
        }
    }

    public void holdChunks(ServerLevel level, boolean value) {
        if (this.forced == value) return;
        ChunkPos center = this.chunkPosition();
        if (value) level.getChunkSource().addRegionTicket(TICKET, center, 2, this.getUUID());
        else level.getChunkSource().removeRegionTicket(TICKET, center, 2, this.getUUID());
        this.forced = value;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (this.forced && this.level() instanceof ServerLevel serverLevel) {
            holdChunks(serverLevel, false);
        }
        super.remove(reason);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void defineSynchedData() {
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        this.sourceDimension = ResourceLocation.tryParse(tag.getString(SOURCE_DIMENSION_KEY));
        this.targetDimension = ResourceLocation.tryParse(tag.getString(TARGET_DIMENSION_KEY));
        this.sourcePosition = new Vec3(tag.getDouble(SOURCE_X_KEY), tag.getDouble(SOURCE_Y_KEY), tag.getDouble(SOURCE_Z_KEY));
        this.targetPosition = new Vec3(tag.getDouble(TARGET_X_KEY), tag.getDouble(TARGET_Y_KEY), tag.getDouble(TARGET_Z_KEY));
        this.direction = normalize(new Vec3(tag.getDouble(DIRECTION_X_KEY), tag.getDouble(DIRECTION_Y_KEY), tag.getDouble(DIRECTION_Z_KEY)));
        this.age = Math.max(0, tag.getInt(AGE_KEY));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        tag.putString(SOURCE_DIMENSION_KEY, this.sourceDimension == null ? "minecraft:overworld" : this.sourceDimension.toString());
        tag.putString(TARGET_DIMENSION_KEY, this.targetDimension == null ? "minecraft:overworld" : this.targetDimension.toString());
        tag.putDouble(SOURCE_X_KEY, this.sourcePosition.x);
        tag.putDouble(SOURCE_Y_KEY, this.sourcePosition.y);
        tag.putDouble(SOURCE_Z_KEY, this.sourcePosition.z);
        tag.putDouble(TARGET_X_KEY, this.targetPosition.x);
        tag.putDouble(TARGET_Y_KEY, this.targetPosition.y);
        tag.putDouble(TARGET_Z_KEY, this.targetPosition.z);
        tag.putDouble(DIRECTION_X_KEY, this.direction.x);
        tag.putDouble(DIRECTION_Y_KEY, this.direction.y);
        tag.putDouble(DIRECTION_Z_KEY, this.direction.z);
        tag.putInt(AGE_KEY, this.age);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void writeSpawnData(FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(this.sourceDimension);
        buffer.writeResourceLocation(this.targetDimension);
        buffer.writeDouble(this.sourcePosition.x);
        buffer.writeDouble(this.sourcePosition.y);
        buffer.writeDouble(this.sourcePosition.z);
        buffer.writeDouble(this.targetPosition.x);
        buffer.writeDouble(this.targetPosition.y);
        buffer.writeDouble(this.targetPosition.z);
        buffer.writeDouble(this.direction.x);
        buffer.writeDouble(this.direction.y);
        buffer.writeDouble(this.direction.z);
        buffer.writeVarInt(this.age);
        buffer.writeBoolean(this.terrain != null);
        if (this.terrain != null) {
            this.terrain.write(buffer);
            this.sourceTerrain.write(buffer);
        }
    }

    @Override
    public void readSpawnData(FriendlyByteBuf buffer) {
        this.sourceDimension = buffer.readResourceLocation();
        this.targetDimension = buffer.readResourceLocation();
        this.sourcePosition = new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        this.targetPosition = new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        this.direction = normalize(new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()));
        this.age = buffer.readVarInt();
        if (buffer.readBoolean()) {
            this.terrain = SpaceRiftTerrain.read(buffer);
            this.sourceTerrain = SpaceRiftTerrain.read(buffer);
        }
    }

    private static Vec3 normalize(Vec3 value) {
        return value.lengthSqr() < 1.0E-8D ? new Vec3(0.0D, 0.0D, 1.0D) : value.normalize();
    }
}
