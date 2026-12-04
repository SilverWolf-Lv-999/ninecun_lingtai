package net.seraphina.ninecun_lingtai.mixin.common;

import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.seraphina.ninecun_lingtai.utility.CultivationDefenseUtility;
import net.seraphina.ninecun_lingtai.utility.EntityUtility;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerChunkCache.class)
public final class MixinServerChunkCache {
    @Inject(method = "removeEntity", at = @At("HEAD"), cancellable = true)
    private void removeEntity(Entity pEntity, CallbackInfo ci) {
        if (pEntity instanceof LivingEntity living && CultivationDefenseUtility.hasActiveDefense(living)
                && pEntity.getRemovalReason() != Entity.RemovalReason.CHANGED_DIMENSION) {
            EntityUtility.protectEntity(living);
            ci.cancel();
        }
    }
}
