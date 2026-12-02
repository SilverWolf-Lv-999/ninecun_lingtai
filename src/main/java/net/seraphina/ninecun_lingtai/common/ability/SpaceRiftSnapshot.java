package net.seraphina.ninecun_lingtai.common.ability;

import net.minecraft.resources.ResourceLocation;

import java.util.List;

public record SpaceRiftSnapshot(
        ResourceLocation currentDimensionId,
        double currentX,
        double currentY,
        double currentZ,
        List<ResourceLocation> dimensionIds,
        List<SpaceRiftWaypoint> waypoints
) {
    public SpaceRiftSnapshot {
        dimensionIds = List.copyOf(dimensionIds);
        waypoints = List.copyOf(waypoints);
    }
}
