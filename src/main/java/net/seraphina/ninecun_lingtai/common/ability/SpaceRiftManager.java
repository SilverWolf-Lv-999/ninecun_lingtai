package net.seraphina.ninecun_lingtai.common.ability;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.seraphina.ninecun_lingtai.ModMain;
import net.minecraft.world.phys.Vec3;
import net.seraphina.ninecun_lingtai.api.cultivation.CultivationRealm;
import net.seraphina.ninecun_lingtai.api.cultivation.CultivationStage;
import net.seraphina.ninecun_lingtai.common.entity.ability.SpaceRiftEntity;
import net.seraphina.ninecun_lingtai.common.network.ModNetwork;
import net.seraphina.ninecun_lingtai.common.network.packet.OpenSpaceRiftGuiPacket;
import net.seraphina.ninecun_lingtai.common.player.PlayerCultivationData;
import net.seraphina.ninecun_lingtai.common.realm.ThreeThousandRealmManager;
import net.seraphina.ninecun_lingtai.common.registry.ModEntityTypes;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = ModMain.MOD_ID)
public final class SpaceRiftManager {
    private static final Map<UUID, Pending> PENDING = new LinkedHashMap<>();
    private SpaceRiftManager() {
    }

    public static void sendScreen(ServerPlayer player) {
        if (!canUse(player)) {
            return;
        }
        Set<ResourceLocation> availableDimensionIds = new LinkedHashSet<>();
        for (ServerLevel level : player.server.getAllLevels()) {
            availableDimensionIds.add(level.dimension().location());
        }
        availableDimensionIds.addAll(
                ThreeThousandRealmManager.get(player.server).getManagedRealmIds()
        );
        List<ResourceLocation> dimensionIds = new ArrayList<>(availableDimensionIds);
        dimensionIds.sort(Comparator.comparing(ResourceLocation::toString));
        SpaceRiftSnapshot snapshot = new SpaceRiftSnapshot(
                player.serverLevel().dimension().location(),
                player.getX(),
                player.getY(),
                player.getZ(),
                dimensionIds,
                PlayerSpaceRiftData.getWaypoints(player)
        );
        ModNetwork.sendOpenSpaceRiftGui(player, new OpenSpaceRiftGuiPacket(snapshot));
    }

    public static void addWaypoint(ServerPlayer player, SpaceRiftWaypoint waypoint) {
        if (!canUse(player) || waypoint == null) {
            return;
        }
        ResourceKey<Level> targetKey = ResourceKey.create(Registries.DIMENSION, waypoint.dimensionId());
        boolean available = player.server.getLevel(targetKey) != null
                || ThreeThousandRealmManager.get(player.server).isManagedRealm(targetKey);
        if (!available) {
            return;
        }
        if (PlayerSpaceRiftData.add(player, waypoint)) {
            sendScreen(player);
        }
    }

    public static void removeWaypoint(ServerPlayer player, SpaceRiftWaypoint waypoint) {
        if (!canUse(player) || waypoint == null) {
            return;
        }
        if (PlayerSpaceRiftData.remove(player, waypoint)) {
            sendScreen(player);
        }
    }

    public static void create(ServerPlayer player, SpaceRiftWaypoint waypoint) {
        if (!canUse(player) || waypoint == null) {
            return;
        }
        ResourceLocation targetId = waypoint.dimensionId();
        ResourceKey<Level> targetKey = ResourceKey.create(Registries.DIMENSION, targetId);
        ServerLevel targetLevel = player.server.getLevel(targetKey);
        if (targetLevel == null) {
            ThreeThousandRealmManager realmManager = ThreeThousandRealmManager.get(player.server);
            if (!realmManager.isManagedRealm(targetKey)) {
                return;
            }
            targetLevel = realmManager.getOrLoadManagedRealm(targetId);
        }
        ResourceLocation sourceId = player.serverLevel().dimension().location();
        Vec3 direction = player.getLookAngle().normalize();
        Vec3 sourcePosition = player.position().add(direction.scale(3.0D));
        Vec3 targetPosition = new Vec3(waypoint.x(), waypoint.y(), waypoint.z());
        if (!Double.isFinite(targetPosition.x) || !Double.isFinite(targetPosition.y) || !Double.isFinite(targetPosition.z)
                || Math.abs(targetPosition.x) > 29999984.0 || Math.abs(targetPosition.z) > 29999984.0
                || targetPosition.y < targetLevel.getMinBuildHeight() || targetPosition.y >= targetLevel.getMaxBuildHeight()) return;
        SpaceRiftEntity source = ModEntityTypes.SPACE_RIFT.get().create(player.serverLevel());
        SpaceRiftEntity target = ModEntityTypes.SPACE_RIFT.get().create(targetLevel);
        if (source == null || target == null) {
            return;
        }
        source.initialize(sourceId, targetId, sourcePosition, targetPosition, direction);
        target.initialize(targetId, sourceId, targetPosition, sourcePosition, direction);
        source.moveTo(sourcePosition.x, sourcePosition.y, sourcePosition.z, source.getYRot(), source.getXRot());
        target.moveTo(targetPosition.x, targetPosition.y, targetPosition.z, target.getYRot(), target.getXRot());
        Pending old = PENDING.remove(player.getUUID());
        if (old != null) old.release();
        source.holdChunks(player.serverLevel(), true);
        target.holdChunks(targetLevel, true);
        PENDING.put(player.getUUID(), new Pending(player.serverLevel(), targetLevel, source, target,
                new SpaceRiftTerrain.Capture(targetLevel, targetPosition),
                new SpaceRiftTerrain.Capture(player.serverLevel(), sourcePosition), player.serverLevel().getGameTime() + 600));
    }

    @SubscribeEvent
    public static void prepareRifts(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || PENDING.isEmpty()) return;
        int budget = 2;
        Iterator<Map.Entry<UUID, Pending>> entries = PENDING.entrySet().iterator();
        while (entries.hasNext()) {
            var entry = entries.next();
            Pending p = entry.getValue();
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(entry.getKey());
            if (player == null || player.serverLevel() != p.from || p.from.getGameTime() >= p.deadline) {
                p.release();
                entries.remove();
                continue;
            }
            if (budget == 0 || !ready(p.to, p.target.chunkPosition()) || !ready(p.from, p.source.chunkPosition())) continue;
            budget--;
            boolean destinationReady = p.forward.sample();
            boolean returnReady = p.reverse.sample();
            if (destinationReady && returnReady) {
                var forward = p.forward.finish();
                var reverse = p.reverse.finish();
                p.source.setTerrain(forward,reverse);
                p.target.setTerrain(reverse,forward);
                if (!p.to.addFreshEntity(p.target) || !p.from.addFreshEntity(p.source)) {
                    p.target.discard();
                    p.source.discard();
                    p.release();
                }
                entries.remove();
            }
        }
    }

    private static boolean ready(ServerLevel level, ChunkPos center) {
        for (int z = -1; z <= 1; z++) {
            for (int x = -1; x <= 1; x++) {
                if (level.getChunkSource().getChunkNow(center.x + x, center.z + z) == null) return false;
            }
        }
        return true;
    }

    @SubscribeEvent
    public static void stopping(ServerStoppingEvent event) {
        PENDING.values().forEach(Pending::release);
        PENDING.clear();
    }

    private record Pending(ServerLevel from, ServerLevel to, SpaceRiftEntity source, SpaceRiftEntity target,
                           SpaceRiftTerrain.Capture forward, SpaceRiftTerrain.Capture reverse, long deadline) {
        void release() {
            source.holdChunks(from, false);
            target.holdChunks(to, false);
        }
    }

    private static boolean canUse(ServerPlayer player) {
        CultivationStage stage = PlayerCultivationData.getStage(player).orElse(null);
        return stage != null && stage.realm().getRank() >= CultivationRealm.SPIRIT_TRANSFORMATION.getRank();
    }
}
