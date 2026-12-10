package net.seraphina.ninecun_lingtai.common.network.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.seraphina.ninecun_lingtai.api.scroll.BambooScrollEntry;
import net.seraphina.ninecun_lingtai.client.player.ClientBambooScrollManager;

import java.util.List;
import java.util.function.Supplier;

public record OpenBambooScrollPacket(BambooScrollEntry entry, InteractionHand hand, int offset, List<String> slips) {
    public OpenBambooScrollPacket {
        slips = List.copyOf(slips);
    }

    public static void encode(OpenBambooScrollPacket packet, FriendlyByteBuf buffer) {
        packet.entry.write(buffer);
        buffer.writeEnum(packet.hand);
        buffer.writeVarInt(packet.offset);
        buffer.writeCollection(packet.slips, (target, text) -> target.writeUtf(text));
    }

    public static OpenBambooScrollPacket decode(FriendlyByteBuf buffer) {
        return new OpenBambooScrollPacket(BambooScrollEntry.read(buffer), buffer.readEnum(InteractionHand.class),
                buffer.readVarInt(), buffer.readList(FriendlyByteBuf::readUtf));
    }

    public static void handle(OpenBambooScrollPacket packet, Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientBambooScrollManager.acceptContent(packet));
    }
}
