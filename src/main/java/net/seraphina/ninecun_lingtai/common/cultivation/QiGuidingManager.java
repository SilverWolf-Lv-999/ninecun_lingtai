package net.seraphina.ninecun_lingtai.common.cultivation;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.seraphina.ninecun_lingtai.api.cultivation.CultivationRealm;
import net.seraphina.ninecun_lingtai.api.cultivation.CultivationStage;
import net.seraphina.ninecun_lingtai.common.network.ModNetwork;
import net.seraphina.ninecun_lingtai.common.network.packet.QiGuidingStatePacket;
import net.seraphina.ninecun_lingtai.common.network.packet.QiBreakthroughPacket;
import net.seraphina.ninecun_lingtai.common.player.PlayerAptitudeData;
import net.seraphina.ninecun_lingtai.common.player.PlayerCultivationData;
import net.seraphina.ninecun_lingtai.common.player.PlayerMeditationManager;
import net.seraphina.ninecun_lingtai.utility.CultivationDefenseUtility;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class QiGuidingManager {
    private static final Map<UUID, QiGuidingSession> SESSIONS = new HashMap<>();
    private static final Map<UUID, Long> BREAKTHROUGHS = new HashMap<>();

    public static boolean start(ServerPlayer player) {
        if (!player.onGround() || PlayerAptitudeData.getSpiritualRoot(player).isEmpty()
                || !PlayerMeditationManager.startRitualMeditating(player)) {
            ModNetwork.sendToPlayer(player, new QiGuidingStatePacket(0L, 0, false, new int[0], 0));
            player.displayClientMessage(Component.translatable("message.ninecun_lingtai.qi_guiding_unavailable"), true);
            return false;
        }
        int cycles = Math.min(35, PlayerCultivationData.getQiGuidingCycles(player));
        PlayerCultivationData.setStage(player, new CultivationStage(CultivationRealm.QI_GUIDING, 1));
        PlayerCultivationData.setQiGuidingCycles(player, cycles);
        QiGuidingSession session = new QiGuidingSession(player.getRandom().nextLong(), cycles);
        SESSIONS.put(player.getUUID(), session);
        ModNetwork.sendCultivationInfo(player);
        ModNetwork.sendToPlayer(player, QiGuidingStatePacket.capture(session));
        return true;
    }

    public static void move(ServerPlayer player, long seed, float x, float y, boolean down) {
        QiGuidingSession session = SESSIONS.get(player.getUUID());
        if (session == null || session.seed != seed) {
            return;
        }
        if (!player.isAlive() || !PlayerMeditationManager.isMeditating(player)
                || PlayerCultivationData.getStage(player).map(stage -> stage.realm() != CultivationRealm.QI_GUIDING).orElse(true)) {
            PlayerMeditationManager.stopMeditating(player);
            return;
        }
        int previousCount = session.collectedCount;
        int previousNode = session.nextNode;
        if (session.move(x, y, down)) {
            int cycles = session.completedCycles + 1;
            PlayerCultivationData.setQiGuidingCycles(player, cycles);
            if (cycles == 36) {
                SESSIONS.remove(player.getUUID());
                PlayerCultivationData.setStage(player, CultivationStage.first());
                PlayerCultivationData.setQiGuidingCycles(player, cycles);
                BREAKTHROUGHS.put(player.getUUID(), player.level().getGameTime() + 60L);
                CultivationDefenseUtility.syncMaxHealthModifier(player);
                ModNetwork.sendCultivationInfo(player);
                ModNetwork.sendToPlayer(player, new QiGuidingStatePacket(seed, cycles, false, new int[0], 0));
                ModNetwork.sendToTrackingAndSelf(player,
                        new QiBreakthroughPacket(player.getId(), PlayerAptitudeData.getSpiritualRoot(player)
                                .map(root -> root.getElementMask()).orElse(0)));
                player.displayClientMessage(Component.translatable("message.ninecun_lingtai.qi_guiding_complete"), false);
                return;
            }
            session = new QiGuidingSession(player.getRandom().nextLong(), cycles);
            SESSIONS.put(player.getUUID(), session);
        } else if (previousCount == session.collectedCount && previousNode == session.nextNode) {
            return;
        }
        ModNetwork.sendToPlayer(player, QiGuidingStatePacket.capture(session));
    }

    public static void cancel(ServerPlayer player) {
        BREAKTHROUGHS.remove(player.getUUID());
        if (SESSIONS.remove(player.getUUID()) != null) {
            ModNetwork.sendToPlayer(player, new QiGuidingStatePacket(0L,
                    PlayerCultivationData.getQiGuidingCycles(player), false, new int[0], 0));
        }
    }

    public static void clear() {
        SESSIONS.clear();
        BREAKTHROUGHS.clear();
    }

    public static boolean isBreakingThrough(ServerPlayer player) {
        return BREAKTHROUGHS.containsKey(player.getUUID());
    }

    public static boolean tickBreakthrough(ServerPlayer player) {
        Long end = BREAKTHROUGHS.get(player.getUUID());
        if (end == null) {
            return false;
        }
        if (player.level().getGameTime() >= end) {
            BREAKTHROUGHS.remove(player.getUUID());
            PlayerMeditationManager.finishRitualMeditating(player);
        }
        return true;
    }
}
