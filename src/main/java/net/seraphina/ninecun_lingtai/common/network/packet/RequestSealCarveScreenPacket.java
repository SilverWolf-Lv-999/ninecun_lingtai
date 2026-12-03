package net.seraphina.ninecun_lingtai.common.network.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.seraphina.ninecun_lingtai.common.seal.SealManager;

import java.util.function.Supplier;

public final class RequestSealCarveScreenPacket {
    public static final RequestSealCarveScreenPacket INSTANCE = new RequestSealCarveScreenPacket();

    private RequestSealCarveScreenPacket() {
    }

    public static void encode(RequestSealCarveScreenPacket packet, FriendlyByteBuf buffer) {
    }

    public static RequestSealCarveScreenPacket decode(FriendlyByteBuf buffer) {
        return INSTANCE;
    }

    public static void handle(
            RequestSealCarveScreenPacket packet,
            Supplier<NetworkEvent.Context> contextSupplier
    ) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();
        if (player != null) {
            SealManager.requestScreen(player);
        }
        context.setPacketHandled(true);
    }
}
