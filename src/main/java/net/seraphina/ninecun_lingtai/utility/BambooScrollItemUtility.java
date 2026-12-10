package net.seraphina.ninecun_lingtai.utility;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.seraphina.ninecun_lingtai.api.scroll.BambooScrollEntry;
import net.seraphina.ninecun_lingtai.common.registry.ModItems;

public final class BambooScrollItemUtility {
    public static ItemStack createStack(BambooScrollEntry entry) {
        ItemStack stack = new ItemStack(ModItems.BAMBOO_SCROLL.get());
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString("ninecun_lingtai:bamboo_scroll_id", entry.id().toString());
        tag.putString("ninecun_lingtai:bamboo_scroll_title", entry.title());
        tag.putString("ninecun_lingtai:bamboo_scroll_author", entry.author());
        tag.putInt("ninecun_lingtai:bamboo_scroll_slips", entry.slipCount());
        tag.putInt("ninecun_lingtai:bamboo_scroll_volume", entry.volume());
        tag.putInt("ninecun_lingtai:bamboo_scroll_volume_count", entry.volumeCount());
        return stack;
    }

    public static ResourceLocation getId(ItemStack stack) {
        return stack.is(ModItems.BAMBOO_SCROLL.get()) && stack.hasTag()
                ? ResourceLocation.tryParse(stack.getTag().getString("ninecun_lingtai:bamboo_scroll_id")) : null;
    }
}
