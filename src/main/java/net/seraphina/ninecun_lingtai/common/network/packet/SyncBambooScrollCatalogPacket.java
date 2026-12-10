package net.seraphina.ninecun_lingtai.common.network.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.seraphina.ninecun_lingtai.api.scroll.BambooScrollEntry;
import net.seraphina.ninecun_lingtai.client.player.ClientBambooScrollManager;

import java.util.List;
import java.util.function.Supplier;

public record SyncBambooScrollCatalogPacket(List<BambooScrollEntry> entries) {
    public SyncBambooScrollCatalogPacket {
        entries = List.copyOf(entries);
    }

    public static void encode(SyncBambooScrollCatalogPacket packet, FriendlyByteBuf buffer) {
        buffer.writeCollection(packet.entries, (target, entry) -> entry.write(target));
    }

    public static SyncBambooScrollCatalogPacket decode(FriendlyByteBuf buffer) {
        return new SyncBambooScrollCatalogPacket(buffer.readList(BambooScrollEntry::read));
    }

    public static void handle(SyncBambooScrollCatalogPacket packet, Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientBambooScrollManager.acceptCatalog(packet.entries));
    }
}
