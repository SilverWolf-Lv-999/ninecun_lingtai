package net.seraphina.ninecun_lingtai.client.player;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.seraphina.ninecun_lingtai.api.scroll.BambooScrollDefinition;
import net.seraphina.ninecun_lingtai.api.scroll.BambooScrollEntry;
import net.seraphina.ninecun_lingtai.client.screen.BambooScrollScreen;
import net.seraphina.ninecun_lingtai.client.utility.ClientCreativeTabUtility;
import net.seraphina.ninecun_lingtai.common.item.BambooScrollCreativeTabCache;
import net.seraphina.ninecun_lingtai.common.network.packet.OpenBambooScrollPacket;
import net.seraphina.ninecun_lingtai.common.registry.ModItems;
import net.seraphina.ninecun_lingtai.utility.BambooScrollItemUtility;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ClientBambooScrollManager {
    private static Map<ResourceLocation, BambooScrollEntry> catalog = Map.of();
    private static BambooScrollEntry receiving;
    private static InteractionHand receivingHand;
    private static final List<String> RECEIVING_SLIPS = new ArrayList<>();

    public static void acceptCatalog(List<BambooScrollEntry> entries) {
        Map<ResourceLocation, BambooScrollEntry> updated = new LinkedHashMap<>();
        entries.forEach(entry -> {
            updated.put(entry.id(), entry);
            if (entry.volume() == 1) {
                updated.put(entry.sourceId(), entry);
            }
        });
        catalog = Map.copyOf(updated);
        receiving = null;
        RECEIVING_SLIPS.clear();
        if (Minecraft.getInstance().screen instanceof BambooScrollScreen) {
            Minecraft.getInstance().setScreen(null);
        }
        BambooScrollCreativeTabCache.setScrolls(entries);
        ClientCreativeTabUtility.rebuildCreativeTabs();
    }

    public static BambooScrollEntry get(ResourceLocation id) {
        return id == null ? null : catalog.get(id);
    }

    public static void acceptContent(OpenBambooScrollPacket packet) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }
        var held = minecraft.player.getItemInHand(packet.hand());
        ResourceLocation id = BambooScrollItemUtility.getId(held);
        boolean blank = id == null && held.is(ModItems.BAMBOO_SCROLL.get())
                && packet.entry().id().equals(ResourceLocation.fromNamespaceAndPath("ninecun_lingtai", "blank"));
        boolean firstVolume = packet.entry().volume() == 1 && packet.entry().sourceId().equals(id);
        if (!blank && !firstVolume && !packet.entry().id().equals(id)) {
            return;
        }
        if (packet.offset() == 0) {
            receiving = packet.entry();
            receivingHand = packet.hand();
            RECEIVING_SLIPS.clear();
        }
        if (!packet.entry().equals(receiving) || receivingHand != packet.hand()
                || packet.offset() != RECEIVING_SLIPS.size()) {
            return;
        }
        RECEIVING_SLIPS.addAll(packet.slips());
        if (RECEIVING_SLIPS.size() == receiving.slipCount()) {
            if (minecraft.screen == null) {
                minecraft.setScreen(new BambooScrollScreen(new BambooScrollDefinition(receiving, RECEIVING_SLIPS), packet.hand()));
            }
            RECEIVING_SLIPS.clear();
            receiving = null;
        }
    }

    public static void reset() {
        catalog = Map.of();
        receiving = null;
        receivingHand = null;
        RECEIVING_SLIPS.clear();
        BambooScrollCreativeTabCache.setScrolls(List.of());
    }
}
