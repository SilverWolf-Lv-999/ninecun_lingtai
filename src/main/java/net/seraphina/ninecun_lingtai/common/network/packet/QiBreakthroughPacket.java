package net.seraphina.ninecun_lingtai.common.network.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.seraphina.ninecun_lingtai.client.cultivation.QiBreakthroughEffect;

import java.util.function.Supplier;

public record QiBreakthroughPacket(int entityId, int elementMask) {
    public static void encode(QiBreakthroughPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.entityId);
        buffer.writeVarInt(packet.elementMask);
    }

    public static QiBreakthroughPacket decode(FriendlyByteBuf buffer) {
        return new QiBreakthroughPacket(buffer.readVarInt(), buffer.readVarInt());
    }

    public static void handle(QiBreakthroughPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> QiBreakthroughEffect.start(packet.entityId, packet.elementMask));
    }
}
