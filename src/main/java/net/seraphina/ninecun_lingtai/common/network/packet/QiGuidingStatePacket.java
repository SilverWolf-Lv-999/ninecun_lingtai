package net.seraphina.ninecun_lingtai.common.network.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.seraphina.ninecun_lingtai.client.screen.QiGuidingScreen;
import net.seraphina.ninecun_lingtai.common.cultivation.QiGuidingSession;

import java.util.Arrays;
import java.util.function.Supplier;

public record QiGuidingStatePacket(long seed, int cycles, boolean open, int[] collected, int nextNode) {
    public static QiGuidingStatePacket capture(QiGuidingSession session) {
        return new QiGuidingStatePacket(session.seed, session.completedCycles, true,
                Arrays.copyOf(session.collected, session.collectedCount), session.nextNode);
    }

    public static void encode(QiGuidingStatePacket packet, FriendlyByteBuf buffer) {
        buffer.writeLong(packet.seed);
        buffer.writeVarInt(packet.cycles);
        buffer.writeBoolean(packet.open);
        buffer.writeVarIntArray(packet.collected);
        buffer.writeVarInt(packet.nextNode);
    }

    public static QiGuidingStatePacket decode(FriendlyByteBuf buffer) {
        return new QiGuidingStatePacket(buffer.readLong(), buffer.readVarInt(), buffer.readBoolean(),
                buffer.readVarIntArray(10), buffer.readVarInt());
    }

    public static void handle(QiGuidingStatePacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> QiGuidingScreen.accept(packet));
    }
}
