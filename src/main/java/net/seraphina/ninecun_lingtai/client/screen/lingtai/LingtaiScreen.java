package net.seraphina.ninecun_lingtai.client.screen.lingtai;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.seraphina.ninecun_lingtai.client.utility.InkGuiUtility;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.util.FormattedCharSequence;
import java.util.List;
import net.seraphina.ninecun_lingtai.client.animation.InkTransition;
import net.seraphina.ninecun_lingtai.client.input.ModKeyMappings;
import net.seraphina.ninecun_lingtai.client.render.ink.InkScreenRenderer;
import net.seraphina.ninecun_lingtai.client.screen.lingtai.page.LingtaiPage;
import net.seraphina.ninecun_lingtai.client.screen.lingtai.widget.InkButton;
import net.seraphina.ninecun_lingtai.common.config.ClientConfig;
import org.lwjgl.glfw.GLFW;

import java.util.EnumMap;
import java.util.Map;

public final class LingtaiScreen extends Screen {
    private final Screen parent;
    private final Map<LingtaiSection, LingtaiPage> pages = new EnumMap<>(LingtaiSection.class);
    private final InkScreenRenderer renderer = new InkScreenRenderer();
    private InkTransition transition;
    private LingtaiSection section = LingtaiSection.CULTIVATION;
    private LingtaiSection requestedSection = this.section;
    private LingtaiPage page;
    private float scale;
    private float canvasLeft;
    private float canvasTop;
    private boolean contentFocused = true;
    private boolean closeRequested;
    private boolean renderingPage;

    public LingtaiScreen(Screen parent) {
        super(Component.translatable("screen.ninecun_lingtai.lingtai.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.font = InkGuiUtility.getFont();
        this.scale = Math.min(1.0F, Math.min(this.width * 0.74F / 480.0F, this.height * 0.66F / 320.0F));
        this.canvasLeft = (this.width - 480 * this.scale) * 0.5F;
        this.canvasTop = (this.height - 320 * this.scale) * 0.5F;
        if (this.transition == null) {
            this.transition = new InkTransition(Util.getMillis(), ClientConfig.INK_ANIMATION_DURATION_SCALE.get());
        }
        if (this.page == null) {
            this.page = this.pages.computeIfAbsent(this.section, key -> key.create(this));
        }
        for (LingtaiPage existing : this.pages.values()) {
            existing.init(this.minecraft, 350, 284);
        }
        this.section.refresh();
        for (LingtaiSection entry : LingtaiSection.values()) {
            this.addRenderableWidget(Button.builder(entry.title(), button -> this.select(entry))
                    .bounds(20, 94 + entry.ordinal() * 32, 88, 24)
                    .build(builder -> new InkButton(builder).selectedWhen(() -> this.section == entry)));
        }
        this.addRenderableWidget(Button.builder(Component.translatable("screen.ninecun_lingtai.lingtai.close"),
                button -> this.onClose()).bounds(24, 279, 80, 20).build(InkButton::new));
    }

    private void select(LingtaiSection next) {
        if (this.closeRequested) {
            return;
        }
        this.requestedSection = next;
        if (this.transition.phase() == 0 && this.section != next) {
            this.page.setDragging(false);
            this.transition.start(2, Util.getMillis(), ClientConfig.INK_ANIMATION_DURATION_SCALE.get());
        }
    }

    @Override
    public void tick() {
        if (this.minecraft.player == null || !this.minecraft.player.isAlive()) {
            this.minecraft.setScreen(null);
            return;
        }
        this.page.tick();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        if (this.transition.crossMidpoint(now)) {
            this.section = this.requestedSection;
            this.page = this.pages.computeIfAbsent(this.section, key -> {
                LingtaiPage created = key.create(this);
                created.init(this.minecraft, 350, 284);
                return created;
            });
            this.section.refresh();
            this.contentFocused = true;
        }
        int phase = this.transition.phase();
        float progress = this.transition.progress(now);
        if (this.transition.finish(now)) {
            if (phase == 3) {
                this.minecraft.setScreen(this.parent);
                return;
            }
            if (this.closeRequested) {
                this.transition.start(3, now, ClientConfig.INK_ANIMATION_DURATION_SCALE.get());
            } else if (this.section != this.requestedSection) {
                this.select(this.requestedSection);
            }
            phase = this.transition.phase();
            progress = this.transition.progress(now);
        }
        this.renderer.begin(graphics);
        try {
            this.renderer.drawInk(graphics, this.width, this.height, now,
                    this.canvasLeft / this.width, this.canvasTop / this.height,
                    480 * this.scale / this.width, 320 * this.scale / this.height);
            graphics.pose().pushPose();
            graphics.pose().translate(this.canvasLeft, this.canvasTop, 0);
            graphics.pose().scale(this.scale, this.scale, 1);
            InkGuiUtility.drawBrush(graphics, 116, 22, 120, 296, 0x38FFFFFF);
            graphics.drawString(this.font, this.title, 24, 30, 0xFFF5F5F0, false);
            graphics.drawString(this.font, Component.translatable("screen.ninecun_lingtai.lingtai.subtitle"),
                    24, 49, 0xFFB3B8B0, false);
            InkGuiUtility.drawBrush(graphics, 23, 64, 44, 85, 0x24FFFFFF);
            graphics.drawString(this.font, Component.literal("灵"), 29, 70, 0xFFF5F5F0, false);
            InkGuiUtility.drawBrush(graphics, 14, 98 + this.section.ordinal() * 32, 18,
                    115 + this.section.ordinal() * 32, 0xE8FFFFFF);
            int localMouseX = (int) this.localX(mouseX);
            int localMouseY = (int) this.localY(mouseY);
            super.render(graphics, localMouseX, localMouseY, partialTick);
            graphics.pose().pushPose();
            graphics.pose().translate(118, 20, 0);
            this.renderingPage = true;
            this.page.renderWithTooltip(graphics, phase == 0 ? localMouseX - 118 : -1000,
                    phase == 0 ? localMouseY - 20 : -1000, partialTick);
            this.page.renderInkTooltip(graphics, phase == 0 ? localMouseX - 118 : -1000,
                    phase == 0 ? localMouseY - 20 : -1000);
            this.renderingPage = false;
            graphics.pose().popPose();
            graphics.drawString(this.font, Component.translatable("screen.ninecun_lingtai.lingtai.hint"),
                    139, 301, 0xFFB3B8B0, false);
            graphics.pose().popPose();
        } finally {
            this.renderingPage = false;
            this.renderer.end(graphics, this.width, this.height, phase, progress,
                    (this.canvasLeft + 118 * this.scale) / this.width,
                    (this.canvasTop + 20 * this.scale) / this.height,
                    350 * this.scale / this.width, 284 * this.scale / this.height);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = this.localX(mouseX);
        double y = this.localY(mouseY);
        if (this.closeRequested) {
            return true;
        }
        if (x < 118) {
            this.contentFocused = false;
            return super.mouseClicked(x, y, button);
        }
        if (this.transition.phase() != 0 || x >= 468 || y < 20 || y >= 304) {
            return true;
        }
        this.contentFocused = true;
        this.setFocused(null);
        return this.page.mouseClicked(x - 118, y - 20, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        super.mouseReleased(this.localX(mouseX), this.localY(mouseY), button);
        return this.page.mouseReleased(this.localX(mouseX) - 118, this.localY(mouseY) - 20, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return this.transition.phase() == 0 && this.page.mouseDragged(this.localX(mouseX) - 118,
                this.localY(mouseY) - 20, button, dragX / this.scale, dragY / this.scale);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        return this.transition.phase() == 0 && this.localX(mouseX) >= 118 && this.localX(mouseX) < 468
                && this.localY(mouseY) >= 20 && this.localY(mouseY) < 304
                && this.page.mouseScrolled(this.localX(mouseX) - 118, this.localY(mouseY) - 20, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            this.onClose();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_TAB && Screen.hasControlDown()) {
            LingtaiSection[] sections = LingtaiSection.values();
            this.select(sections[Math.floorMod(this.requestedSection.ordinal() + (Screen.hasShiftDown() ? -1 : 1), sections.length)]);
            return true;
        }
        if (ModKeyMappings.LINGTAI.matches(keyCode, scanCode)
                && !(this.contentFocused && this.page.getFocused() instanceof EditBox)) {
            this.onClose();
            return true;
        }
        if (this.transition.phase() != 0) {
            return true;
        }
        return this.contentFocused ? this.page.keyPressed(keyCode, scanCode, modifiers)
                : super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        return this.transition.phase() == 0 && this.contentFocused && this.page.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        return this.page.keyReleased(keyCode, scanCode, modifiers);
    }

    private double localX(double x) {
        return (x - this.canvasLeft) / this.scale;
    }

    private double localY(double y) {
        return (y - this.canvasTop) / this.scale;
    }

    @Override
    public void onClose() {
        if (this.closeRequested) {
            return;
        }
        this.closeRequested = true;
        if (this.transition.phase() == 0) {
            this.transition.start(3, Util.getMillis(), ClientConfig.INK_ANIMATION_DURATION_SCALE.get());
        }
    }

    public boolean isRenderingPage() {
        return this.renderingPage;
    }

    @Override
    public void setTooltipForNextRenderPass(List<FormattedCharSequence> tooltip, ClientTooltipPositioner positioner, boolean override) {
        if (this.renderingPage) {
            this.page.setTooltipForNextRenderPass(tooltip, (width, height, x, y, tooltipWidth, tooltipHeight) ->
                    DefaultTooltipPositioner.INSTANCE.positionTooltip(350, 284, x, y, tooltipWidth, tooltipHeight), override);
        } else {
            super.setTooltipForNextRenderPass(tooltip, positioner, override);
        }
    }

    @Override
    public void updateNarratedWidget(NarrationElementOutput output) {
        if (this.contentFocused && this.page != null) {
            this.page.updateNarratedWidget(output);
        } else {
            super.updateNarratedWidget(output);
        }
    }

    @Override
    public Component getNarrationMessage() {
        return this.title.copy().append(" ").append(this.section.title());
    }

    @Override
    public void removed() {
        this.renderer.close();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
