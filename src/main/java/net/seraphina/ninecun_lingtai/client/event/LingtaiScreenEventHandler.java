package net.seraphina.ninecun_lingtai.client.event;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.seraphina.ninecun_lingtai.client.input.ModKeyMappings;
import net.seraphina.ninecun_lingtai.client.screen.lingtai.LingtaiScreen;
import net.seraphina.ninecun_lingtai.client.screen.lingtai.widget.InkButton;

@Mod.EventBusSubscriber(modid = "ninecun_lingtai", value = Dist.CLIENT)
public final class LingtaiScreenEventHandler {
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        while (ModKeyMappings.LINGTAI.consumeClick()) {
            if (minecraft.player != null && minecraft.player.isAlive() && minecraft.screen == null) {
                minecraft.setScreen(new LingtaiScreen(null));
            }
        }
    }

    @SubscribeEvent
    public static void onInventoryInit(ScreenEvent.Init.Post event) {
        Screen screen = event.getScreen();
        if (screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen) {
            event.addListener(Button.builder(Component.translatable("screen.ninecun_lingtai.lingtai.entry"),
                    button -> Minecraft.getInstance().setScreen(new LingtaiScreen(screen)))
                    .bounds(6, 6, 56, 20).build(InkButton::new));
        }
    }
}
