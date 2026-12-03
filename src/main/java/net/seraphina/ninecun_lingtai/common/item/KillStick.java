package net.seraphina.ninecun_lingtai.common.item;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.seraphina.ninecun_lingtai.utility.EntityUtility;

@SuppressWarnings("all")
public final class KillStick extends Item {
    public KillStick() {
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
    public boolean hurtEnemy(ItemStack pStack, LivingEntity pTarget, LivingEntity pAttacker) {
        if (!pAttacker.level().isClientSide()) {
            EntityUtility.killedEntity(pTarget, pAttacker);
            ((LivingEntity) pTarget).deathTime = 200;
        }
        return super.hurtEnemy(pStack, pTarget, pAttacker);
    }
}
