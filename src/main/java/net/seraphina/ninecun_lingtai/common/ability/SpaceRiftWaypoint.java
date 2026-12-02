package net.seraphina.ninecun_lingtai.common.ability;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record SpaceRiftWaypoint(ResourceLocation dimensionId, double x, double y, double z) {
    public void write(FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(this.dimensionId);
        buffer.writeDouble(this.x);
        buffer.writeDouble(this.y);
        buffer.writeDouble(this.z);
    }

    public static SpaceRiftWaypoint read(FriendlyByteBuf buffer) {
        return new SpaceRiftWaypoint(
                buffer.readResourceLocation(),
                buffer.readDouble(),
                buffer.readDouble(),
                buffer.readDouble()
        );
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Dimension", this.dimensionId.toString());
        tag.putDouble("X", this.x);
        tag.putDouble("Y", this.y);
        tag.putDouble("Z", this.z);
        return tag;
    }

    public static SpaceRiftWaypoint load(CompoundTag tag) {
        ResourceLocation dimensionId = ResourceLocation.tryParse(tag.getString("Dimension"));
        if (dimensionId == null) {
            return null;
        }
        return new SpaceRiftWaypoint(
                dimensionId,
                tag.getDouble("X"),
                tag.getDouble("Y"),
                tag.getDouble("Z")
        );
    }
}
