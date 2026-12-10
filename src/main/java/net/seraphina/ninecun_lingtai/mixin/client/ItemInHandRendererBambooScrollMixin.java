package net.seraphina.ninecun_lingtai.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.Util;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.seraphina.ninecun_lingtai.client.screen.BambooScrollScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererBambooScrollMixin {
    @Inject(method = "renderHandsWithItems", at = @At("HEAD"), cancellable = true)
    private void ninecunLingtai$readBambooScroll(CallbackInfo callback) {
        if (Minecraft.getInstance().screen instanceof BambooScrollScreen screen
                && screen.animation.sample(Util.getMillis()).camera() < 1.0F) {
            callback.cancel();
        }
    }

    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void ninecunLingtai$hideOtherHand(AbstractClientPlayer player, float partialTick, float pitch,
                                             InteractionHand hand, float swing, ItemStack stack, float equipped,
                                             PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo callback) {
        if (Minecraft.getInstance().screen instanceof BambooScrollScreen screen && screen.hand != hand) {
            callback.cancel();
        }
    }
}
