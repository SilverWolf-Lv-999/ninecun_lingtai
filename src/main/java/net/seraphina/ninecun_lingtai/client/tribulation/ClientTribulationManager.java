package net.seraphina.ninecun_lingtai.client.tribulation;

import net.seraphina.ninecun_lingtai.client.screen.CultivationScreen;
import net.seraphina.ninecun_lingtai.client.screen.ClientAscensionQuestionScreenManager;
import net.seraphina.ninecun_lingtai.common.network.packet.SyncTribulationStatePacket;
import net.seraphina.ninecun_lingtai.common.tribulation.TribulationPhase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import net.seraphina.ninecun_lingtai.common.entity.tribulation.ThunderTribulationEntity;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ClientTribulationManager {
    private static final List<ThunderTribulationEntity> BOLTS = new ArrayList<>();
    private static final Map<UUID, ClientTribulationState> STATES = new HashMap<>();


    public static void tick() {
        BOLTS.removeIf(bolt -> bolt.isRemoved() || bolt.level() != Minecraft.getInstance().level || bolt.dischargeAge(0) > 14);
        STATES.values().forEach(ClientTribulationState::tick);
    }

    public static void accept(SyncTribulationStatePacket packet) {
        if (!packet.active()) {
            STATES.remove(packet.playerId());
            LocalPlayer localPlayer = Minecraft.getInstance().player;
            if (localPlayer != null && localPlayer.getUUID().equals(packet.playerId())) {
                ClientAscensionQuestionScreenManager.close();
            }
            return;
        }
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (localPlayer != null
                && localPlayer.getUUID().equals(packet.playerId())
                && Minecraft.getInstance().screen instanceof CultivationScreen) {
            Minecraft.getInstance().setScreen(null);
        }
        ClientTribulationState state = STATES.get(packet.playerId());
        if (state == null) {
            STATES.put(packet.playerId(), new ClientTribulationState(
                    packet.phase(),
                    packet.phaseRemainingTicks(),
                    packet.phaseDurationTicks(),
                    packet.dimension(),
                    packet.totalStrikes(),
                    packet.completedStrikes(),
                    new Vec3(packet.centerX(), packet.centerY(), packet.centerZ()),
                    packet.radius(),
                    packet.intensity()
            ));
            return;
        }
        state.update(packet);
    }

    public static float getLocalDarkness(float partialTick) {
        LocalPlayer player = Minecraft.getInstance().player;
        ClientTribulationState state = player == null ? null : getNearestLocalState(player);
        if (state == null || player == null) {
            return 0.0F;
        }
        float phaseDarkness = getCloudIntensity(state, partialTick);
        float distanceFactor = 1.0F - Mth.clamp(
                (float) Math.sqrt(player.distanceToSqr(state.center))
                        / Math.max(1.0F, state.radius + 16.0F),
                0.0F,
                1.0F
        );
        float flash = flash(latestBolt(state), partialTick);
        return Mth.clamp((1.0F - 0.85F * flash) * phaseDarkness * distanceFactor, 0.0F, 1.0F);
    }

    public static float getLocalLightningFlash(float partialTick) {
        LocalPlayer player = Minecraft.getInstance().player;
        ClientTribulationState state = player == null ? null : getNearestLocalState(player);
        return state == null ? 0.0F : flash(latestBolt(state), partialTick);
    }

    public static void trackBolt(ThunderTribulationEntity bolt) {
        BOLTS.add(bolt);
    }

    public static ThunderTribulationEntity latestBolt(ClientTribulationState state) {
        ThunderTribulationEntity latest = null;
        for (ThunderTribulationEntity bolt : BOLTS) {
            if (bolt.level() == Minecraft.getInstance().level && !bolt.isRemoved()
                    && bolt.getOwnerUuid().map(STATES::get).orElse(null) == state
                    && (latest == null || bolt.dischargeAge(0) < latest.dischargeAge(0))) {
                latest = bolt;
            }
        }
        return latest;
    }

    public static float flash(ThunderTribulationEntity bolt, float partialTick) {
        if (bolt == null || Minecraft.getInstance().options.hideLightningFlash().get()) return 0;
        float age = bolt.dischargeAge(partialTick);
        return age < 0 ? 0 : (float) (Math.exp(-age * 0.64)
                + 0.58 * Math.exp(-Math.abs(age - 4.0) * 1.5));
    }

    public static float getCloudIntensity(ClientTribulationState state, float partialTick) {
        float remainingTicks = Math.max(0.0F, state.phaseRemainingTicks - partialTick);
        return switch (state.phase) {
            case PREPARING -> 1.0F - Mth.clamp(
                    remainingTicks / state.phaseDurationTicks,
                    0.0F,
                    1.0F
            );
            case STRIKING -> 1.0F;
            case INNER_DEMON -> 0.96F;
            case AFTERMATH -> 0.92F;
            case DISSIPATING -> Mth.clamp(
                    remainingTicks / state.phaseDurationTicks,
                    0.0F,
                    1.0F
            );
        };
    }

    public static float applyCameraYRot(Entity cameraEntity, float baseRotation, float partialTick) {
        if (!isLocalCamera(cameraEntity)) {
            return baseRotation;
        }
        return baseRotation + getShake(cameraEntity, partialTick, 0.0F);
    }

    public static float applyCameraXRot(Entity cameraEntity, float baseRotation, float partialTick) {
        if (!isLocalCamera(cameraEntity)) {
            return baseRotation;
        }
        return baseRotation + getShake(cameraEntity, partialTick, 1.7F) * 0.72F;
    }

    public static Vec3 applyCameraViewVector(Entity cameraEntity, Vec3 baseVector, float partialTick) {
        if (!isLocalCamera(cameraEntity)) {
            return baseVector;
        }
        float yRot = (float) Math.toDegrees(Math.atan2(-baseVector.x, baseVector.z))
                + getShake(cameraEntity, partialTick, 0.0F);
        float xRot = (float) Math.toDegrees(Math.asin(Mth.clamp(-baseVector.y, -1.0D, 1.0D)))
                + getShake(cameraEntity, partialTick, 1.7F) * 0.72F;
        return Vec3.directionFromRotation(xRot, yRot);
    }

    public static Map<UUID, ClientTribulationState> getStates() {
        return Collections.unmodifiableMap(STATES);
    }

    public static boolean isLocalPlayerInTribulation() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && STATES.containsKey(player.getUUID());
    }

    public static void reset() {
        STATES.clear();
        BOLTS.clear();
    }

    private static ClientTribulationState getLocalState() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player == null ? null : STATES.get(player.getUUID());
    }

    private static ClientTribulationState getNearestLocalState(LocalPlayer player) {
        ClientTribulationState nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (ClientTribulationState state : STATES.values()) {
            if (!player.level().dimension().location().equals(state.dimension)) {
                continue;
            }
            double distance = player.distanceToSqr(state.center);
            double maximumDistance = state.radius + 16.0D;
            if (distance <= maximumDistance * maximumDistance && distance < nearestDistance) {
                nearest = state;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    private static boolean isLocalCamera(Entity cameraEntity) {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && cameraEntity == player && getLocalState() != null;
    }

    private static float getShake(Entity cameraEntity, float partialTick, float phaseOffset) {
        ClientTribulationState state = getLocalState();
        if (state == null || state.phase == TribulationPhase.PREPARING || state.phase == TribulationPhase.DISSIPATING) {
            return 0.0F;
        }
        float distanceFactor = Mth.clamp(
                1.0F - (float) Math.sqrt(cameraEntity.distanceToSqr(state.center)) / Math.max(1.0F, state.radius),
                0.0F,
                1.0F
        );
        ThunderTribulationEntity bolt = latestBolt(state);
        float strikeFactor = bolt == null ? 0.0F : Mth.clamp(1.0F - bolt.dischargeAge(partialTick) / 8.0F, 0, 1);
        float time = cameraEntity.tickCount + partialTick;
        return Mth.sin(time * 1.9F + phaseOffset) * 0.55F * distanceFactor * strikeFactor;
    }

    public static final class ClientTribulationState {
        private TribulationPhase phase;
        private float phaseRemainingTicks;
        private int totalStrikes;
        private int completedStrikes;
        private Vec3 center;
        private float radius;
        private float intensity;
        private ResourceLocation dimension;
        private int phaseDurationTicks;

        private ClientTribulationState(
                TribulationPhase phase,
                int phaseRemainingTicks,
                int phaseDurationTicks,
                ResourceLocation dimension,
                int totalStrikes,
                int completedStrikes,
                Vec3 center,
                float radius,
                float intensity
        ) {
            this.phase = phase;
            this.phaseRemainingTicks = phaseRemainingTicks;
            this.totalStrikes = totalStrikes;
            this.completedStrikes = completedStrikes;
            this.center = center;
            this.radius = radius;
            this.intensity = intensity;
            this.dimension = dimension;
            this.phaseDurationTicks = Math.max(1, phaseDurationTicks);
        }

        private void tick() {
            this.phaseRemainingTicks = Math.max(0.0F, this.phaseRemainingTicks - 1.0F);
        }

        private void update(SyncTribulationStatePacket packet) {
            TribulationPhase packetPhase = packet.phase();
            if (this.phase != packetPhase) {
                this.phaseRemainingTicks = packet.phaseRemainingTicks();
            } else {
                // Correct network drift gradually so the cloud animation never jumps when
                // the server sends its periodic authoritative state.
                this.phaseRemainingTicks = Mth.lerp(
                        0.40F,
                        this.phaseRemainingTicks,
                        packet.phaseRemainingTicks()
                );
            }
            this.phase = packetPhase;
            this.dimension = packet.dimension();
            this.phaseDurationTicks = Math.max(1, packet.phaseDurationTicks());
            this.totalStrikes = packet.totalStrikes();
            this.completedStrikes = packet.completedStrikes();
            this.center = new Vec3(packet.centerX(), packet.centerY(), packet.centerZ());
            this.radius = packet.radius();
            this.intensity = packet.intensity();
        }

        public ResourceLocation dimension() {
            return dimension;
        }

        public Vec3 center() {
            return this.center;
        }

        public TribulationPhase phase() {
            return this.phase;
        }

        public int phaseRemainingTicks() {
            return (int) Math.ceil(this.phaseRemainingTicks);
        }

        public int completedStrikes() {
            return this.completedStrikes;
        }

        public float radius() {
            return this.radius;
        }

        public float intensity() {
            return this.intensity;
        }
    }
}
