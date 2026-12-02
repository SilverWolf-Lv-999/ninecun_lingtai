package net.seraphina.ninecun_lingtai.utility;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class SpaceRiftGeometryUtility {
    public static final float RADIUS = 2.12F;

    public static Vec3 centerOffset(Vec3 normal) {
        return new Vec3(0, 1, 0).subtract(normal.scale(normal.y)).scale(RADIUS);
    }

    public static Vec3 right(Vec3 normal) {
        return (Math.abs(normal.y) > 0.98 ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0)).cross(normal).normalize();
    }

    public static boolean crosses(Vec3 previous, Vec3 current, Vec3 center, Vec3 normal, int age) {
        double before = previous.subtract(center).dot(normal);
        double after = current.subtract(center).dot(normal);
        if (before * after >= 0 || previous.distanceToSqr(current) > 256) return false;
        Vec3 hit = previous.lerp(current, before / (before - after)).subtract(center);
        Vec3 right = right(normal);
        double angle = Math.atan2(hit.dot(normal.cross(right)), hit.dot(right));
        double seconds = Math.min(age, 200 - age) / 20.0;
        double t = Mth.clamp((seconds - 0.19) / (0.88 - 0.19), 0, 1);
        double radius = RADIUS * t * t * (3 - 2 * t)
                * (0.69 + 0.047 * Math.sin(angle * 7 + 1) + 0.035 * Math.cos(angle * 11));
        return radius > 0 && hit.lengthSqr() < radius * radius;
    }

    public static Vec3 mapPosition(Vec3 position, Vec3 source, Vec3 target) {
        return target.add(position.subtract(source));
    }
}
