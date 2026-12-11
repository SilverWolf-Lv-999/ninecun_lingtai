package net.seraphina.ninecun_lingtai.client.render.shader.screen.post.custom;

import net.minecraft.resources.ResourceLocation;
import net.seraphina.ninecun_lingtai.ModMain;
import net.seraphina.ninecun_lingtai.common.config.ClientConfig;
import net.seraphina.ninecun_lingtai.client.cultivation.QiBreakthroughEffect;
import net.seraphina.ninecun_lingtai.client.render.shader.screen.CustomScreenEffect;
import net.seraphina.ninecun_lingtai.client.render.shader.screen.post.PostEffectHandler;

public final class QiBreakthroughPostEffect implements CustomScreenEffect {
    @Override
    public String getName() {
        return "qi_breakthrough";
    }

    @Override
    public ResourceLocation getShaderLocation() {
        return ResourceLocation.fromNamespaceAndPath(ModMain.MOD_ID, "shaders/post/qi_breakthrough.json");
    }

    @Override
    public void onRenderTick(float partialTicks) {
        PostEffectHandler.updateUniform(this, "InverseViewProjection", QiBreakthroughEffect.INVERSE_VIEW_PROJECTION);
        PostEffectHandler.updateUniform(this, "ViewRotation", QiBreakthroughEffect.VIEW_ROTATION);
        PostEffectHandler.updateUniform(this, "Distortion", ClientConfig.QI_BREAKTHROUGH_DISTORTION.get().floatValue());
        for (int i = 0; i < QiBreakthroughEffect.ORIGINS.length; i++) {
            PostEffectHandler.updateUniform(this, "Origin" + i, QiBreakthroughEffect.ORIGINS[i]);
            PostEffectHandler.updateUniform(this, "RootColor" + i, QiBreakthroughEffect.COLORS[i]);
        }
    }
}
