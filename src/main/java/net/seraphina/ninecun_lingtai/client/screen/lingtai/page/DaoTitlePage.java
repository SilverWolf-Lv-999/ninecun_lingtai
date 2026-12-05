package net.seraphina.ninecun_lingtai.client.screen.lingtai.page;

import net.seraphina.ninecun_lingtai.client.screen.lingtai.widget.InkButton;
import net.minecraft.client.gui.GuiGraphics;
import net.seraphina.ninecun_lingtai.client.utility.InkGuiUtility;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.seraphina.ninecun_lingtai.client.screen.lingtai.widget.InkEditBox;
import net.minecraft.network.chat.Component;
import net.seraphina.ninecun_lingtai.api.cultivation.CultivationRealm;
import net.seraphina.ninecun_lingtai.api.daotitle.DaoTitleSuffix;
import net.seraphina.ninecun_lingtai.client.player.ClientDaoTitleManager;
import net.seraphina.ninecun_lingtai.common.network.ModNetwork;
import net.seraphina.ninecun_lingtai.common.network.packet.SetDaoTitlePacket;
import net.seraphina.ninecun_lingtai.common.player.DaoTitleSnapshot;
import net.seraphina.ninecun_lingtai.utility.DaoTitleUtility;

public final class DaoTitlePage extends LingtaiPage {
    private EditBox customNameBox;
    private DaoTitleSuffix selectedSuffix = DaoTitleSuffix.IMMORTAL;
    private Button suffixButton;
    private Button saveButton;
    private boolean initializedFromSnapshot;

    public DaoTitlePage() {
        super(Component.translatable("screen.ninecun_lingtai.dao_title.title"));
    }

    @Override
    protected void init() {
        this.font = InkGuiUtility.getFont();
        int panelWidth = 300;
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - 240) / 2;
        String draftName = this.customNameBox == null ? null : this.customNameBox.getValue();
        this.customNameBox = new InkEditBox(this.font, left + 20, top + 56, panelWidth - 40, 20,
                Component.translatable("screen.ninecun_lingtai.dao_title.custom_name"));
        this.customNameBox.setMaxLength(10);
        this.customNameBox.setFilter(value -> value.isEmpty()
                || (value.codePointCount(0, value.length()) <= 10
                && value.codePoints().allMatch(
                codePoint -> Character.UnicodeScript.of(codePoint) == Character.UnicodeScript.HAN
        )));
        this.customNameBox.setHint(Component.translatable("screen.ninecun_lingtai.dao_title.custom_name_hint"));
        DaoTitleSnapshot snapshot = ClientDaoTitleManager.getLocalSnapshot();
        if (!this.initializedFromSnapshot && snapshot != null) {
            this.customNameBox.setValue(snapshot.customName());
            this.selectedSuffix = snapshot.immortalSuffix();
            this.initializedFromSnapshot = true;
        }
        if (draftName != null) {
            this.customNameBox.setValue(draftName);
        }
        this.customNameBox.setBordered(false);
        this.customNameBox.setTextColor(0xFFF5F5F0);
        this.addRenderableWidget(this.customNameBox);
        this.suffixButton = this.addRenderableWidget(Button.builder(getSuffixText(), button -> cycleSuffix())
                .bounds(left + 20, top + 102, panelWidth - 40, 20).build(InkButton::new));
        this.saveButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("screen.ninecun_lingtai.dao_title.save"),
                        button -> save())
                .bounds(left + 20, top + 197, panelWidth - 40, 20).build(InkButton::new));
        updateState();
        this.setInitialFocus(this.customNameBox);
    }

    @Override
    public void tick() {
        super.tick();
        DaoTitleSnapshot snapshot = ClientDaoTitleManager.getLocalSnapshot();
        if (!this.initializedFromSnapshot && snapshot != null) {
            this.customNameBox.setValue(snapshot.customName());
            this.selectedSuffix = snapshot.immortalSuffix();
            this.suffixButton.setMessage(getSuffixText());
            this.initializedFromSnapshot = true;
        }
        updateState();
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        int panelWidth = 300;
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - 240) / 2;
        guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, top + 12, 0xFFF5F5F0);
        guiGraphics.drawString(this.font, Component.translatable("screen.ninecun_lingtai.dao_title.custom_name"), left + 20, top + 37, this.customNameBox.isFocused() ? 0xFFFFFFFF : 0xFFAAAEA6, false);
        guiGraphics.drawString(this.font, Component.translatable("screen.ninecun_lingtai.dao_title.suffix"), left + 20, top + 83, this.suffixButton.isFocused() ? 0xFFFFFFFF : 0xFFAAAEA6, false);
        guiGraphics.drawString(this.font, Component.translatable("screen.ninecun_lingtai.dao_title.preview"), left + 20, top + 137, 0xFFCFD0CB, false);
        DaoTitleSnapshot snapshot = ClientDaoTitleManager.getLocalSnapshot();
        Component previewText;
        if (snapshot == null) {
            previewText = Component.literal("...");
        } else {
            String preview = DaoTitleUtility.getDisplayTitle(new DaoTitleSnapshot(
                    this.customNameBox == null ? snapshot.customName() : this.customNameBox.getValue(),
                    this.selectedSuffix,
                    snapshot.realm(),
                    snapshot.colors()
            ));
            previewText = preview.isBlank()
                    ? Component.translatable("screen.ninecun_lingtai.dao_title.locked")
                    : Component.literal(preview);
        }
        guiGraphics.drawCenteredString(this.font, Component.literal(previewText.getString()), this.width / 2, top + 157, 0xFFF5F5F0);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void cycleSuffix() {
        DaoTitleSuffix[] suffixes = DaoTitleSuffix.values();
        this.selectedSuffix = suffixes[(this.selectedSuffix.ordinal() + 1) % suffixes.length];
        this.suffixButton.setMessage(getSuffixText());
    }

    private Component getSuffixText() {
        return Component.translatable("screen.ninecun_lingtai.dao_title.suffix_value", this.selectedSuffix.getChineseName());
    }

    private void updateState() {
        DaoTitleSnapshot snapshot = ClientDaoTitleManager.getLocalSnapshot();
        boolean unlocked = snapshot != null && snapshot.isUnlocked();
        boolean immortal = unlocked && snapshot.realm() == CultivationRealm.IMMORTAL;
        if (this.suffixButton != null) {
            this.suffixButton.active = immortal;
        }
        if (this.saveButton != null) {
            this.saveButton.active = unlocked
                    && this.customNameBox != null
                    && (this.customNameBox.getValue().trim().isEmpty()
                    || DaoTitleUtility.isValidCustomName(this.customNameBox.getValue().trim()));
        }
    }

    private void save() {
        if (this.saveButton == null || !this.saveButton.active) {
            return;
        }
        ModNetwork.sendToServer(new SetDaoTitlePacket(this.customNameBox.getValue(), this.selectedSuffix.ordinal()));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
