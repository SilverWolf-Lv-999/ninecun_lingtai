package net.seraphina.ninecun_lingtai.client.space;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.seraphina.ninecun_lingtai.client.input.ModKeyMappings;
import net.seraphina.ninecun_lingtai.client.screen.SpaceRiftScreen;
import net.seraphina.ninecun_lingtai.common.ability.SpaceRiftSnapshot;
import net.seraphina.ninecun_lingtai.common.network.ModNetwork;
import net.seraphina.ninecun_lingtai.common.network.packet.RequestSpaceRiftGuiPacket;
import org.lwjgl.glfw.GLFW;

public final class ClientSpaceRiftManager {
    private ClientSpaceRiftManager() {
    }

    public static void begin() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen != null || minecraft.player == null) {
            return;
        }
        ModNetwork.sendToServer(RequestSpaceRiftGuiPacket.INSTANCE);
    }

    public static void open(SpaceRiftSnapshot snapshot) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof SpaceRiftScreen screen) {
            screen.updateSnapshot(snapshot);
            return;
        }
        if (minecraft.screen == null) {
            minecraft.setScreen(new SpaceRiftScreen(snapshot));
        }
    }

    public static boolean onKeyInput(int key, int scanCode, int action) {
        if (action == GLFW.GLFW_PRESS
                && Minecraft.getInstance().screen == null
                && ModKeyMappings.SPACE_RIFT.matches(key, scanCode)) {
            begin();
            return true;
        }
        return false;
    }

    public static boolean handleMovementInput(Input input) {
        return SpaceRiftScreen.applyMovementInput(input);
    }

    public static void reset() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof SpaceRiftScreen) {
            minecraft.setScreen(null);
        }
    }
}
