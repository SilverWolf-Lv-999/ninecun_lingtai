package net.seraphina.ninecun_lingtai.utility;

import java.util.Random;

public final class QiGuidingLayoutUtility {
    public record Point(float x, float y) {
        public double distanceSquared(Point other) {
            double dx = this.x - other.x;
            double dy = this.y - other.y;
            return dx * dx + dy * dy;
        }
    }

    public static Point[] motes(long seed) {
        Random random = new Random(seed);
        Point[] points = new Point[48];
        for (int i = 0; i < points.length; i++) {
            double angle = i * 2.399963229728653D + random.nextDouble() * 0.35D;
            double radius = 0.70D + random.nextDouble() * 0.34D;
            points[i] = new Point((float) (Math.cos(angle) * radius),
                    (float) (Math.sin(angle) * radius * 0.76D));
        }
        return points;
    }

    public static Point[] circuit(int cycle) {
        float shift = ((cycle % 9) - 4) * 0.004F;
        float[][] anchors = {
                {0, 17.4F}, {-2, 18.5F}, {-2, 20}, {-6.7F, 21}, {-1, 21.3F},
                {0, 19.6F}, {1, 21}, {6.7F, 21}, {2, 20}, {2, 18.5F},
                {0.6F, 17.6F}, {6.2F, 15.6F}, {5, 10}, {2, 8.7F},
                {2.6F, 5}, {1.8F, 1.7F}, {0, 1}, {-1.8F, 1.7F}, {-2.6F, 5},
                {-2, 8.7F}, {-5, 10}, {-6.2F, 15.6F}, {-0.6F, 17.8F},
                {-1.5F, 15}, {0, 12}, {1.5F, 15}, {0, 17.4F}
        };
        Point[] points = new Point[anchors.length];
        for (int i = 0; i < points.length; i++) {
            points[i] = new Point(anchors[i][0] * 0.06F + shift, (anchors[i][1] - 12) * 0.06F);
        }
        return points;
    }

    public static Point[][] meridians(int count) {
        Point[][] paths = new Point[count][];
        float[][] limbs = net.seraphina.ninecun_lingtai.common.cultivation.QiMeditationPose.LIMBS;
        for (int i = 0; i < count; i++) {
            int region = i % 10;
            int primaryCount = (35 - region) / 10 + 1;
            float lane = ((i / 10) % primaryCount + 0.5F) / primaryCount - 0.5F;
            float origin = i < 36 ? 0.0F : 0.06F + ((i * 37) % 78) / 100.0F;
            float extent = i < 36 ? 1.0F : Math.min(1.0F - origin, 0.12F + ((i * 13) % 15) / 100.0F);
            paths[i] = new Point[13];
            for (int j = 0; j < paths[i].length; j++) {
                float t = j / 12.0F;
                float along = origin + extent * t;
                float branch = i < 36 ? 0 : (i % 2 == 0 ? 1 : -1) * 0.55F * t;
                float meander = (float) Math.sin(along * Math.PI * 2.0D + region) * 0.16F;
                float x, y;
                if (region < 2) {
                    x = lane * 6.5F + meander + branch;
                    y = region == 0 ? 0.6F + along * 6.8F : 8.6F + along * 10.8F;
                } else {
                    float[] bone = limbs[region - 2];
                    float dx = bone[3] - bone[0], dy = bone[4] - bone[1];
                    float length = (float) Math.sqrt(dx * dx + dy * dy);
                    float across = lane * 2.8F + meander + branch;
                    x = bone[0] + dx * along - dy / length * across;
                    y = bone[1] + dy * along + dx / length * across;
                }
                paths[i][j] = new Point(x * 0.06F, (y - 12) * 0.06F);
            }
        }
        return paths;
    }

    public static double segmentDistanceSquared(Point point, Point start, Point end) {
        double dx = end.x - start.x;
        double dy = end.y - start.y;
        double length = dx * dx + dy * dy;
        double t = length == 0.0D ? 0.0D : Math.max(0.0D, Math.min(1.0D,
                ((point.x - start.x) * dx + (point.y - start.y) * dy) / length));
        double px = point.x - start.x - dx * t;
        double py = point.y - start.y - dy * t;
        return px * px + py * py;
    }
}
