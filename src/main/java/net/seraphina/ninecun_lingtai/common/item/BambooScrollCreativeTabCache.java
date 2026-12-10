package net.seraphina.ninecun_lingtai.common.item;

import net.minecraft.world.item.ItemStack;
import net.seraphina.ninecun_lingtai.api.scroll.BambooScrollEntry;
import net.seraphina.ninecun_lingtai.common.registry.ModItems;
import net.seraphina.ninecun_lingtai.utility.BambooScrollItemUtility;

import java.util.ArrayList;
import java.util.List;

public final class BambooScrollCreativeTabCache {
    private static List<ItemStack> itemStacks = List.of();

    public static void setScrolls(List<BambooScrollEntry> entries) {
        itemStacks = entries.stream().map(BambooScrollItemUtility::createStack).toList();
    }

    public static List<ItemStack> getItemStacks() {
        List<ItemStack> result = new ArrayList<>(itemStacks.size() + 1);
        result.add(new ItemStack(ModItems.BAMBOO_SCROLL.get()));
        itemStacks.stream().map(ItemStack::copy).forEach(result::add);
        return result;
    }
}
