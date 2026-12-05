package net.seraphina.ninecun_lingtai.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.seraphina.ninecun_lingtai.client.screen.lingtai.LingtaiScreen;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsLingtaiMixin {
    @Redirect(method = "enableScissor", at = @At(value = "NEW",
            target = "(IIII)Lnet/minecraft/client/gui/navigation/ScreenRectangle;"))
    private ScreenRectangle ninecunLingtai$transformPageScissor(int x, int y, int width, int height) {
        if (!(Minecraft.getInstance().screen instanceof LingtaiScreen screen) || !screen.isRenderingPage()) {
            return new ScreenRectangle(x, y, width, height);
        }
        GuiGraphics graphics = (GuiGraphics) (Object) this;
        Vector3f minimum = graphics.pose().last().pose().transformPosition(new Vector3f(x, y, 0));
        Vector3f maximum = graphics.pose().last().pose().transformPosition(new Vector3f(x + width, y + height, 0));
        int left = (int) Math.floor(minimum.x());
        int top = (int) Math.floor(minimum.y());
        return new ScreenRectangle(left, top, (int) Math.ceil(maximum.x()) - left, (int) Math.ceil(maximum.y()) - top);
    }
}
