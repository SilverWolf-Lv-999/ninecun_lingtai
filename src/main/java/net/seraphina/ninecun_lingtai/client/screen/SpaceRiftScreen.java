package net.seraphina.ninecun_lingtai.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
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
import net.seraphina.ninecun_lingtai.common.ability.PlayerSpaceRiftData;
import net.seraphina.ninecun_lingtai.common.ability.SpaceRiftSnapshot;
import net.seraphina.ninecun_lingtai.common.ability.SpaceRiftWaypoint;
import net.seraphina.ninecun_lingtai.common.network.ModNetwork;
import net.seraphina.ninecun_lingtai.common.network.packet.CreateSpaceRiftPacket;
import net.seraphina.ninecun_lingtai.common.network.packet.DeleteSpaceRiftWaypointPacket;
import net.seraphina.ninecun_lingtai.common.network.packet.SaveSpaceRiftWaypointPacket;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Locale;

public final class SpaceRiftScreen extends Screen {
    private static final int PANEL_COLOR = 0xF2181B24;
    private static final int PANEL_BORDER_COLOR = 0xFF75644D;
    private static final int ROW_COLOR = 0xD9282C38;
    private static final int ROW_HOVER_COLOR = 0xE23A3E4A;
    private static final int ROW_SELECTED_COLOR = 0xE252493A;
    private static final int PRIMARY_TEXT_COLOR = 0xFFF0E5CA;
    private static final int SECONDARY_TEXT_COLOR = 0xFFB9B2A4;
    private static final int MUTED_TEXT_COLOR = 0xFF817D75;
    private static final int ROW_HEIGHT = 34;
    private static final int WIDGET_HEIGHT = 20;
    private static final int MAXIMUM_PANEL_WIDTH = 360;
    private static final int MAXIMUM_PANEL_HEIGHT = 300;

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
    private int thisPanelLeft;
    private int thisPanelTop;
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
        String previousX = this.thisXBox == null
                ? formatCoordinate(this.thisSnapshot.currentX())
                : this.thisXBox.getValue();
        String previousY = this.thisYBox == null
                ? formatCoordinate(this.thisSnapshot.currentY())
                : this.thisYBox.getValue();
        String previousZ = this.thisZBox == null
                ? formatCoordinate(this.thisSnapshot.currentZ())
                : this.thisZBox.getValue();
        this.thisPanelWidth = Math.min(MAXIMUM_PANEL_WIDTH, Math.max(280, this.width - 20));
        this.thisPanelHeight = Math.min(MAXIMUM_PANEL_HEIGHT, Math.max(230, this.height - 20));
        this.thisPanelLeft = (this.width - this.thisPanelWidth) / 2;
        this.thisPanelTop = (this.height - this.thisPanelHeight) / 2;
        int fieldGap = 6;
        int fieldWidth = (this.thisPanelWidth - 20 - fieldGap * 2) / 3;
        int fieldTop = this.thisPanelTop + 52;

        this.thisXBox = this.addCoordinateBox(fieldWidth, this.thisPanelLeft + 10, fieldTop, previousX, "x");
        this.thisYBox = this.addCoordinateBox(
                fieldWidth,
                this.thisPanelLeft + 10 + fieldWidth + fieldGap,
                fieldTop,
                previousY,
                "y"
        );
        this.thisZBox = this.addCoordinateBox(
                fieldWidth,
                this.thisPanelLeft + 10 + (fieldWidth + fieldGap) * 2,
                fieldTop,
                previousZ,
                "z"
        );
        this.thisDimensionButton = Button.builder(dimensionLabel(), button -> cycleDimension())
                .bounds(this.thisPanelLeft + 10, this.thisPanelTop + 96, this.thisPanelWidth - 20, WIDGET_HEIGHT)
                .build();
        this.addRenderableWidget(this.thisDimensionButton);

        int footerTop = this.thisPanelTop + this.thisPanelHeight - 26;
        int buttonGap = 4;
        int mainButtonWidth = (this.thisPanelWidth - 20 - buttonGap * 2) / 3;
        int waypointButtonWidth = (this.thisPanelWidth - 20 - buttonGap * 3) / 4;
        this.thisInstantButton = Button.builder(
                        Component.translatable("screen.ninecun_lingtai.space_rift.instant"),
                        button -> {
                            this.thisWaypointMode = true;
                            updateWidgetState();
                        }
                )
                .bounds(this.thisPanelLeft + 10, footerTop, mainButtonWidth, WIDGET_HEIGHT)
                .build();
        this.thisOpenButton = Button.builder(
                        Component.translatable("screen.ninecun_lingtai.space_rift.create"),
                        button -> createFromFields()
                )
                .bounds(
                        this.thisPanelLeft + 10 + mainButtonWidth + buttonGap,
                        footerTop,
                        mainButtonWidth,
                        WIDGET_HEIGHT
                )
                .build();
        this.thisCloseButton = Button.builder(
                        Component.translatable("screen.ninecun_lingtai.close"),
                        button -> onClose()
                )
                .bounds(
                        this.thisPanelLeft + 10 + (mainButtonWidth + buttonGap) * 2,
                        footerTop,
                        mainButtonWidth,
                        WIDGET_HEIGHT
                )
                .build();
        this.thisBackButton = Button.builder(
                        Component.translatable("screen.ninecun_lingtai.space_rift.back"),
                        button -> {
                            this.thisWaypointMode = false;
                            updateWidgetState();
                        }
                )
                .bounds(this.thisPanelLeft + 10, footerTop, waypointButtonWidth, WIDGET_HEIGHT)
                .build();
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
                        this.thisPanelLeft + 10 + waypointButtonWidth + buttonGap,
                        footerTop,
                        waypointButtonWidth,
                        WIDGET_HEIGHT
                )
                .build();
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
                        this.thisPanelLeft + 10 + (waypointButtonWidth + buttonGap) * 2,
                        footerTop,
                        waypointButtonWidth,
                        WIDGET_HEIGHT
                )
                .build();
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
                        this.thisPanelLeft + 10 + (waypointButtonWidth + buttonGap) * 3,
                        footerTop,
                        waypointButtonWidth,
                        WIDGET_HEIGHT
                )
                .build();
        this.addRenderableWidget(this.thisInstantButton);
        this.addRenderableWidget(this.thisOpenButton);
        this.addRenderableWidget(this.thisCloseButton);
        this.addRenderableWidget(this.thisBackButton);
        this.addRenderableWidget(this.thisAddButton);
        this.addRenderableWidget(this.thisDeleteButton);
        this.addRenderableWidget(this.thisOpenWaypointButton);
        this.thisListTop = this.thisPanelTop + 126;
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

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        int panelRight = this.thisPanelLeft + this.thisPanelWidth;
        int panelBottom = this.thisPanelTop + this.thisPanelHeight;
        guiGraphics.fill(this.thisPanelLeft, this.thisPanelTop, panelRight, panelBottom, PANEL_BORDER_COLOR);
        guiGraphics.fill(
                this.thisPanelLeft + 1,
                this.thisPanelTop + 1,
                panelRight - 1,
                panelBottom - 1,
                PANEL_COLOR
        );
        guiGraphics.drawCenteredString(
                this.font,
                this.title,
                this.width / 2,
                this.thisPanelTop + 8,
                PRIMARY_TEXT_COLOR
        );
        guiGraphics.drawString(
                this.font,
                Component.translatable("screen.ninecun_lingtai.space_rift.x"),
                this.thisXBox.getX(),
                this.thisXBox.getY() - 11,
                SECONDARY_TEXT_COLOR,
                false
        );
        guiGraphics.drawString(
                this.font,
                Component.translatable("screen.ninecun_lingtai.space_rift.y"),
                this.thisYBox.getX(),
                this.thisYBox.getY() - 11,
                SECONDARY_TEXT_COLOR,
                false
        );
        guiGraphics.drawString(
                this.font,
                Component.translatable("screen.ninecun_lingtai.space_rift.z"),
                this.thisZBox.getX(),
                this.thisZBox.getY() - 11,
                SECONDARY_TEXT_COLOR,
                false
        );
        guiGraphics.drawString(
                this.font,
                Component.translatable("screen.ninecun_lingtai.space_rift.dimension"),
                this.thisPanelLeft + 10,
                this.thisDimensionButton.getY() - 11,
                SECONDARY_TEXT_COLOR,
                false
        );
        if (this.thisWaypointMode) {
            renderWaypointList(guiGraphics, mouseX, mouseY);
        }
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void renderWaypointList(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        List<SpaceRiftWaypoint> waypoints = this.thisSnapshot.waypoints();
        if (waypoints.isEmpty()) {
            guiGraphics.drawCenteredString(
                    this.font,
                    Component.translatable("screen.ninecun_lingtai.space_rift.empty"),
                    this.width / 2,
                    this.thisListTop + 14,
                    MUTED_TEXT_COLOR
            );
            return;
        }
        int maximumScrollRow = Math.max(0, waypoints.size() - this.thisVisibleRows);
        this.thisScrollRow = Mth.clamp(this.thisScrollRow, 0, maximumScrollRow);
        guiGraphics.enableScissor(
                this.thisPanelLeft + 8,
                this.thisListTop,
                this.thisPanelLeft + this.thisPanelWidth - 8,
                this.thisListBottom
        );
        for (int visibleRow = 0; visibleRow < this.thisVisibleRows; visibleRow++) {
            int waypointIndex = this.thisScrollRow + visibleRow;
            if (waypointIndex >= waypoints.size()) {
                break;
            }
            SpaceRiftWaypoint waypoint = waypoints.get(waypointIndex);
            int rowTop = this.thisListTop + visibleRow * ROW_HEIGHT;
            boolean hovered = mouseX >= this.thisPanelLeft + 10
                    && mouseX < this.thisPanelLeft + this.thisPanelWidth - 10
                    && mouseY >= rowTop
                    && mouseY < rowTop + ROW_HEIGHT - 3;
            int rowColor = waypointIndex == this.thisSelectedWaypointIndex
                    ? ROW_SELECTED_COLOR
                    : (hovered ? ROW_HOVER_COLOR : ROW_COLOR);
            guiGraphics.fill(
                    this.thisPanelLeft + 10,
                    rowTop,
                    this.thisPanelLeft + this.thisPanelWidth - 10,
                    rowTop + ROW_HEIGHT - 3,
                    rowColor
            );
            guiGraphics.drawString(
                    this.font,
                    truncate(waypoint.dimensionId().toString(), this.thisPanelWidth - 34),
                    this.thisPanelLeft + 17,
                    rowTop + 5,
                    PRIMARY_TEXT_COLOR,
                    false
            );
            guiGraphics.drawString(
                    this.font,
                    formatWaypoint(waypoint),
                    this.thisPanelLeft + 17,
                    rowTop + 18,
                    MUTED_TEXT_COLOR,
                    false
            );
        }
        guiGraphics.disableScissor();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.thisWaypointMode
                && button == GLFW.GLFW_MOUSE_BUTTON_LEFT
                && mouseX >= this.thisPanelLeft + 10
                && mouseX < this.thisPanelLeft + this.thisPanelWidth - 10
                && mouseY >= this.thisListTop
                && mouseY < this.thisListBottom) {
            int visibleRow = ((int) mouseY - this.thisListTop) / ROW_HEIGHT;
            int waypointIndex = this.thisScrollRow + visibleRow;
            if (waypointIndex >= 0 && waypointIndex < this.thisSnapshot.waypoints().size()) {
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
        if (!this.thisWaypointMode
                || mouseX < this.thisPanelLeft + 10
                || mouseX >= this.thisPanelLeft + this.thisPanelWidth - 10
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
        EditBox editBox = new EditBox(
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
