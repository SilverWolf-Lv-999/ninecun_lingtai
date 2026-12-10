package net.seraphina.ninecun_lingtai.common.event;

import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.seraphina.ninecun_lingtai.ModMain;
import net.seraphina.ninecun_lingtai.common.data.BambooScrollManager;
import net.seraphina.ninecun_lingtai.common.network.ModNetwork;
import net.seraphina.ninecun_lingtai.common.network.packet.SyncBambooScrollCatalogPacket;

@Mod.EventBusSubscriber(modid = ModMain.MOD_ID)
public final class BambooScrollEventHandler {
    @SubscribeEvent
    public static void onReload(AddReloadListenerEvent event) {
        event.addListener(BambooScrollManager.INSTANCE);
    }

    @SubscribeEvent
    public static void onSync(OnDatapackSyncEvent event) {
        var packet = new SyncBambooScrollCatalogPacket(BambooScrollManager.INSTANCE.getCatalog());
        event.getPlayers().forEach(player -> ModNetwork.sendToPlayer(player, packet));
    }
}
