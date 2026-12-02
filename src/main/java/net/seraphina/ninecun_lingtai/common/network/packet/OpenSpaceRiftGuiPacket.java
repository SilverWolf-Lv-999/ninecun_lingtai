package net.seraphina.ninecun_lingtai.common.network.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.seraphina.ninecun_lingtai.client.space.ClientSpaceRiftManager;
import net.seraphina.ninecun_lingtai.common.ability.SpaceRiftSnapshot;
import net.seraphina.ninecun_lingtai.common.ability.SpaceRiftWaypoint;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public record OpenSpaceRiftGuiPacket(SpaceRiftSnapshot snapshot) {
    public static void encode(OpenSpaceRiftGuiPacket packet, FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(packet.snapshot.currentDimensionId());
        buffer.writeDouble(packet.snapshot.currentX());
        buffer.writeDouble(packet.snapshot.currentY());
        buffer.writeDouble(packet.snapshot.currentZ());
        buffer.writeVarInt(packet.snapshot.dimensionIds().size());
        packet.snapshot.dimensionIds().forEach(buffer::writeResourceLocation);
        buffer.writeVarInt(packet.snapshot.waypoints().size());
        packet.snapshot.waypoints().forEach(waypoint -> waypoint.write(buffer));
    }

    public static OpenSpaceRiftGuiPacket decode(FriendlyByteBuf buffer) {
        ResourceLocation currentDimensionId = buffer.readResourceLocation();
        double currentX = buffer.readDouble();
        double currentY = buffer.readDouble();
        double currentZ = buffer.readDouble();
        int dimensionCount = buffer.readVarInt();
        List<ResourceLocation> dimensionIds = new ArrayList<>(dimensionCount);
        for (int index = 0; index < dimensionCount; index++) {
            dimensionIds.add(buffer.readResourceLocation());
        }
        int waypointCount = buffer.readVarInt();
        List<SpaceRiftWaypoint> waypoints = new ArrayList<>(waypointCount);
        for (int index = 0; index < waypointCount; index++) {
            SpaceRiftWaypoint waypoint = SpaceRiftWaypoint.read(buffer);
            if (waypoint != null) {
                waypoints.add(waypoint);
            }
        }
        return new OpenSpaceRiftGuiPacket(new SpaceRiftSnapshot(
                currentDimensionId,
                currentX,
                currentY,
                currentZ,
                dimensionIds,
                waypoints
        ));
    }

    public static void handle(OpenSpaceRiftGuiPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        DistExecutor.unsafeRunWhenOn(
                Dist.CLIENT,
                () -> () -> ClientSpaceRiftManager.open(packet.snapshot)
        );
    }
}
