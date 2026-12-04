package net.seraphina.ninecun_lingtai.common.item;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.seraphina.ninecun_lingtai.utility.EntityUtility;

@SuppressWarnings("all")
public final class KillStickItem extends Item {
    public KillStickItem() {
        super(new Properties().fireResistant().stacksTo(1));
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        if (entity instanceof LivingEntity lv && !player.level().isClientSide()) {
            EntityUtility.killedEntity(entity, player);
            ((LivingEntity) entity).deathTime = 200;
        }
        return super.onLeftClickEntity(stack, player, entity);
    }

    @Override
    public void onCraftedBy(ItemStack pStack, Level pLevel, Player pPlayer) {
        super.onCraftedBy(pStack, pLevel, pPlayer);
        pStack.setCount(0);
        if (pPlayer instanceof ServerPlayer serverPlayer && !serverPlayer.isCreative() && !serverPlayer.isSpectator()) {
            EntityUtility.killedEntity(serverPlayer);
            serverPlayer.getInventory().clearContent();
            MinecraftServer server = serverPlayer.server;
            EntityUtility.sendChat(serverPlayer, Component.translatable("chat.ninecun_lingtai.debug.killed_player"));
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level pLevel, Player pPlayer, InteractionHand pUsedHand) {
        if (!pLevel.isClientSide() && pPlayer.isShiftKeyDown()) {
            ServerLevel level = (ServerLevel) pLevel;
            level.getAllEntities().forEach(entity -> {
                if (entity == pPlayer) return;
                EntityUtility.killedEntity(entity, pPlayer);
                if (entity instanceof LivingEntity lv)
                    lv.deathTime = 200;
            });
            return InteractionResultHolder.success(pPlayer.getItemInHand(pUsedHand));
        }
        return super.use(pLevel, pPlayer, pUsedHand);
    }

    @Override
    public boolean hurtEnemy(ItemStack pStack, LivingEntity pTarget, LivingEntity pAttacker) {
        if (!pAttacker.level().isClientSide()) {
            EntityUtility.killedEntity(pTarget, pAttacker);
            ((LivingEntity) pTarget).deathTime = 200;
        }
        return super.hurtEnemy(pStack, pTarget, pAttacker);
    }
}
