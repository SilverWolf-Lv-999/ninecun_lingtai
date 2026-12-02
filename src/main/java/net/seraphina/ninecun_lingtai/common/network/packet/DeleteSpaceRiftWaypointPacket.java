package net.seraphina.ninecun_lingtai.common.network.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.seraphina.ninecun_lingtai.common.ability.SpaceRiftManager;
import net.seraphina.ninecun_lingtai.common.ability.SpaceRiftWaypoint;

import java.util.function.Supplier;

public record DeleteSpaceRiftWaypointPacket(SpaceRiftWaypoint waypoint) {
    public static void encode(DeleteSpaceRiftWaypointPacket packet, FriendlyByteBuf buffer) {
        packet.waypoint.write(buffer);
    }

    public static DeleteSpaceRiftWaypointPacket decode(FriendlyByteBuf buffer) {
        return new DeleteSpaceRiftWaypointPacket(SpaceRiftWaypoint.read(buffer));
    }

    public static void handle(
            DeleteSpaceRiftWaypointPacket packet,
            Supplier<NetworkEvent.Context> contextSupplier
    ) {
        ServerPlayer player = contextSupplier.get().getSender();
        if (player != null) {
            SpaceRiftManager.removeWaypoint(player, packet.waypoint);
        }
    }
}
