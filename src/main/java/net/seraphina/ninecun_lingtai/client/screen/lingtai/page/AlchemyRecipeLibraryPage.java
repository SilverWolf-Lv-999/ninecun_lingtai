package net.seraphina.ninecun_lingtai.client.screen.lingtai.page;

import net.seraphina.ninecun_lingtai.api.alchemy.AlchemyRecipeClientData;
import net.seraphina.ninecun_lingtai.client.player.ClientAlchemyRecipeManager;
import net.seraphina.ninecun_lingtai.client.screen.AlchemyRecipeReadingScreen;
import net.minecraft.Util;
import net.seraphina.ninecun_lingtai.client.utility.InkGuiUtility;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.seraphina.ninecun_lingtai.client.screen.lingtai.widget.InkEditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class AlchemyRecipeLibraryPage extends LingtaiPage {
    private static final int PREFERRED_IMAGE_WIDTH = 320;
    private static final int PREFERRED_IMAGE_HEIGHT = 250;
    private static final int MINIMUM_IMAGE_WIDTH = 250;
    private static final int MINIMUM_IMAGE_HEIGHT = 190;
    private static final int ROW_HEIGHT = 34;
    private static final int PRIMARY_TEXT_COLOR = 0xFFF5F5F0;
    private static final int MUTED_TEXT_COLOR = 0xFF999C98;
    private static final long DOUBLE_CLICK_INTERVAL_MILLIS = 300L;

    private EditBox searchBox;
    private String searchQuery = "";
    private String cachedQuery;
    private int cachedRevision = -1;
    private List<AlchemyRecipeClientData> filteredEntries = List.of();
    private int scrollRow;
    private ResourceLocation selectedRecipeId;
    private ResourceLocation lastClickedRecipeId;
    private long lastClickTime;

    public AlchemyRecipeLibraryPage() {
        super(
                Component.translatable("screen.ninecun_lingtai.alchemy_recipe_library")
        );
        this.imageWidth = PREFERRED_IMAGE_WIDTH;
        this.imageHeight = PREFERRED_IMAGE_HEIGHT;
    }

    @Override
    protected void init() {
        this.imageWidth = Mth.clamp(this.width - 34, MINIMUM_IMAGE_WIDTH, PREFERRED_IMAGE_WIDTH);
        this.imageHeight = Mth.clamp(this.height - 34, MINIMUM_IMAGE_HEIGHT, PREFERRED_IMAGE_HEIGHT);
        super.init();
        this.searchBox = new InkEditBox(
                this.font,
                this.leftPos + 12,
                this.topPos + 30,
                this.imageWidth - 24,
                18,
                Component.translatable("screen.ninecun_lingtai.search_alchemy_recipes")
        );
        this.searchBox.setMaxLength(80);
        this.searchBox.setHint(
                Component.translatable("screen.ninecun_lingtai.search_alchemy_recipes")
        );
        this.searchBox.setValue(this.searchQuery);
        this.searchBox.setResponder(updatedQuery -> {
            this.searchQuery = updatedQuery;
            this.scrollRow = 0;
        });
        this.searchBox.setBordered(false);
        this.searchBox.setTextColor(0xFFF5F5F0);
        this.addRenderableWidget(this.searchBox);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int panelRight = this.leftPos + this.imageWidth;
        int panelBottom = this.topPos + this.imageHeight;
        guiGraphics.drawCenteredString(
                this.font,
                this.title,
                this.leftPos + this.imageWidth / 2,
                this.topPos + 10,
                PRIMARY_TEXT_COLOR
        );

        int listTop = getListTop();
        int listBottom = getListBottom();
        List<AlchemyRecipeClientData> filteredRecipes = getFilteredRecipes();
        int visibleRows = getVisibleRows();
        int maximumScrollRow = Math.max(0, filteredRecipes.size() - visibleRows);
        this.scrollRow = Mth.clamp(this.scrollRow, 0, maximumScrollRow);

        guiGraphics.enableScissor(this.leftPos + 8, listTop, panelRight - 8, listBottom);
        for (int visibleRowIndex = 0; visibleRowIndex < visibleRows; visibleRowIndex++) {
            int recipeIndex = this.scrollRow + visibleRowIndex;
            if (recipeIndex >= filteredRecipes.size()) {
                break;
            }
            AlchemyRecipeClientData recipe = filteredRecipes.get(recipeIndex);
            int rowTop = listTop + visibleRowIndex * ROW_HEIGHT;
            boolean hovered = mouseX >= this.leftPos + 10
                    && mouseX < panelRight - 10
                    && mouseY >= rowTop
                    && mouseY < rowTop + ROW_HEIGHT - 3;
            boolean selected = recipe.id().equals(this.selectedRecipeId);
            InkGuiUtility.drawBrush(guiGraphics, this.leftPos + 10, rowTop, panelRight - 10,
                    rowTop + ROW_HEIGHT - 3, selected ? 0x1CFFFFFF : hovered ? 0x0EFFFFFF : 0x05FFFFFF);
            int textColor = selected ? 0xFFFFFFFF : hovered ? 0xFFCCD0C7 : 0xFFAAAEA6;
            drawTrimmedText(
                    guiGraphics,
                    recipe.name(),
                    this.leftPos + 17,
                    rowTop + 5,
                    this.imageWidth - 34,
                    textColor
            );
            String description = normalizeText(recipe.description());
            drawTrimmedText(
                    guiGraphics,
                    description.isBlank() ? Component.translatable("screen.ninecun_lingtai.library.no_description").getString() : description,
                    this.leftPos + 17,
                    rowTop + 18,
                    this.imageWidth - 34,
                    selected ? 0xFFE3E6DE : 0xFF92968F
            );
        }
        guiGraphics.disableScissor();

        if (!ClientAlchemyRecipeManager.isInitialized()) {
            guiGraphics.drawCenteredString(
                    this.font,
                    Component.translatable("screen.ninecun_lingtai.loading_alchemy_recipes"),
                    this.leftPos + this.imageWidth / 2,
                    listTop + 18,
                    MUTED_TEXT_COLOR
            );
        } else if (filteredRecipes.isEmpty()) {
            guiGraphics.drawCenteredString(
                    this.font,
                    Component.translatable(this.searchQuery.isBlank()
                            ? "screen.ninecun_lingtai.no_learned_alchemy_recipes"
                            : "screen.ninecun_lingtai.no_matching_alchemy_recipes"),
                    this.leftPos + this.imageWidth / 2,
                    listTop + 18,
                    MUTED_TEXT_COLOR
            );
        }

        guiGraphics.drawCenteredString(
                this.font,
                Component.translatable("screen.ninecun_lingtai.double_click_alchemy_recipe_hint"),
                this.leftPos + this.imageWidth / 2,
                panelBottom - 12,
                MUTED_TEXT_COLOR
        );
        renderScrollBar(guiGraphics, filteredRecipes.size(), visibleRows, listTop, listBottom);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT
                && mouseX >= this.leftPos + 10
                && mouseX < this.leftPos + this.imageWidth - 10
                && mouseY >= getListTop()
                && mouseY < getListBottom()) {
            int visibleRowIndex = ((int) mouseY - getListTop()) / ROW_HEIGHT;
            int recipeIndex = this.scrollRow + visibleRowIndex;
            List<AlchemyRecipeClientData> filteredRecipes = getFilteredRecipes();
            if (recipeIndex >= 0 && recipeIndex < filteredRecipes.size()) {
                AlchemyRecipeClientData recipe = filteredRecipes.get(recipeIndex);
                long clickTime = Util.getMillis();
                boolean doubleClick = recipe.id().equals(this.lastClickedRecipeId)
                        && clickTime - this.lastClickTime <= DOUBLE_CLICK_INTERVAL_MILLIS;
                this.selectedRecipeId = recipe.id();
                this.lastClickedRecipeId = recipe.id();
                this.lastClickTime = clickTime;
                if (doubleClick && this.minecraft != null) {
                    this.minecraft.setScreen(new AlchemyRecipeReadingScreen(recipe, this.host, false));
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        List<AlchemyRecipeClientData> filteredRecipes = getFilteredRecipes();
        int maximumScrollRow = Math.max(0, filteredRecipes.size() - getVisibleRows());
        if (maximumScrollRow <= 0) {
            return super.mouseScrolled(mouseX, mouseY, delta);
        }
        this.scrollRow = Mth.clamp(
                this.scrollRow - (int) Math.signum(delta),
                0,
                maximumScrollRow
        );
        return true;
    }

    private List<AlchemyRecipeClientData> getFilteredRecipes() {
        String normalizedQuery = this.searchQuery.trim().toLowerCase(Locale.ROOT);
        int revision = ClientAlchemyRecipeManager.getRevision();
        if (revision == this.cachedRevision && normalizedQuery.equals(this.cachedQuery)) {
            return this.filteredEntries;
        }
        this.cachedRevision = revision;
        this.cachedQuery = normalizedQuery;
        this.filteredEntries = ClientAlchemyRecipeManager.getLearnedRecipes().stream()
                .filter(recipe -> normalizedQuery.isEmpty()
                        || recipe.name().toLowerCase(Locale.ROOT).contains(normalizedQuery)
                        || recipe.description().toLowerCase(Locale.ROOT).contains(normalizedQuery)
                        || recipe.content().toLowerCase(Locale.ROOT).contains(normalizedQuery)
                        || recipe.id().toString().contains(normalizedQuery))
                .sorted(Comparator.comparing(AlchemyRecipeClientData::name)
                        .thenComparing(recipe -> recipe.id().toString()))
                .toList();
        return this.filteredEntries;
    }

    private void drawTrimmedText(
            GuiGraphics guiGraphics,
            String text,
            int left,
            int top,
            int maximumWidth,
            int color
    ) {
        String displayText = text;
        if (this.font.width(displayText) > maximumWidth) {
            displayText = this.font.plainSubstrByWidth(
                    displayText,
                    Math.max(0, maximumWidth - this.font.width("..."))
            ) + "...";
        }
        guiGraphics.drawString(this.font, displayText, left, top, color, false);
    }

    private void renderScrollBar(
            GuiGraphics guiGraphics,
            int recipeCount,
            int visibleRows,
            int listTop,
            int listBottom
    ) {
        int maximumScrollRow = Math.max(0, recipeCount - visibleRows);
        if (maximumScrollRow <= 0) {
            return;
        }
        int trackLeft = this.leftPos + this.imageWidth - 7;
        int trackHeight = listBottom - listTop;
        int thumbHeight = Math.max(12, trackHeight * visibleRows / recipeCount);
        int thumbTop = listTop + (trackHeight - thumbHeight) * this.scrollRow / maximumScrollRow;
        InkGuiUtility.drawBrush(guiGraphics, trackLeft, listTop, trackLeft + 3, listBottom, 0x24FFFFFF);
        InkGuiUtility.drawBrush(guiGraphics, trackLeft, thumbTop, trackLeft + 2, thumbTop + thumbHeight, 0xFFC9CCC6);
    }

    private int getListTop() {
        return this.topPos + 55;
    }

    private int getListBottom() {
        return this.topPos + this.imageHeight - 20;
    }

    private int getVisibleRows() {
        return Math.max(1, (getListBottom() - getListTop()) / ROW_HEIGHT);
    }

    private static String normalizeText(String text) {
        return text.replace('\n', ' ').replace('\r', ' ').trim();
    }
}
