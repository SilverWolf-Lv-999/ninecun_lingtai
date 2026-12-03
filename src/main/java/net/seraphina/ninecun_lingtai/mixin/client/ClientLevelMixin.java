package net.seraphina.ninecun_lingtai.mixin.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import net.seraphina.ninecun_lingtai.client.utility.WorldBrightnessUtility;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
    private void ninecunLingtai$darkenTribulationSky(
            Vec3 position,
            float partialTick,
            CallbackInfoReturnable<Vec3> callbackInfo
    ) {
        callbackInfo.setReturnValue(
                WorldBrightnessUtility.applySkyColor(callbackInfo.getReturnValue(), partialTick)
        );
    }

    @Inject(method = "getCloudColor", at = @At("RETURN"), cancellable = true)
    private void ninecunLingtai$darkenTribulationClouds(
            float partialTick,
            CallbackInfoReturnable<Vec3> callbackInfo
    ) {
        callbackInfo.setReturnValue(
                WorldBrightnessUtility.applyCloudColor(callbackInfo.getReturnValue(), partialTick)
        );
    }

    @Inject(method = "getStarBrightness", at = @At("RETURN"), cancellable = true)
    private void ninecunLingtai$darkenTribulationStars(
            float partialTick,
            CallbackInfoReturnable<Float> callbackInfo
    ) {
        callbackInfo.setReturnValue(
                WorldBrightnessUtility.applyStarBrightness(callbackInfo.getReturnValue(), partialTick)
        );
    }
}
