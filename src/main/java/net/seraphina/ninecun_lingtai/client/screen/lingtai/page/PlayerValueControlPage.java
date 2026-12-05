package net.seraphina.ninecun_lingtai.client.screen.lingtai.page;

import net.seraphina.ninecun_lingtai.client.player.ClientPlayerValueControlManager;
import net.seraphina.ninecun_lingtai.client.screen.lingtai.widget.InkButton;
import net.seraphina.ninecun_lingtai.client.utility.InkGuiUtility;
import net.seraphina.ninecun_lingtai.common.network.ModNetwork;
import net.seraphina.ninecun_lingtai.common.network.packet.SetPlayerValueControlSettingsPacket;
import net.seraphina.ninecun_lingtai.common.player.PlayerValueControlSettings;
import net.seraphina.ninecun_lingtai.common.player.PlayerValueControlType;
import net.seraphina.ninecun_lingtai.utility.PlayerValueControlUtility;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.EnumMap;
import java.util.Map;

public final class PlayerValueControlPage extends LingtaiPage {
    private final Map<PlayerValueControlType, Double> draftApplications = new EnumMap<>(PlayerValueControlType.class);
    private PlayerValueControlType selectedType;
    private int observedRevision = -1;
    private boolean dirty;
    private Button resetButton;
    private Button saveButton;
    private Component statusMessage = Component.empty();

    public PlayerValueControlPage() {
        super(Component.translatable("screen.ninecun_lingtai.value_control.title"));
        copySettings(PlayerValueControlSettings.defaultSettings());
    }

    @Override
    protected void init() {
        this.imageWidth = Math.min(308, this.width - 34);
        this.imageHeight = Math.min(220, this.height - 34);
        super.init();
        if (ClientPlayerValueControlManager.isInitialized()
                && this.observedRevision != ClientPlayerValueControlManager.getRevision() && !this.dirty) {
            copySettings(ClientPlayerValueControlManager.getSettings());
            this.observedRevision = ClientPlayerValueControlManager.getRevision();
        }
        for (PlayerValueControlType type : PlayerValueControlType.values()) {
            ValueButton button = this.addRenderableWidget(new ValueButton(type));
            if (type == this.selectedType && button.active) {
                this.setFocused(button);
            }
        }
        int footerLeft = this.leftPos + (this.imageWidth - 246) / 2;
        int footerTop = this.topPos + this.imageHeight - 28;
        this.resetButton = this.addRenderableWidget(Button.builder(
                Component.translatable("screen.ninecun_lingtai.value_control.reset"), button -> resetDrafts())
                .bounds(footerLeft, footerTop, 78, 20).build(InkButton::new));
        this.addRenderableWidget(Button.builder(
                Component.translatable("screen.ninecun_lingtai.value_control.cancel"), button -> onClose())
                .bounds(footerLeft + 84, footerTop, 78, 20).build(InkButton::new));
        this.saveButton = this.addRenderableWidget(Button.builder(
                Component.translatable("screen.ninecun_lingtai.value_control.save"), button -> {
                    ModNetwork.sendToServer(new SetPlayerValueControlSettingsPacket(
                            new PlayerValueControlSettings(this.draftApplications)));
                    this.dirty = false;
                    this.statusMessage = Component.translatable("screen.ninecun_lingtai.value_control.saved");
                    updateButtonState();
                }).bounds(footerLeft + 168, footerTop, 78, 20).build(InkButton::new));
        updateButtonState();
    }

    @Override
    public void tick() {
        updateButtonState();
        int revision = ClientPlayerValueControlManager.getRevision();
        if (revision != this.observedRevision) {
            if (ClientPlayerValueControlManager.isInitialized() && !this.dirty) {
                copySettings(ClientPlayerValueControlManager.getSettings());
            }
            this.observedRevision = revision;
            this.rebuildWidgets();
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title,
                this.leftPos + (this.imageWidth - this.font.width(this.title)) / 2,
                this.topPos + 10, 0xFFFFFFFF, false);
        InkGuiUtility.drawBrush(graphics, this.leftPos + 12, this.topPos + 27,
                this.leftPos + this.imageWidth - 12, this.topPos + 30, 0x50FFFFFF);
        Component hint = Component.translatable(ClientPlayerValueControlManager.isInitialized()
                ? "screen.ninecun_lingtai.value_control.adjust_hint"
                : "screen.ninecun_lingtai.value_control.loading");
        graphics.drawString(this.font, hint, this.leftPos + (this.imageWidth - this.font.width(hint)) / 2,
                this.topPos + 151, 0xFFAAAEA6, false);
        graphics.drawString(this.font, this.statusMessage,
                this.leftPos + (this.imageWidth - this.font.width(this.statusMessage)) / 2,
                this.topPos + this.imageHeight - 45, 0xFFE5E8E1, false);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        return delta != 0 && adjustSelected((int) Math.signum(delta));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if ((keyCode == GLFW.GLFW_KEY_UP || keyCode == GLFW.GLFW_KEY_DOWN)
                && this.getFocused() instanceof ValueButton && adjustSelected(keyCode == GLFW.GLFW_KEY_UP ? 1 : -1)) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private boolean adjustSelected(int step) {
        if (this.selectedType == null || !ClientPlayerValueControlManager.isInitialized()
                || !ClientPlayerValueControlManager.isUnlocked(this.selectedType)) {
            return false;
        }
        double previous = this.draftApplications.get(this.selectedType);
        double updated = Mth.clamp(Math.round(previous * 100) + step, 0, 100) / 100.0D;
        if (updated != previous) {
            this.draftApplications.put(this.selectedType, updated);
            this.dirty = true;
            this.statusMessage = Component.empty();
            updateButtonState();
        }
        return true;
    }

    private void copySettings(PlayerValueControlSettings settings) {
        for (PlayerValueControlType type : PlayerValueControlType.values()) {
            this.draftApplications.put(type, settings.getApplication(type));
        }
    }

    private void resetDrafts() {
        for (PlayerValueControlType type : PlayerValueControlType.values()) {
            if (ClientPlayerValueControlManager.isUnlocked(type)) {
                this.draftApplications.put(type, PlayerValueControlUtility.DEFAULT_APPLICATION);
            }
        }
        this.dirty = true;
        this.statusMessage = Component.empty();
        updateButtonState();
    }

    private void updateButtonState() {
        boolean initialized = ClientPlayerValueControlManager.isInitialized();
        if (this.resetButton != null) {
            this.resetButton.active = initialized && ClientPlayerValueControlManager.hasUnlockedType();
        }
        if (this.saveButton != null) {
            this.saveButton.active = initialized && ClientPlayerValueControlManager.hasUnlockedType() && this.dirty;
        }
        for (var child : this.children()) {
            if (child instanceof ValueButton button) {
                button.active = initialized && ClientPlayerValueControlManager.isUnlocked(button.controlType);
            }
        }
    }

    private final class ValueButton extends Button {
        private final PlayerValueControlType controlType;

        private ValueButton(PlayerValueControlType type) {
            super(Button.builder(Component.translatable("screen.ninecun_lingtai.value_control.field." + type.getSerializedName()),
                    button -> selectedType = type)
                    .bounds(leftPos + 17, topPos + 43 + type.ordinal() * 33, imageWidth - 34, 26));
            this.controlType = type;
            this.active = ClientPlayerValueControlManager.isInitialized() && ClientPlayerValueControlManager.isUnlocked(type);
            this.setTooltip(Tooltip.create(Component.translatable("screen.ninecun_lingtai.value_control.field."
                    + type.getSerializedName() + (this.active ? ".tooltip" : ".locked_tooltip"))));
        }

        @Override
        public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            boolean selected = this.active && selectedType == this.controlType;
            int color = !this.active ? 0xFF656862 : selected ? 0xFFFFFFFF : 0xFFAAAEA6;
            if (selected || this.isHoveredOrFocused()) {
                InkGuiUtility.drawBrush(graphics, this.getX() - 5, this.getY(),
                        this.getX() + this.width + 5, this.getY() + this.height, selected ? 0x18FFFFFF : 0x0BFFFFFF);
            }
            if (selected) {
                InkGuiUtility.drawBrush(graphics, this.getX() - 8, this.getY() + 6,
                        this.getX() - 4, this.getY() + 22, 0xE8FFFFFF);
            }
            graphics.drawString(font, this.getMessage(), this.getX() + 3, this.getY() + 8, color, false);
            Component value = this.active
                    ? Component.translatable("screen.ninecun_lingtai.value_control.percent",
                    Math.round(draftApplications.get(this.controlType) * 100))
                    : Component.translatable("screen.ninecun_lingtai.value_control.locked");
            graphics.drawString(font, value, this.getX() + this.width - font.width(value) - 3,
                    this.getY() + 8, color, false);
        }

        @Override
        protected net.minecraft.network.chat.MutableComponent createNarrationMessage() {
            return this.getMessage().copy().append("，").append(this.active
                    ? Component.translatable("screen.ninecun_lingtai.value_control.percent",
                    Math.round(draftApplications.get(this.controlType) * 100))
                    : Component.translatable("screen.ninecun_lingtai.value_control.locked"))
                    .append("，").append(Component.translatable("screen.ninecun_lingtai.value_control.adjust_hint"));
        }
    }
}
