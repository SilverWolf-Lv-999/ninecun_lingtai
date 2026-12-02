package net.seraphina.ninecun_lingtai.common.network.packet;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.seraphina.ninecun_lingtai.client.space.ClientRiftTransit;

import java.util.UUID;
import java.util.function.Supplier;

public record SpaceRiftTransitPacket(UUID gate, ResourceLocation dimension, Stage stage, byte[] data) {
    public enum Stage { CHUNK, CROSSING, ARRIVED }

    public static byte[] snapshot(ClientboundLevelChunkWithLightPacket chunk) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            chunk.write(buf);
            if (buf.readableBytes() > 192 * 1024) return new byte[0];
            byte[] data = new byte[buf.readableBytes()];
            buf.readBytes(data);
            return data;
        } finally {
            buf.release();
        }
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(gate);
        buf.writeResourceLocation(dimension);
        buf.writeEnum(stage);
        if (stage == Stage.CHUNK) buf.writeByteArray(data);
    }

    public static SpaceRiftTransitPacket decode(FriendlyByteBuf buf) {
        UUID gate = buf.readUUID();
        ResourceLocation dimension = buf.readResourceLocation();
        Stage stage = buf.readEnum(Stage.class);
        return new SpaceRiftTransitPacket(gate, dimension, stage, stage == Stage.CHUNK ? buf.readByteArray(192 * 1024) : null);
    }

    public static void handle(SpaceRiftTransitPacket packet, Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientRiftTransit.receive(packet));
    }
}
