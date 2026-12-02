package net.seraphina.ninecun_lingtai.common.network.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.seraphina.ninecun_lingtai.common.ability.SpaceRiftManager;
import net.seraphina.ninecun_lingtai.common.ability.SpaceRiftWaypoint;

import java.util.function.Supplier;

public record CreateSpaceRiftPacket(SpaceRiftWaypoint waypoint) {
    public static void encode(CreateSpaceRiftPacket packet, FriendlyByteBuf buffer) {
        packet.waypoint.write(buffer);
    }

    public static CreateSpaceRiftPacket decode(FriendlyByteBuf buffer) {
        return new CreateSpaceRiftPacket(SpaceRiftWaypoint.read(buffer));
    }

    public static void handle(CreateSpaceRiftPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        ServerPlayer player = contextSupplier.get().getSender();
        if (player != null) {
            SpaceRiftManager.create(player, packet.waypoint);
        }
    }
}
