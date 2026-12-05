package net.seraphina.ninecun_lingtai.client.screen.lingtai.widget;

import net.seraphina.ninecun_lingtai.client.utility.InkGuiUtility;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;

public final class InkButton extends Button {
    private java.util.function.BooleanSupplier selected;
    public InkButton(Builder builder) {
        super(builder);
    }

    public InkButton selectedWhen(java.util.function.BooleanSupplier selected) {
        this.selected = selected;
        return this;
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean selected = this.selected != null && this.selected.getAsBoolean();
        boolean highlighted = selected || this.isHoveredOrFocused();
        int color = !this.active ? 0xFF656862 : selected ? 0xFFFFFFFF
                : highlighted ? this.selected == null ? 0xFFFFFFFF : 0xFFCCD0C7 : 0xFFAAAEA6;
        if (highlighted && this.active) {
            InkGuiUtility.drawBrush(graphics, this.getX(), this.getY() + 2,
                    this.getX() + this.width, this.getY() + this.height - 2, 0x18FFFFFF);
        }
        InkGuiUtility.drawBrush(graphics, this.getX() + 5, this.getY() + this.height - 3,
                this.getX() + this.width - 5, this.getY() + this.height,
                highlighted && this.active ? 0xC8FFFFFF : 0x30FFFFFF);
        var font = InkGuiUtility.getFont();
        int textWidth = Math.max(1, font.width(this.getMessage()));
        float scale = Math.min(1.0F, (this.width - 8.0F) / textWidth);
        graphics.pose().pushPose();
        graphics.pose().translate(this.getX() + (this.width - textWidth * scale) * 0.5F,
                this.getY() + (this.height - font.lineHeight * scale) * 0.5F, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, this.getMessage(), 0, 0, color, false);
        graphics.pose().popPose();
    }
}
