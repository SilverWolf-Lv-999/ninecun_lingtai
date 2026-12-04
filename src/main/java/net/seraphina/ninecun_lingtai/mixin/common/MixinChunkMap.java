package net.seraphina.ninecun_lingtai.mixin.common;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.seraphina.ninecun_lingtai.utility.CultivationDefenseUtility;
import net.seraphina.ninecun_lingtai.utility.EntityUtility;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkMap.class)
public final class MixinChunkMap {
    @Shadow
    @Final
    public Int2ObjectMap<ChunkMap.TrackedEntity> entityMap;

    @Inject(
            method = "removeEntity",
            at = @At("HEAD"),
            cancellable = true
    )
    private void removeEntity(Entity pEntity, CallbackInfo ci) {
        if (pEntity instanceof LivingEntity living && CultivationDefenseUtility.hasActiveDefense(living)
                && pEntity.getRemovalReason() != Entity.RemovalReason.CHANGED_DIMENSION) {
            EntityUtility.protectEntity(living);
            ci.cancel();
        }
    }

    @Inject(method = "tick()V", at = @At("RETURN"))
    private void tick(CallbackInfo ci) {
        this.entityMap.values().forEach(trackedEntity -> {
            Entity entity = trackedEntity.entity;
            if (entity instanceof LivingEntity lv  && CultivationDefenseUtility.hasActiveDefense(lv)) {
                EntityUtility.protectEntity(lv);
            }
        });
    }
}
