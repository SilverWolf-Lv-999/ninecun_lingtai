package net.seraphina.ninecun_lingtai.mixin.client;

import net.seraphina.ninecun_lingtai.client.tribulation.ClientTribulationManager;
import net.seraphina.ninecun_lingtai.client.utility.WorldBrightnessUtility;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LightTexture.class)
public abstract class LightTextureMixin {
    @Redirect(
            method = "updateLightTexture",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/multiplayer/ClientLevel;getSkyDarken(F)F"
            )
    )
    private float ninecunLingtai$getFoundationSkyDarken(ClientLevel level, float partialTick) {
        return WorldBrightnessUtility.applySkyDarken(level.getSkyDarken(partialTick));
    }

    @Inject(
            method = "getBrightness(Lnet/minecraft/world/level/dimension/DimensionType;I)F",
            at = @At("RETURN"),
            cancellable = true
    )
    private static void ninecunLingtai$brightenLightTexture(
            DimensionType dimensionType,
            int lightLevel,
            CallbackInfoReturnable<Float> callbackInfo
    ) {
        callbackInfo.setReturnValue(WorldBrightnessUtility.applyLightTextureBrightness(callbackInfo.getReturnValue()));
    }

    @Inject(method = "updateLightTexture", at = @At("TAIL"))
    private void ninecunLingtai$overrideTribulationLightmap(
            float partialTick,
            CallbackInfo callbackInfo
    ) {
        float darkness = ClientTribulationManager.getLocalDarkness(partialTick);
        if (darkness <= 0.0F) {
            return;
        }
        float flash = ClientTribulationManager.getLocalLightningFlash(partialTick);
        int brightness = (int) (Mth.clamp(flash * 1.35F, 0.0F, 1.0F) * 255.0F);
        int blue = Math.min(255, brightness + (int) (flash * 24.0F));
        int color = 0xFF000000 | blue << 16 | brightness << 8 | brightness;
        LightTexture lightTexture = (LightTexture) (Object) this;
        for (int row = 0; row < 16; row++) {
            for (int column = 0; column < 16; column++) {
                lightTexture.lightPixels.setPixelRGBA(column, row, color);
            }
        }
        lightTexture.lightTexture.upload();
    }
}
