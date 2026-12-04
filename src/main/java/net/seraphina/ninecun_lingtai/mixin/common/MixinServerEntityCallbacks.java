package net.seraphina.ninecun_lingtai.mixin.common;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.seraphina.ninecun_lingtai.utility.CultivationDefenseUtility;
import net.seraphina.ninecun_lingtai.utility.EntityUtility;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.server.level.ServerLevel.EntityCallbacks")
public final class MixinServerEntityCallbacks {
    @Inject(
            method = "onDestroyed(Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void onDestroyed(Entity pEntity, CallbackInfo ci) {
        if (pEntity instanceof LivingEntity livingEntity
                && CultivationDefenseUtility.hasActiveDefense(livingEntity)
                && pEntity.getRemovalReason() != Entity.RemovalReason.CHANGED_DIMENSION) {
            EntityUtility.protectEntity(livingEntity);
            ci.cancel();
        }
    }

    @Inject(
            method = "onTrackingEnd(Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void onTrackingEnd(Entity pEntity, CallbackInfo ci) {
        if (pEntity instanceof LivingEntity livingEntity
                && CultivationDefenseUtility.hasActiveDefense(livingEntity)
                && pEntity.getRemovalReason() != Entity.RemovalReason.CHANGED_DIMENSION) {
            EntityUtility.protectEntity(livingEntity);
            ci.cancel();
        }
    }
}
