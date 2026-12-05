package net.seraphina.ninecun_lingtai.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.Input;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.seraphina.ninecun_lingtai.client.animation.InkTransition;
import net.seraphina.ninecun_lingtai.client.render.ink.InkScreenRenderer;
import net.seraphina.ninecun_lingtai.client.screen.lingtai.widget.InkButton;
import net.seraphina.ninecun_lingtai.client.screen.lingtai.widget.InkEditBox;
import net.seraphina.ninecun_lingtai.client.utility.InkGuiUtility;
import net.seraphina.ninecun_lingtai.common.ability.PlayerSpaceRiftData;
import net.seraphina.ninecun_lingtai.common.ability.SpaceRiftSnapshot;
import net.seraphina.ninecun_lingtai.common.ability.SpaceRiftWaypoint;
import net.seraphina.ninecun_lingtai.common.config.ClientConfig;
import net.seraphina.ninecun_lingtai.common.network.ModNetwork;
import net.seraphina.ninecun_lingtai.common.network.packet.CreateSpaceRiftPacket;
import net.seraphina.ninecun_lingtai.common.network.packet.DeleteSpaceRiftWaypointPacket;
import net.seraphina.ninecun_lingtai.common.network.packet.SaveSpaceRiftWaypointPacket;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Locale;

public final class SpaceRiftScreen extends Screen {
    private static final int ROW_HEIGHT = 34;
    private static final int WIDGET_HEIGHT = 20;

    private final InkScreenRenderer renderer = new InkScreenRenderer();
    private InkTransition transition;
    private float scale;
    private float canvasLeft;
    private float canvasTop;
    private boolean closeRequested;
    private SpaceRiftSnapshot thisSnapshot;
    private ResourceLocation thisSelectedDimensionId;
    private EditBox thisXBox;
    private EditBox thisYBox;
    private EditBox thisZBox;
    private Button thisDimensionButton;
    private Button thisInstantButton;
    private Button thisOpenButton;
    private Button thisCloseButton;
    private Button thisBackButton;
    private Button thisAddButton;
    private Button thisDeleteButton;
    private Button thisOpenWaypointButton;
    private boolean thisWaypointMode;
    private int thisSelectedWaypointIndex = -1;
    private int thisScrollRow;
    private int thisPanelWidth;
    private int thisPanelHeight;
    private int thisListTop;
    private int thisListBottom;
    private int thisVisibleRows;

    public SpaceRiftScreen(SpaceRiftSnapshot snapshot) {
        super(Component.translatable("screen.ninecun_lingtai.space_rift.title"));
        this.thisSnapshot = snapshot;
        this.thisSelectedDimensionId = snapshot.currentDimensionId();
    }

    @Override
    protected void init() {
        this.font = InkGuiUtility.getFont();
        this.scale = Math.min(1.0F, Math.min(this.width * 0.74F / 360.0F, this.height * 0.66F / 300.0F));
        this.canvasLeft = (this.width - 360 * this.scale) * 0.5F;
        this.canvasTop = (this.height - 300 * this.scale) * 0.5F;
        if (this.transition == null) {
            this.transition = new InkTransition(Util.getMillis(), ClientConfig.INK_ANIMATION_DURATION_SCALE.get());
        }
        String previousX = this.thisXBox == null
                ? formatCoordinate(this.thisSnapshot.currentX())
                : this.thisXBox.getValue();
        String previousY = this.thisYBox == null
                ? formatCoordinate(this.thisSnapshot.currentY())
                : this.thisYBox.getValue();
        String previousZ = this.thisZBox == null
                ? formatCoordinate(this.thisSnapshot.currentZ())
                : this.thisZBox.getValue();
        this.thisPanelWidth = 360;
        this.thisPanelHeight = 300;
        int fieldGap = 6;
        int fieldWidth = (this.thisPanelWidth - 20 - fieldGap * 2) / 3;
        int fieldTop = 52;

        this.thisXBox = this.addCoordinateBox(fieldWidth, 10, fieldTop, previousX, "x");
        this.thisYBox = this.addCoordinateBox(
                fieldWidth,
                10 + fieldWidth + fieldGap,
                fieldTop,
                previousY,
                "y"
        );
        this.thisZBox = this.addCoordinateBox(
                fieldWidth,
                10 + (fieldWidth + fieldGap) * 2,
                fieldTop,
                previousZ,
                "z"
        );
        this.thisDimensionButton = Button.builder(dimensionLabel(), button -> cycleDimension())
                .bounds(10, 96, this.thisPanelWidth - 20, WIDGET_HEIGHT)
                .build(InkButton::new);
        this.addRenderableWidget(this.thisDimensionButton);

        int footerTop = this.thisPanelHeight - 26;
        int buttonGap = 4;
        int mainButtonWidth = (this.thisPanelWidth - 20 - buttonGap * 2) / 3;
        int waypointButtonWidth = (this.thisPanelWidth - 20 - buttonGap * 3) / 4;
        this.thisInstantButton = Button.builder(
                        Component.translatable("screen.ninecun_lingtai.space_rift.instant"),
                        button -> switchPage()
                )
                .bounds(10, footerTop, mainButtonWidth, WIDGET_HEIGHT)
                .build(InkButton::new);
        this.thisOpenButton = Button.builder(
                        Component.translatable("screen.ninecun_lingtai.space_rift.create"),
                        button -> createFromFields()
                )
                .bounds(
                        10 + mainButtonWidth + buttonGap,
                        footerTop,
                        mainButtonWidth,
                        WIDGET_HEIGHT
                )
                .build(InkButton::new);
        this.thisCloseButton = Button.builder(
                        Component.translatable("screen.ninecun_lingtai.close"),
                        button -> onClose()
                )
                .bounds(
                        10 + (mainButtonWidth + buttonGap) * 2,
                        footerTop,
                        mainButtonWidth,
                        WIDGET_HEIGHT
                )
                .build(InkButton::new);
        this.thisBackButton = Button.builder(
                        Component.translatable("screen.ninecun_lingtai.space_rift.back"),
                        button -> switchPage()
                )
                .bounds(10, footerTop, waypointButtonWidth, WIDGET_HEIGHT)
                .build(InkButton::new);
        this.thisAddButton = Button.builder(
                        Component.translatable("screen.ninecun_lingtai.space_rift.add"),
                        button -> {
                            SpaceRiftWaypoint waypoint = parseWaypoint();
                            if (waypoint != null) {
                                ModNetwork.sendToServer(new SaveSpaceRiftWaypointPacket(waypoint));
                            }
                        }
                )
                .bounds(
                        10 + waypointButtonWidth + buttonGap,
                        footerTop,
                        waypointButtonWidth,
                        WIDGET_HEIGHT
                )
                .build(InkButton::new);
        this.thisDeleteButton = Button.builder(
                        Component.translatable("screen.ninecun_lingtai.space_rift.delete"),
                        button -> {
                            SpaceRiftWaypoint waypoint = getSelectedWaypoint();
                            if (waypoint != null) {
                                ModNetwork.sendToServer(new DeleteSpaceRiftWaypointPacket(waypoint));
                            }
                        }
                )
                .bounds(
                        10 + (waypointButtonWidth + buttonGap) * 2,
                        footerTop,
                        waypointButtonWidth,
                        WIDGET_HEIGHT
                )
                .build(InkButton::new);
        this.thisOpenWaypointButton = Button.builder(
                        Component.translatable("screen.ninecun_lingtai.space_rift.open_waypoint"),
                        button -> {
                            SpaceRiftWaypoint waypoint = getSelectedWaypoint();
                            if (waypoint != null) {
                                ModNetwork.sendToServer(new CreateSpaceRiftPacket(waypoint));
                                onClose();
                            }
                        }
                )
                .bounds(
                        10 + (waypointButtonWidth + buttonGap) * 3,
                        footerTop,
                        waypointButtonWidth,
                        WIDGET_HEIGHT
                )
                .build(InkButton::new);
        this.addRenderableWidget(this.thisInstantButton);
        this.addRenderableWidget(this.thisOpenButton);
        this.addRenderableWidget(this.thisCloseButton);
        this.addRenderableWidget(this.thisBackButton);
        this.addRenderableWidget(this.thisAddButton);
        this.addRenderableWidget(this.thisDeleteButton);
        this.addRenderableWidget(this.thisOpenWaypointButton);
        this.thisListTop = 126;
        this.thisListBottom = footerTop - 5;
        this.thisVisibleRows = Math.max(1, (this.thisListBottom - this.thisListTop) / ROW_HEIGHT);
        updateWidgetState();
    }

    @Override
    public void tick() {
        super.tick();
        this.thisXBox.tick();
        this.thisYBox.tick();
        this.thisZBox.tick();
    }

    private void switchPage() {
        if (this.closeRequested || this.transition.phase() != 0) {
            return;
        }
        this.setDragging(false);
        this.transition.start(2, Util.getMillis(), ClientConfig.INK_ANIMATION_DURATION_SCALE.get());
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        if (this.transition.crossMidpoint(now)) {
            this.thisWaypointMode = !this.thisWaypointMode;
            this.setFocused(null);
            updateWidgetState();
        }
        int phase = this.transition.phase();
        float progress = this.transition.progress(now);
        if (this.transition.finish(now)) {
            if (phase == 3) {
                this.minecraft.setScreen(null);
                return;
            }
            if (this.closeRequested) {
                this.transition.start(3, now, ClientConfig.INK_ANIMATION_DURATION_SCALE.get());
            }
            phase = this.transition.phase();
            progress = this.transition.progress(now);
        }
        if (phase != 0 || this.closeRequested) {
            mouseX = -1000;
            mouseY = -1000;
        } else {
            mouseX = (int) ((mouseX - this.canvasLeft) / this.scale);
            mouseY = (int) ((mouseY - this.canvasTop) / this.scale);
        }
        this.renderer.begin(guiGraphics);
        guiGraphics.pose().pushPose();
        try {
            this.renderer.drawInk(guiGraphics, this.width, this.height, now,
                    this.canvasLeft / this.width, this.canvasTop / this.height,
                    this.thisPanelWidth * this.scale / this.width, this.thisPanelHeight * this.scale / this.height);
            guiGraphics.pose().translate(this.canvasLeft, this.canvasTop, 0);
            guiGraphics.pose().scale(this.scale, this.scale, 1);
            guiGraphics.drawCenteredString(this.font, this.title, this.thisPanelWidth / 2, 5, 0xFFF5F5F0);
            guiGraphics.drawCenteredString(this.font,
                    Component.translatable("screen.ninecun_lingtai.space_rift.subtitle"),
                    this.thisPanelWidth / 2, 21, 0xFFB3B8B0);
            InkGuiUtility.drawBrush(guiGraphics, 10, 33, this.thisPanelWidth - 10, 35, 0x38FFFFFF);
            guiGraphics.drawString(
                    this.font,
                    Component.translatable("screen.ninecun_lingtai.space_rift.x"),
                    this.thisXBox.getX(),
                    this.thisXBox.getY() - 11,
                    0xFFB3B8B0,
                    false
            );
            guiGraphics.drawString(
                    this.font,
                    Component.translatable("screen.ninecun_lingtai.space_rift.y"),
                    this.thisYBox.getX(),
                    this.thisYBox.getY() - 11,
                    0xFFB3B8B0,
                    false
            );
            guiGraphics.drawString(
                    this.font,
                    Component.translatable("screen.ninecun_lingtai.space_rift.z"),
                    this.thisZBox.getX(),
                    this.thisZBox.getY() - 11,
                    0xFFB3B8B0,
                    false
            );
            guiGraphics.drawString(
                    this.font,
                    Component.translatable("screen.ninecun_lingtai.space_rift.dimension"),
                    10,
                    this.thisDimensionButton.getY() - 11,
                    0xFFB3B8B0,
                    false
            );
            if (this.thisWaypointMode) {
                renderWaypointList(guiGraphics, mouseX, mouseY);
            } else {
                InkGuiUtility.drawBrush(guiGraphics, 156, 151, 204, 194, 0x18FFFFFF);
                guiGraphics.drawCenteredString(this.font, Component.literal("虚"), 180, 166, 0xFFF5F5F0);
                guiGraphics.drawCenteredString(this.font,
                        Component.translatable("screen.ninecun_lingtai.space_rift.hint"),
                        this.thisPanelWidth / 2, 213, 0xFFB3B8B0);
            }
            super.render(guiGraphics, mouseX, mouseY, partialTick);
        } finally {
            guiGraphics.pose().popPose();
            this.renderer.end(guiGraphics, this.width, this.height, phase, progress,
                    this.canvasLeft / this.width, (this.canvasTop + this.thisListTop * this.scale) / this.height,
                    this.thisPanelWidth * this.scale / this.width,
                    (this.thisPanelHeight - this.thisListTop) * this.scale / this.height);
        }
    }

    private void renderWaypointList(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        List<SpaceRiftWaypoint> waypoints = this.thisSnapshot.waypoints();
        if (waypoints.isEmpty()) {
            guiGraphics.drawCenteredString(
                    this.font,
                    Component.translatable("screen.ninecun_lingtai.space_rift.empty"),
                    this.thisPanelWidth / 2,
                    this.thisListTop + 14,
                    0xFF8B9188
            );
            return;
        }
        int maximumScrollRow = Math.max(0, waypoints.size() - this.thisVisibleRows);
        this.thisScrollRow = Mth.clamp(this.thisScrollRow, 0, maximumScrollRow);
        guiGraphics.enableScissor(
                (int) Math.floor(this.canvasLeft + 8 * this.scale),
                (int) Math.floor(this.canvasTop + this.thisListTop * this.scale),
                (int) Math.ceil(this.canvasLeft + (this.thisPanelWidth - 8) * this.scale),
                (int) Math.ceil(this.canvasTop + this.thisListBottom * this.scale)
        );
        for (int visibleRow = 0; visibleRow < this.thisVisibleRows; visibleRow++) {
            int waypointIndex = this.thisScrollRow + visibleRow;
            if (waypointIndex >= waypoints.size()) {
                break;
            }
            SpaceRiftWaypoint waypoint = waypoints.get(waypointIndex);
            int rowTop = this.thisListTop + visibleRow * ROW_HEIGHT;
            boolean hovered = mouseX >= 10
                    && mouseX < this.thisPanelWidth - 10
                    && mouseY >= rowTop
                    && mouseY < rowTop + ROW_HEIGHT - 3;
            boolean selected = waypointIndex == this.thisSelectedWaypointIndex;
            InkGuiUtility.drawBrush(guiGraphics,
                    10,
                    rowTop,
                    this.thisPanelWidth - 10,
                    rowTop + ROW_HEIGHT - 3,
                    selected ? 0x28FFFFFF : hovered ? 0x18FFFFFF : 0x08FFFFFF
            );
            if (selected) {
                InkGuiUtility.drawBrush(guiGraphics, 10, rowTop + 5, 13, rowTop + ROW_HEIGHT - 8, 0xD8FFFFFF);
            }
            guiGraphics.drawString(
                    this.font,
                    truncate(waypoint.dimensionId().toString(), this.thisPanelWidth - 34),
                    17,
                    rowTop + 5,
                    selected ? 0xFFFFFFFF : 0xFFAAAEA6,
                    false
            );
            guiGraphics.drawString(
                    this.font,
                    formatWaypoint(waypoint),
                    17,
                    rowTop + 18,
                    0xFF8B9188,
                    false
            );
        }
        guiGraphics.disableScissor();
        if (maximumScrollRow > 0) {
            int trackHeight = this.thisVisibleRows * ROW_HEIGHT - 3;
            int thumbHeight = Math.max(12, trackHeight * this.thisVisibleRows / waypoints.size());
            int thumbTop = this.thisListTop + (trackHeight - thumbHeight) * this.thisScrollRow / maximumScrollRow;
            InkGuiUtility.drawBrush(guiGraphics, this.thisPanelWidth - 6, this.thisListTop,
                    this.thisPanelWidth - 4, this.thisListTop + trackHeight, 0x28FFFFFF);
            InkGuiUtility.drawBrush(guiGraphics, this.thisPanelWidth - 6, thumbTop,
                    this.thisPanelWidth - 4, thumbTop + thumbHeight, 0xA0FFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.closeRequested || this.transition.phase() != 0) {
            return true;
        }
        mouseX = (mouseX - this.canvasLeft) / this.scale;
        mouseY = (mouseY - this.canvasTop) / this.scale;
        if (this.thisWaypointMode
                && button == GLFW.GLFW_MOUSE_BUTTON_LEFT
                && mouseX >= 10
                && mouseX < this.thisPanelWidth - 10
                && mouseY >= this.thisListTop
                && mouseY < this.thisListBottom) {
            int visibleRow = ((int) mouseY - this.thisListTop) / ROW_HEIGHT;
            int waypointIndex = this.thisScrollRow + visibleRow;
            if (visibleRow < this.thisVisibleRows && waypointIndex >= 0
                    && waypointIndex < this.thisSnapshot.waypoints().size()
                    && mouseY < this.thisListTop + visibleRow * ROW_HEIGHT + ROW_HEIGHT - 3) {
                this.thisSelectedWaypointIndex = waypointIndex;
                SpaceRiftWaypoint waypoint = this.thisSnapshot.waypoints().get(waypointIndex);
                this.thisSelectedDimensionId = waypoint.dimensionId();
                this.thisXBox.setValue(formatCoordinate(waypoint.x()));
                this.thisYBox.setValue(formatCoordinate(waypoint.y()));
                this.thisZBox.setValue(formatCoordinate(waypoint.z()));
                updateWidgetState();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (this.closeRequested || this.transition.phase() != 0) {
            return true;
        }
        mouseX = (mouseX - this.canvasLeft) / this.scale;
        mouseY = (mouseY - this.canvasTop) / this.scale;
        if (!this.thisWaypointMode
                || mouseX < 10
                || mouseX >= this.thisPanelWidth - 10
                || mouseY < this.thisListTop
                || mouseY >= this.thisListBottom) {
            return super.mouseScrolled(mouseX, mouseY, delta);
        }
        int maximumScrollRow = Math.max(
                0,
                this.thisSnapshot.waypoints().size() - this.thisVisibleRows
        );
        if (maximumScrollRow <= 0) {
            return super.mouseScrolled(mouseX, mouseY, delta);
        }
        this.thisScrollRow = Mth.clamp(
                this.thisScrollRow - (int) Math.signum(delta),
                0,
                maximumScrollRow
        );
        return true;
    }

    public void updateSnapshot(SpaceRiftSnapshot snapshot) {
        SpaceRiftWaypoint selectedWaypoint = getSelectedWaypoint();
        this.thisSnapshot = snapshot;
        this.thisSelectedWaypointIndex = selectedWaypoint == null
                ? -1
                : snapshot.waypoints().indexOf(selectedWaypoint);
        if (!snapshot.dimensionIds().contains(this.thisSelectedDimensionId)) {
            this.thisSelectedDimensionId = snapshot.currentDimensionId();
        }
        updateWidgetState();
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return super.mouseReleased((mouseX - this.canvasLeft) / this.scale,
                (mouseY - this.canvasTop) / this.scale, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return !this.closeRequested && this.transition.phase() == 0
                && super.mouseDragged((mouseX - this.canvasLeft) / this.scale,
                (mouseY - this.canvasTop) / this.scale, button, dragX / this.scale, dragY / this.scale);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            this.onClose();
            return true;
        }
        return this.closeRequested || this.transition.phase() != 0
                || super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        return !this.closeRequested && this.transition.phase() == 0 && super.charTyped(codePoint, modifiers);
    }

    @Override
    public void onClose() {
        if (this.closeRequested) {
            return;
        }
        this.closeRequested = true;
        this.setDragging(false);
        if (this.transition.phase() == 0) {
            this.transition.start(3, Util.getMillis(), ClientConfig.INK_ANIMATION_DURATION_SCALE.get());
        }
    }

    @Override
    public void removed() {
        this.renderer.close();
    }

    private void updateWidgetState() {
        if (this.thisDimensionButton == null) {
            return;
        }
        boolean hasDimensions = !this.thisSnapshot.dimensionIds().isEmpty();
        if (!hasDimensions) {
            this.thisSelectedDimensionId = null;
        } else if (!this.thisSnapshot.dimensionIds().contains(this.thisSelectedDimensionId)) {
            this.thisSelectedDimensionId = this.thisSnapshot.currentDimensionId();
        }
        this.thisDimensionButton.setMessage(dimensionLabel());
        this.thisDimensionButton.active = hasDimensions;
        this.thisInstantButton.visible = !this.thisWaypointMode;
        this.thisOpenButton.visible = !this.thisWaypointMode;
        this.thisCloseButton.visible = !this.thisWaypointMode;
        this.thisBackButton.visible = this.thisWaypointMode;
        this.thisAddButton.visible = this.thisWaypointMode;
        this.thisDeleteButton.visible = this.thisWaypointMode;
        this.thisOpenWaypointButton.visible = this.thisWaypointMode;
        boolean validCoordinate = parseWaypoint() != null;
        this.thisOpenButton.active = validCoordinate;
        this.thisAddButton.active = validCoordinate
                && this.thisSnapshot.waypoints().size() < PlayerSpaceRiftData.MAXIMUM_WAYPOINTS;
        this.thisDeleteButton.active = this.thisSelectedWaypointIndex >= 0;
        this.thisOpenWaypointButton.active = this.thisSelectedWaypointIndex >= 0;
    }

    private EditBox addCoordinateBox(int fieldWidth, int x, int y, String value, String axis) {
        EditBox editBox = new InkEditBox(
                this.font,
                x,
                y,
                fieldWidth,
                WIDGET_HEIGHT,
                Component.translatable("screen.ninecun_lingtai.space_rift." + axis)
        );
        editBox.setMaxLength(24);
        editBox.setFilter(text -> text.isEmpty() || text.matches("[-+]?\\d*(\\.\\d*)?"));
        editBox.setValue(value);
        editBox.setResponder(ignored -> updateWidgetState());
        this.addRenderableWidget(editBox);
        return editBox;
    }

    private void cycleDimension() {
        List<ResourceLocation> dimensionIds = this.thisSnapshot.dimensionIds();
        if (dimensionIds.isEmpty()) {
            return;
        }
        int currentIndex = dimensionIds.indexOf(this.thisSelectedDimensionId);
        this.thisSelectedDimensionId = dimensionIds.get((currentIndex + 1) % dimensionIds.size());
        updateWidgetState();
    }

    private SpaceRiftWaypoint parseWaypoint() {
        if (this.thisSelectedDimensionId == null
                || this.thisXBox == null
                || this.thisYBox == null
                || this.thisZBox == null) {
            return null;
        }
        try {
            return new SpaceRiftWaypoint(
                    this.thisSelectedDimensionId,
                    Double.parseDouble(this.thisXBox.getValue()),
                    Double.parseDouble(this.thisYBox.getValue()),
                    Double.parseDouble(this.thisZBox.getValue())
            );
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private SpaceRiftWaypoint getSelectedWaypoint() {
        return this.thisSelectedWaypointIndex >= 0
                && this.thisSelectedWaypointIndex < this.thisSnapshot.waypoints().size()
                ? this.thisSnapshot.waypoints().get(this.thisSelectedWaypointIndex)
                : null;
    }

    private void createFromFields() {
        SpaceRiftWaypoint waypoint = parseWaypoint();
        if (waypoint == null) {
            return;
        }
        ModNetwork.sendToServer(new CreateSpaceRiftPacket(waypoint));
        onClose();
    }

    private Component dimensionLabel() {
        return this.thisSelectedDimensionId == null
                ? Component.translatable("screen.ninecun_lingtai.space_rift.no_dimension")
                : Component.literal(this.thisSelectedDimensionId.toString());
    }

    private String truncate(String text, int maximumWidth) {
        if (this.font.width(text) <= maximumWidth) {
            return text;
        }
        return this.font.plainSubstrByWidth(text, Math.max(0, maximumWidth - this.font.width("..."))) + "...";
    }

    private static String formatWaypoint(SpaceRiftWaypoint waypoint) {
        return String.format(
                Locale.ROOT,
                "%.1f, %.1f, %.1f",
                waypoint.x(),
                waypoint.y(),
                waypoint.z()
        );
    }

    private static String formatCoordinate(double value) {
        return Math.abs(value - Math.rint(value)) < 1.0E-6D
                ? Long.toString(Math.round(value))
                : String.format(Locale.ROOT, "%.3f", value);
    }

    public static boolean applyMovementInput(Input input) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft.screen instanceof SpaceRiftScreen) || minecraft.player == null) {
            return false;
        }
        Options options = minecraft.options;
        long window = minecraft.getWindow().getWindow();
        input.up = isDown(options.keyUp, window);
        input.down = isDown(options.keyDown, window);
        input.left = isDown(options.keyLeft, window);
        input.right = isDown(options.keyRight, window);
        input.forwardImpulse = input.up == input.down ? 0.0F : (input.up ? 1.0F : -1.0F);
        input.leftImpulse = input.left == input.right ? 0.0F : (input.left ? 1.0F : -1.0F);
        input.jumping = isDown(options.keyJump, window);
        input.shiftKeyDown = isDown(options.keyShift, window);
        return true;
    }

    private static boolean isDown(KeyMapping keyMapping, long window) {
        return InputConstants.isKeyDown(window, keyMapping.getKey().getValue());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
