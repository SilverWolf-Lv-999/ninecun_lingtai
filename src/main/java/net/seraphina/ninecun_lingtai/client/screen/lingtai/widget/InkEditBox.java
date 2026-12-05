package net.seraphina.ninecun_lingtai.client.screen.lingtai.widget;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.seraphina.ninecun_lingtai.client.utility.InkGuiUtility;

public final class InkEditBox extends EditBox {
    public InkEditBox(Font font, int left, int top, int width, int height, Component message) {
        super(font, left, top, width, height, message);
        this.setBordered(false);
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.setTextColor(this.isFocused() ? 0xFFFFFFFF : 0xFFAAAEA6);
        InkGuiUtility.drawBrush(graphics, this.getX(), this.getY() + this.height,
                this.getX() + this.width, this.getY() + this.height + 3,
                this.isFocused() ? 0xA0FFFFFF : 0x38FFFFFF);
        super.renderWidget(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void renderHighlight(GuiGraphics graphics, int minX, int minY, int maxX, int maxY) {
        InkGuiUtility.drawBrush(graphics, Math.max(this.getX(), Math.min(minX, maxX)), Math.min(minY, maxY),
                Math.min(this.getX() + this.width, Math.max(minX, maxX)), Math.max(minY, maxY), 0x80FFFFFF);
    }
}
