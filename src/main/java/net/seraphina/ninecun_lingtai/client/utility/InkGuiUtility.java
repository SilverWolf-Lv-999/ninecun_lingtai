package net.seraphina.ninecun_lingtai.client.utility;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.font.FontManager;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

public final class InkGuiUtility {
    private static Font font;

    public static Font getFont() {
        if (font == null) {
            FontManager manager = Minecraft.getInstance().fontManager;
            ResourceLocation fontId = ResourceLocation.fromNamespaceAndPath("ninecun_lingtai", "lingtai");
            font = new Font(id -> manager.fontSets.getOrDefault(
                    id.equals(Style.DEFAULT_FONT) ? fontId : id, manager.missingFontSet), false);
        }
        return font;
    }

    public static void drawBrush(GuiGraphics graphics, int left, int top, int right, int bottom, int color) {
        int width = right - left;
        int height = bottom - top;
        if (width <= 0 || height <= 0) {
            return;
        }
        boolean horizontal = width >= height;
        int length = horizontal ? width : height;
        int thickness = horizontal ? height : width;
        int steps = Math.min(length, 192);
        for (int index = 0; index < steps; index++) {
            float position = (index + 0.5F) / steps;
            float pressure = (float) Math.pow(Math.sin(position * Math.PI), 0.18D);
            int grain = (index * 734287 + left * 9127 + top * 331) & 255;
            float edge = 0.88F + 0.05F * (float) Math.sin(index * 0.19F + top)
                    + 0.04F * (float) Math.sin(index * 0.43F + left) + grain / 8500.0F;
            int breadth = Math.max(1, Math.round(thickness * pressure * edge));
            int offset = (thickness - breadth) / 2;
            int start = index * length / steps;
            int end = (index + 1) * length / steps;
            int alpha = Math.max(1, Math.round((color >>> 24) * (0.92F + grain / 3300.0F)));
            int ink = alpha << 24 | color & 0xFFFFFF;
            if (horizontal) {
                graphics.fill(left + start, top + offset, left + end, top + offset + breadth, ink);
            } else {
                graphics.fill(left + offset, top + start, left + offset + breadth, top + end, ink);
            }
        }
    }
}
