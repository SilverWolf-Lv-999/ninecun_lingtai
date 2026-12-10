package net.seraphina.ninecun_lingtai.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.seraphina.ninecun_lingtai.api.scroll.BambooScrollDefinition;
import net.seraphina.ninecun_lingtai.api.scroll.BambooScrollEntry;
import net.seraphina.ninecun_lingtai.client.render.BambooScrollRenderer;
import net.seraphina.ninecun_lingtai.common.data.BambooScrollManager;
import net.seraphina.ninecun_lingtai.common.network.ModNetwork;
import net.seraphina.ninecun_lingtai.common.network.packet.OpenBambooScrollPacket;
import net.seraphina.ninecun_lingtai.utility.BambooScrollItemUtility;
import net.seraphina.ninecun_lingtai.utility.BambooScrollLayoutUtility;

import java.util.List;
import java.util.function.Consumer;

public final class BambooScrollItem extends Item {
    public BambooScrollItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        if (stack.hasTag()) {
            String title = stack.getTag().getString("ninecun_lingtai:bamboo_scroll_title");
            if (!title.isBlank()) {
                return Component.literal(BambooScrollLayoutUtility.displayName(title,
                        stack.getTag().getString("ninecun_lingtai:bamboo_scroll_author"),
                        stack.getTag().getInt("ninecun_lingtai:bamboo_scroll_volume"),
                        stack.getTag().getInt("ninecun_lingtai:bamboo_scroll_volume_count")));
            }
        }
        return super.getName(stack);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.consume(stack);
        }
        var id = BambooScrollItemUtility.getId(stack);
        BambooScrollDefinition scroll = id == null ? null : BambooScrollManager.INSTANCE.get(id);
        if (scroll == null && id == null) {
            ResourceLocation blankId = ResourceLocation.fromNamespaceAndPath("ninecun_lingtai", "blank");
            scroll = new BambooScrollDefinition(new BambooScrollEntry(
                    blankId, blankId, Component.translatable("item.ninecun_lingtai.bamboo_scroll").getString(),
                    "", 12, 18, 1, 1), java.util.Collections.nCopies(12, ""));
        }
        if (scroll == null) {
            player.displayClientMessage(Component.translatable("message.ninecun_lingtai.missing_bamboo_scroll"), true);
            return InteractionResultHolder.fail(stack);
        }
        if (id != null) {
            stack.getOrCreateTag().merge(BambooScrollItemUtility.createStack(scroll.entry()).getTag());
            player.inventoryMenu.broadcastChanges();
        }
        for (int offset = 0; offset < scroll.slips().size(); offset += 128) {
            ModNetwork.sendToPlayer((ServerPlayer) player, new OpenBambooScrollPacket(scroll.entry(), hand, offset,
                    scroll.slips().subList(offset, Math.min(scroll.slips().size(), offset + 128))));
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.ninecun_lingtai.bamboo_scroll.closed").withStyle(ChatFormatting.GOLD));
        if (stack.hasTag()) {
            tooltip.add(Component.translatable("tooltip.ninecun_lingtai.bamboo_scroll.slips",
                    stack.getTag().getInt("ninecun_lingtai:bamboo_scroll_slips")).withStyle(ChatFormatting.DARK_GRAY));
        }
        if (flag.isAdvanced() && BambooScrollItemUtility.getId(stack) != null) {
            tooltip.add(Component.literal(BambooScrollItemUtility.getId(stack).toString()).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return BambooScrollRenderer.INSTANCE;
            }
        });
    }
}
