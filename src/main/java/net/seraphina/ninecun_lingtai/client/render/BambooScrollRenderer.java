package net.seraphina.ninecun_lingtai.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.seraphina.ninecun_lingtai.client.BaseModel;
import net.seraphina.ninecun_lingtai.client.player.ClientBambooScrollManager;
import net.seraphina.ninecun_lingtai.client.screen.BambooScrollScreen;
import net.seraphina.ninecun_lingtai.utility.BambooScrollItemUtility;
import net.seraphina.ninecun_lingtai.utility.BambooScrollLayoutUtility;

import java.util.List;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class BambooScrollRenderer extends BaseModel {
    public static final BambooScrollRenderer INSTANCE = new BambooScrollRenderer();
    private final ModelPart slip;

    private BambooScrollRenderer() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("slip", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-8.0F, -128.0F, -2.0F, 16.0F, 256.0F, 4.0F), PartPose.ZERO);
        this.slip = LayerDefinition.create(mesh, 64, 512).bakeRoot();
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffers, int light, int overlay) {
        var entry = ClientBambooScrollManager.get(BambooScrollItemUtility.getId(stack));
        int count = entry != null ? entry.slipCount() : stack.hasTag()
                ? Math.max(1, stack.getTag().getInt("ninecun_lingtai:bamboo_scroll_slips")) : 12;
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        if (Minecraft.getInstance().screen instanceof BambooScrollScreen screen && screen.rendersContext(context)) {
            this.renderReading(screen, pose, buffers, light, overlay);
        } else {
            pose.translate(0.0F, 0.0F, -BambooScrollLayoutUtility.radius(count));
            this.renderScroll(pose, buffers, count, 0.0F, 0, 0, null, 18, light, overlay);
        }
        pose.popPose();
    }

    private void renderReading(BambooScrollScreen screen, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float progress = screen.animation.sample(Util.getMillis()).open();
        float lift = (float) Mth.smoothstep(Mth.clamp(progress / 0.32F, 0.0F, 1.0F));
        float unfold = (float) Mth.smoothstep(Mth.clamp((progress - 0.32F) / 0.68F, 0.0F, 1.0F));
        Matrix4f heldPose = pose.last().pose();
        Vector3f position = heldPose.getTranslation(new Vector3f());
        Vector3f scale = heldPose.getScale(new Vector3f());
        Quaternionf rotation = heldPose.getUnnormalizedRotation(new Quaternionf()).normalize();
        float pixelsPerUnit = screen.width * RenderSystem.getProjectionMatrix().m00() * scale.x / (-2.0F * position.z);
        float viewport = screen.width * 0.9F / pixelsPerUnit;
        float offset = screen.updateViewport(viewport, pixelsPerUnit) * unfold;
        float length = screen.scroll.entry().slipCount() * BambooScrollLayoutUtility.SLIP_PITCH;
        position.x = Mth.lerp(lift, position.x, (Math.min(length, viewport) * 0.5F * unfold + offset) * scale.x);
        position.y = Mth.lerp(lift, position.y, 0.0F);
        rotation.slerp(new Quaternionf(), lift);
        heldPose.translationRotateScale(position, rotation, scale);
        pose.last().normal().set(heldPose).invert().transpose().scale((float) Math.cbrt(scale.x * scale.y * scale.z));
        pose.translate(0.0F, 0.0F, -BambooScrollLayoutUtility.radius(screen.scroll.entry().slipCount()) * (1.0F - unfold));
        int first = Math.max(0, (int) (offset / BambooScrollLayoutUtility.SLIP_PITCH) - 2);
        int last = Math.min(screen.scroll.entry().slipCount(),
                (int) Math.ceil((offset + viewport) / BambooScrollLayoutUtility.SLIP_PITCH) + 2);
        this.renderScroll(pose, buffers, screen.scroll.entry().slipCount(), screen.scroll.entry().slipCount() * unfold,
                first, last, screen.glyphs, screen.scroll.entry().charactersPerSlip(), light, overlay);
    }

    public void renderScroll(PoseStack pose, MultiBufferSource buffers, int count, float opened,
                             int firstVisible, int lastVisible, List<String[]> text, int characters,
                             int light, int overlay) {
        RenderType type = RenderType.entityCutoutNoCull(
                ResourceLocation.fromNamespaceAndPath("ninecun_lingtai", "textures/item/bamboo_slip.png"));
        int flatEnd = Math.min(count, (int) Math.ceil(opened));
        float radius = BambooScrollLayoutUtility.radius(count - opened);
        int coilEnd = Math.min(count, flatEnd + (int) Math.ceil(4.0D * Math.PI * radius / BambooScrollLayoutUtility.SLIP_PITCH) + 2);
        Font font = Minecraft.getInstance().font;
        for (int pass = 0; pass < 2; pass++) {
            int start = pass == 0 ? Math.max(0, firstVisible) : flatEnd;
            int end = pass == 0 ? Math.min(flatEnd, lastVisible) : coilEnd;
            for (int index = start; index < end; index++) {
                var placement = BambooScrollLayoutUtility.pose(index, opened, count);
                pose.pushPose();
                pose.translate(placement.x(), 0.0F, placement.z());
                pose.mulPose(Axis.YP.rotation(placement.angle()));
                pose.pushPose();
                pose.scale(0.08F, 0.08F, 0.08F);
                float tone = 0.92F + (index * 17 % 11) * 0.008F;
                this.slip.render(pose, buffers.getBuffer(type), light, overlay, tone, tone, tone, 1.0F);
                pose.popPose();
                if (text != null && index < flatEnd && placement.angle() == 0.0F) {
                    String[] glyphs = text.get(index);
                    float step = 1.02F / Math.max(18, characters);
                    float scale = Math.min(0.0066F, step / (font.lineHeight + 1.0F));
                    pose.translate(0.0F, 0.51F, 0.0105F);
                    pose.scale(scale, -scale, scale);
                    for (int glyph = 0; glyph < glyphs.length; glyph++) {
                        font.drawInBatch(glyphs[glyph], -font.width(glyphs[glyph]) * 0.5F,
                                glyph * step / scale, 0xFF342619, false, pose.last().pose(), buffers,
                                Font.DisplayMode.NORMAL, 0, light);
                    }
                }
                pose.popPose();
            }
        }
        if (coilEnd < count) {
            this.renderCore(pose, buffers, -opened * BambooScrollLayoutUtility.SLIP_PITCH,
                    radius, Math.max(0.01F, radius - 2.0F * BambooScrollLayoutUtility.LAYER_THICKNESS), light, overlay);
        }
    }

    private void renderCore(PoseStack pose, MultiBufferSource buffers, float x, float z, float radius,
                            int light, int overlay) {
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(
                ResourceLocation.fromNamespaceAndPath("ninecun_lingtai", "textures/item/bamboo_end.png")));
        for (int segment = 0; segment < 64; segment++) {
            float angle = segment * (float) (Math.PI * 2.0D / 64.0D);
            float next = (segment + 1) * (float) (Math.PI * 2.0D / 64.0D);
            for (int side = -1; side <= 1; side += 2) {
                for (int vertex = 0; vertex < 4; vertex++) {
                    float dx = vertex < 2 ? 0.0F : (float) Math.cos(vertex == 2 ? angle : next);
                    float dz = vertex < 2 ? 0.0F : (float) Math.sin(vertex == 2 ? angle : next);
                    consumer.vertex(pose.last().pose(), x + dx * radius, side * 0.639F, z + dz * radius)
                            .color(255, 255, 255, 255).uv(0.5F + dx * 0.5F, 0.5F + dz * 0.5F)
                            .overlayCoords(overlay).uv2(light).normal(pose.last().normal(), 0.0F, side, 0.0F).endVertex();
                }
            }
        }
    }
}
