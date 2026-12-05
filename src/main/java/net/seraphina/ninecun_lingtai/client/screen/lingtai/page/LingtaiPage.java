package net.seraphina.ninecun_lingtai.client.screen.lingtai.page;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.util.FormattedCharSequence;
import java.util.List;
import net.seraphina.ninecun_lingtai.client.utility.InkGuiUtility;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.seraphina.ninecun_lingtai.client.screen.lingtai.LingtaiScreen;

public abstract class LingtaiPage extends Screen {
    private List<FormattedCharSequence> inkTooltip = List.of();
    protected LingtaiScreen host;
    protected int imageWidth;
    protected int imageHeight;
    protected int leftPos;
    protected int topPos;

    protected LingtaiPage(Component title) {
        super(title);
    }

    @Override
    public void setTooltipForNextRenderPass(List<FormattedCharSequence> tooltip, ClientTooltipPositioner positioner, boolean override) {
        if (this.inkTooltip.isEmpty() || override) {
            this.inkTooltip = tooltip;
        }
    }

    public void renderInkTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (this.inkTooltip.isEmpty()) {
            return;
        }
        if (mouseX >= 0 && mouseY >= 0) {
            int textWidth = this.inkTooltip.stream().mapToInt(this.font::width).max().orElse(0);
            float scale = Math.min(1.0F, (this.width - 24.0F) / Math.max(1, textWidth));
            int boxWidth = (int) Math.ceil(textWidth * scale);
            int boxHeight = (int) Math.ceil(this.inkTooltip.size() * 13 * scale);
            int left = Math.max(12, Math.min(mouseX + 12, this.width - boxWidth - 12));
            int top = Math.max(12, Math.min(mouseY + 18, this.height - boxHeight - 12));
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 400);
            InkGuiUtility.drawBrush(graphics, left - 10, top - 9, left + boxWidth + 10, top + boxHeight + 9, 0xFF080A08);
            graphics.fill(left - 3, top - 3, left + boxWidth + 3, top + boxHeight + 3, 0xFF080A08);
            InkGuiUtility.drawBrush(graphics, left, top - 5, left + boxWidth, top - 2, 0x80FFFFFF);
            graphics.pose().translate(left, top, 0);
            graphics.pose().scale(scale, scale, 1);
            for (int index = 0; index < this.inkTooltip.size(); index++) {
                graphics.drawString(this.font, this.inkTooltip.get(index), 0, index * 13, 0xFFF0F2EC, false);
            }
            graphics.pose().popPose();
        }
        this.inkTooltip = List.of();
    }

    public void attach(LingtaiScreen host) {
        this.host = host;
    }

    @Override
    protected void init() {
        this.font = InkGuiUtility.getFont();
        this.leftPos = (this.width - this.imageWidth) / 2;
        this.topPos = (this.height - this.imageHeight) / 2;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBg(graphics, partialTick, mouseX, mouseY);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
    }

    @Override
    public void onClose() {
        this.host.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
