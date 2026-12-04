package net.seraphina.ninecun_lingtai.mixin.common;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.entity.EntityTickList;
import net.seraphina.ninecun_lingtai.utility.CultivationDefenseUtility;
import net.seraphina.ninecun_lingtai.utility.EntityUtility;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityTickList.class)
public abstract class MixinEntityTickList {
    @Inject(method = "remove", at = @At("HEAD"), cancellable = true)
    private void remove(Entity pEntity, CallbackInfo ci) {
        if (pEntity instanceof LivingEntity livingEntity
                && CultivationDefenseUtility.hasActiveDefense(livingEntity)
                && pEntity.getRemovalReason() != Entity.RemovalReason.CHANGED_DIMENSION) {
            EntityUtility.protectEntity(livingEntity);
            ci.cancel();
        }
    }
}
