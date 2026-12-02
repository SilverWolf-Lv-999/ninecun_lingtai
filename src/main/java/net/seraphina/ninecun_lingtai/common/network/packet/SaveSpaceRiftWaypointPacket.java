package net.seraphina.ninecun_lingtai.common.network.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.seraphina.ninecun_lingtai.common.ability.SpaceRiftManager;
import net.seraphina.ninecun_lingtai.common.ability.SpaceRiftWaypoint;

import java.util.function.Supplier;

public record SaveSpaceRiftWaypointPacket(SpaceRiftWaypoint waypoint) {
    public static void encode(SaveSpaceRiftWaypointPacket packet, FriendlyByteBuf buffer) {
        packet.waypoint.write(buffer);
    }

    public static SaveSpaceRiftWaypointPacket decode(FriendlyByteBuf buffer) {
        return new SaveSpaceRiftWaypointPacket(SpaceRiftWaypoint.read(buffer));
    }

    public static void handle(
            SaveSpaceRiftWaypointPacket packet,
            Supplier<NetworkEvent.Context> contextSupplier
    ) {
        ServerPlayer player = contextSupplier.get().getSender();
        if (player != null) {
            SpaceRiftManager.addWaypoint(player, packet.waypoint);
        }
    }
}
