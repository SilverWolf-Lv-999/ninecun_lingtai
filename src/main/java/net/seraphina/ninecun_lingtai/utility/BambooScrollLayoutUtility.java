package net.seraphina.ninecun_lingtai.utility;

import java.util.ArrayList;
import java.util.List;

public final class BambooScrollLayoutUtility {
    public static final float SLIP_PITCH = 0.09F;
    public static final float LAYER_THICKNESS = 0.022F;

    public static List<String> split(String content, int charactersPerSlip) {
        if (charactersPerSlip < 1 || charactersPerSlip > 64) {
            throw new IllegalArgumentException("characters_per_slip must be between 1 and 64");
        }
        List<String> slips = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        int characters = 0;
        for (int offset = 0; offset < content.length();) {
            int codePoint = content.codePointAt(offset);
            offset += Character.charCount(codePoint);
            int type = Character.getType(codePoint);
            boolean boundary = codePoint == '\n' || codePoint == '\r'
                    || type == Character.CONNECTOR_PUNCTUATION || type == Character.DASH_PUNCTUATION
                    || type == Character.START_PUNCTUATION || type == Character.END_PUNCTUATION
                    || type == Character.INITIAL_QUOTE_PUNCTUATION || type == Character.FINAL_QUOTE_PUNCTUATION
                    || type == Character.OTHER_PUNCTUATION;
            if (boundary || characters == charactersPerSlip) {
                if (!line.isEmpty()) {
                    slips.add(line.toString());
                    line.setLength(0);
                    characters = 0;
                }
            }
            if (!boundary && !Character.isWhitespace(codePoint) && !Character.isSpaceChar(codePoint)
                    && type != Character.CONTROL && type != Character.FORMAT) {
                line.appendCodePoint(codePoint);
                characters++;
            }
        }
        if (!line.isEmpty()) {
            slips.add(line.toString());
        }
        return slips.isEmpty() ? List.of("") : List.copyOf(slips);
    }

    public static float radius(float slipCount) {
        return (float) Math.sqrt(0.0036D + Math.max(0.0F, slipCount) * SLIP_PITCH * LAYER_THICKNESS / Math.PI);
    }

    public static List<List<String>> splitVolumes(List<String> slips, int maximumSlips) {
        if (maximumSlips < 1) {
            throw new IllegalArgumentException("slips_per_volume must be positive");
        }
        int volumeCount = (slips.size() - 1) / maximumSlips + 1;
        List<List<String>> volumes = new ArrayList<>(volumeCount);
        int offset = 0;
        for (int volume = 0; volume < volumeCount; volume++) {
            int size = (slips.size() - offset + volumeCount - volume - 1) / (volumeCount - volume);
            volumes.add(List.copyOf(slips.subList(offset, offset + size)));
            offset += size;
        }
        return List.copyOf(volumes);
    }

    public static String displayName(String title, String author, int volume, int volumeCount) {
        String name = "《" + title + "》 · ⌈" + (author.isBlank() ? "未知" : author) + "⌋";
        if (volumeCount <= 1) {
            return name;
        }
        return name + " · [" + volumeName(volume, volumeCount) + "]";
    }

    public static String volumeName(int volume, int volumeCount) {
        return volumeCount == 2 ? (volume == 1 ? "上卷" : "下卷")
                : volumeCount == 3 ? (volume == 1 ? "上卷" : volume == 2 ? "中卷" : "下卷")
                : "第" + ChineseNumberUtility.toChineseInteger(volume) + "卷";
    }

    public static List<String> writtenSlips(String title, String author, int volume, int volumeCount,
                                           int charactersPerSlip, List<String> content) {
        List<String> result = new ArrayList<>(split(title, charactersPerSlip));
        if (volumeCount > 1) {
            result.addAll(split(volumeName(volume, volumeCount), charactersPerSlip));
        }
        result.addAll(split(author.isBlank() ? "作者未知" : author + "著", charactersPerSlip));
        result.addAll(content);
        return List.copyOf(result);
    }

    public static SlipPose pose(float slipIndex, float openedSlips, int slipCount) {
        float distance = slipIndex + 0.5F;
        if (distance <= openedSlips) {
            return new SlipPose(-distance * SLIP_PITCH, 0.0F, 0.0F);
        }
        float outerRadius = radius(slipCount - openedSlips);
        float localRadius = radius(slipCount - distance);
        float angle = (outerRadius - localRadius) * (float) (2.0D * Math.PI) / LAYER_THICKNESS;
        return new SlipPose(-openedSlips * SLIP_PITCH - localRadius * (float) Math.sin(angle),
                outerRadius - localRadius * (float) Math.cos(angle), angle);
    }

    public record SlipPose(float x, float z, float angle) {
    }
}
