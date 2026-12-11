package net.seraphina.ninecun_lingtai.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.seraphina.ninecun_lingtai.client.model.QiMeditationModel;
import net.seraphina.ninecun_lingtai.client.player.ClientMeditationManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerRenderer.class)
public abstract class PlayerMeditationRendererMixin {
    @Unique
    private PlayerModel<AbstractClientPlayer> ninecunLingtai$originalModel;
    @Unique
    private QiMeditationModel ninecunLingtai$meditationModel;

    @Inject(method = "render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("HEAD"))
    private void ninecunLingtai$poseMeditation(AbstractClientPlayer player, float yaw, float partialTick,
                                             PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo callback) {
        if (!ClientMeditationManager.isMeditating(player.getUUID())) {
            return;
        }
        PlayerRenderer renderer = (PlayerRenderer) (Object) this;
        this.ninecunLingtai$originalModel = renderer.getModel();
        if (this.ninecunLingtai$meditationModel == null) {
            this.ninecunLingtai$meditationModel = new QiMeditationModel("slim".equals(player.getModelName()));
        }
        renderer.model = this.ninecunLingtai$meditationModel;
    }

    @Inject(method = "render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("RETURN"))
    private void ninecunLingtai$restoreModel(AbstractClientPlayer player, float yaw, float partialTick,
                                            PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo callback) {
        if (this.ninecunLingtai$originalModel != null) {
            ((PlayerRenderer) (Object) this).model = this.ninecunLingtai$originalModel;
            this.ninecunLingtai$originalModel = null;
        }
    }
}
