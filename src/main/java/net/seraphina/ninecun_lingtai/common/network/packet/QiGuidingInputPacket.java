package net.seraphina.ninecun_lingtai.common.network.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import net.seraphina.ninecun_lingtai.common.cultivation.QiGuidingManager;

import java.util.function.Supplier;

public record QiGuidingInputPacket(long seed, float x, float y, boolean down) {
    public static void encode(QiGuidingInputPacket packet, FriendlyByteBuf buffer) {
        buffer.writeLong(packet.seed);
        buffer.writeFloat(packet.x);
        buffer.writeFloat(packet.y);
        buffer.writeBoolean(packet.down);
    }

    public static QiGuidingInputPacket decode(FriendlyByteBuf buffer) {
        return new QiGuidingInputPacket(buffer.readLong(), buffer.readFloat(), buffer.readFloat(), buffer.readBoolean());
    }

    public static void handle(QiGuidingInputPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        var player = contextSupplier.get().getSender();
        if (player != null) {
            QiGuidingManager.move(player, packet.seed, packet.x, packet.y, packet.down);
        }
    }
}
