package net.seraphina.ninecun_lingtai.client.utility;

import net.seraphina.ninecun_lingtai.client.player.ClientCultivationInfoManager;
import net.seraphina.ninecun_lingtai.client.tribulation.ClientTribulationManager;
import net.seraphina.ninecun_lingtai.utility.CultivationVisionUtility;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class WorldBrightnessUtility {
    private static final float FULL_WORLD_BRIGHTNESS = 1.0F;

    public static boolean shouldRenderWorldAtFullBrightness() {
        return CultivationVisionUtility.seesNightAsDay(ClientCultivationInfoManager.getCultivationStage());
    }

    public static float applySkyDarken(float skyDarken) {
        float tribulationDarkness = ClientTribulationManager.getLocalDarkness(0.0F);
        float baseSkyDarken = shouldRenderWorldAtFullBrightness()
                ? FULL_WORLD_BRIGHTNESS
                : skyDarken;
        return baseSkyDarken * (1.0F - tribulationDarkness * 0.85F);
    }

    public static float applyLightTextureBrightness(float brightness) {
        if (!shouldRenderWorldAtFullBrightness()) return brightness;
        return FULL_WORLD_BRIGHTNESS * (1.0F - ClientTribulationManager.getLocalDarkness(0.0F) * 0.36F);
    }

    public static Vec3 applySkyColor(Vec3 skyColor, float partialTick) {
        float darkness = ClientTribulationManager.getLocalDarkness(partialTick);
        float flash = ClientTribulationManager.getLocalLightningFlash(partialTick);
        float factor = Mth.clamp(
                1.0F - darkness * 0.96F + darkness * flash * 0.55F,
                0.0F,
                1.0F
        );
        return new Vec3(skyColor.x * factor, skyColor.y * factor, skyColor.z * factor);
    }

    public static Vec3 applyCloudColor(Vec3 cloudColor, float partialTick) {
        float darkness = ClientTribulationManager.getLocalDarkness(partialTick);
        float flash = ClientTribulationManager.getLocalLightningFlash(partialTick);
        float factor = Mth.clamp(
                1.0F - darkness * 0.92F + darkness * flash * 0.65F,
                0.0F,
                1.0F
        );
        return new Vec3(cloudColor.x * factor, cloudColor.y * factor, cloudColor.z * factor);
    }

    public static float applyStarBrightness(float starBrightness, float partialTick) {
        return starBrightness * (1.0F - ClientTribulationManager.getLocalDarkness(partialTick));
    }
}
