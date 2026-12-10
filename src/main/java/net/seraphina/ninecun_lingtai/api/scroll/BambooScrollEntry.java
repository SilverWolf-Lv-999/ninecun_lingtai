package net.seraphina.ninecun_lingtai.api.scroll;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.seraphina.ninecun_lingtai.utility.BambooScrollLayoutUtility;

public record BambooScrollEntry(ResourceLocation id, ResourceLocation sourceId, String title, String author,
                               int slipCount, int charactersPerSlip, int volume, int volumeCount) {
    public String displayName() {
        return BambooScrollLayoutUtility.displayName(this.title, this.author, this.volume, this.volumeCount);
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(this.id);
        buffer.writeResourceLocation(this.sourceId);
        buffer.writeUtf(this.title);
        buffer.writeUtf(this.author);
        buffer.writeVarInt(this.slipCount);
        buffer.writeVarInt(this.charactersPerSlip);
        buffer.writeVarInt(this.volume);
        buffer.writeVarInt(this.volumeCount);
    }

    public static BambooScrollEntry read(FriendlyByteBuf buffer) {
        return new BambooScrollEntry(buffer.readResourceLocation(), buffer.readResourceLocation(),
                buffer.readUtf(), buffer.readUtf(), buffer.readVarInt(), buffer.readVarInt(),
                buffer.readVarInt(), buffer.readVarInt());
    }
}
