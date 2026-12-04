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
    private void onDestroyed(Entity p_143359_, CallbackInfo ci) {
        if (p_143359_ instanceof LivingEntity livingEntity && CultivationDefenseUtility.hasActiveDefense(livingEntity)) {
            EntityUtility.protectEntity(livingEntity);
            ci.cancel();
        }
    }

//    @Inject(
//            method = "onDestroyed(Ljava/lang/Object;)V",
//            at = @At("HEAD"),
//            cancellable = true)
//    private void onDestroyed(Object par1, CallbackInfo ci) {
//        if (par1 instanceof LivingEntity livingEntity && CultivationDefenseUtility.hasActiveDefense(livingEntity)) {
//            EntityUtility.protectEntity(livingEntity);
//            ci.cancel();
//        }
//    }

    @Inject(
            method = "onTrackingEnd(Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void onTE(Entity p_143375_, CallbackInfo ci) {
        if (p_143375_ instanceof LivingEntity livingEntity && CultivationDefenseUtility.hasActiveDefense(livingEntity)) {
            EntityUtility.protectEntity(livingEntity);
            ci.cancel();
        }
    }
}
