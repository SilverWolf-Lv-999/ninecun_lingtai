package net.seraphina.ninecun_lingtai.client.render;

import com.google.gson.Gson;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.seraphina.ninecun_lingtai.ModMain;
import net.seraphina.ninecun_lingtai.client.space.SpaceRiftTerrainTexture;
import net.seraphina.ninecun_lingtai.client.space.ClientRiftTransitView;
import net.seraphina.ninecun_lingtai.common.entity.ability.SpaceRiftEntity;
import net.seraphina.ninecun_lingtai.utility.SpaceRiftGeometryUtility;
import org.joml.Matrix4f;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;

public final class SpaceRiftEntityRenderer extends EntityRenderer<SpaceRiftEntity> {
    private static final ResourceLocation EMISSION = ResourceLocation.fromNamespaceAndPath(ModMain.MOD_ID, "textures/effect/space_rift/emission.png");
    private static final float RADIUS = SpaceRiftGeometryUtility.RADIUS;
    private final float[][] faces;

    public SpaceRiftEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        ResourceLocation mesh = ResourceLocation.fromNamespaceAndPath(ModMain.MOD_ID, "meshes/space_rift.json");
        try (Reader reader = context.getResourceManager().getResourceOrThrow(mesh).openAsReader()) {
            this.faces = new Gson().fromJson(reader, float[][].class);
        } catch (IOException exception) {
            throw new UncheckedIOException("Loading " + mesh, exception);
        }
        this.shadowRadius = 0.0F;
    }

    @Override
    public boolean shouldRender(SpaceRiftEntity entity, Frustum frustum, double x, double y, double z) {
        Vec3 center = entity.position().add(SpaceRiftGeometryUtility.centerOffset(entity.getRiftDirection()));
        return entity.shouldRender(x, y, z) && frustum.isVisible(new AABB(center, center).inflate(RADIUS * 1.4));
    }

    @Override
    public void render(SpaceRiftEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        ShaderInstance shader = SpaceRiftShader.getSpaceRiftShader();
        if (shader == null) return;
        shader.safeGetUniform("TransitOpacity").set(0.0F);
        ClientRiftTransitView.observe(entity, this.entityRenderDispatcher.camera.getPosition());
        Vec3 normal = entity.getRiftDirection().reverse();
        Vec3 right = SpaceRiftGeometryUtility.right(normal);
        Vec3 up = normal.cross(right);
        Vec3 offset = SpaceRiftGeometryUtility.centerOffset(normal);
        Vec3 eye = this.entityRenderDispatcher.camera.getPosition().subtract(entity.getPosition(partialTick).add(offset)).scale(1.0 / RADIUS);
        Matrix4f basis = new Matrix4f(
                (float) right.x, (float) right.y, (float) right.z, 0,
                (float) up.x, (float) up.y, (float) up.z, 0,
                (float) normal.x, (float) normal.y, (float) normal.z, 0,
                0, 0, 0, 1);
        shader.safeGetUniform("RiftMat").set(new Matrix4f(poseStack.last().pose())
                .translate((float) offset.x, (float) offset.y, (float) offset.z).mul(basis).scale(RADIUS));
        shader.safeGetUniform("RiftEye").set((float) eye.dot(right), (float) eye.dot(up), (float) eye.dot(normal));
        shader.safeGetUniform("RiftUp").set((float) right.y, (float) up.y, (float) normal.y);
        shader.safeGetUniform("RiftAge").set(entity.getProgress(partialTick) * 10.0F);
        shader.safeGetUniform("FacetLight").set((float)(light >> 4 & 15),(float)(light >> 20 & 15));
        ClientLevel level = (ClientLevel) entity.level();
        Vec3 sky = level.dimensionType().hasSkyLight() ? level.getSkyColor(entity.position(), partialTick)
                : Vec3.fromRGB24(level.getBiome(entity.blockPosition()).value().getFogColor());
        shader.safeGetUniform("LocalSky").set((float)sky.x, (float)sky.y, (float)sky.z);
        float sunAngle = level.getSunAngle(partialTick);
        Vec3 sun = new Vec3(-Mth.sin(sunAngle), Mth.cos(sunAngle), 0);
        shader.safeGetUniform("RiftSun").set((float)sun.dot(right), (float)sun.dot(up), (float)sun.dot(normal));
        var terrain = entity.terrain();
        shader.safeGetUniform("HasDestination").set(terrain == null ? 0.0F : 1.0F);
        if (terrain != null) {
            shader.safeGetUniform("DestinationLight").set(terrain.ambient(),terrain.daylight(),
                    entity.targetDimension().equals(level.dimension().location()) ? 1F : 0F);
            shader.safeGetUniform("ClientGamma").set(net.minecraft.client.Minecraft.getInstance().options.gamma().get().floatValue());
            Vec3 origin = terrain.origin().add(offset);
            shader.safeGetUniform("TerrainBasis").set(new Matrix4f(basis).scale(RADIUS));
            shader.safeGetUniform("TerrainOrigin").set((float) origin.x, (float) origin.y, (float) origin.z);
            shader.safeGetUniform("TerrainSky").set((terrain.sky() >> 16 & 255) / 255.0F,
                    (terrain.sky() >> 8 & 255) / 255.0F, (terrain.sky() & 255) / 255.0F);
        }
        int previousTexture = RenderSystem.getShaderTexture(0);
        int previousTerrain = RenderSystem.getShaderTexture(1);
        int previousEmission = RenderSystem.getShaderTexture(2);
        int previousLight = RenderSystem.getShaderTexture(4);
        ShaderInstance previousShader = RenderSystem.getShader();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        try {
            RenderSystem.setShader(() -> shader);
            SpaceRiftTerrainTexture.bindLightmap();
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS);
            if (terrain != null) RenderSystem.setShaderTexture(1, SpaceRiftTerrainTexture.get(entity));
            RenderSystem.setShaderTexture(2, EMISSION);
            BufferBuilder builder = Tesselator.getInstance().getBuilder();
            builder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR_TEX);
            appendMesh(builder, this.faces);
            BufferUploader.drawWithShader(builder.end());
        } finally {
            RenderSystem.setShaderTexture(0, previousTexture);
            RenderSystem.setShaderTexture(1, previousTerrain);
            RenderSystem.setShaderTexture(2, previousEmission);
            RenderSystem.setShaderTexture(4, previousLight);
            RenderSystem.setShader(() -> previousShader);
            RenderSystem.enableCull();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
        }
    }

    private static void appendMesh(BufferBuilder builder, float[][] faces) {
        for (int corner : new int[]{0, 1, 2, 0, 2, 3}) {
            builder.vertex(corner == 0 || corner == 3 ? -1.0F : 1.0F, corner < 2 ? -1.0F : 1.0F, 1)
                    .color(255, 255, 255, 255).uv(0, 0).endVertex();
        }
        for (int index = 0; index < faces.length; index++) {
            float[] xy = faces[index];
            float x = 0, y = 0;
            for (int i = 0; i < xy.length; i += 2) {
                x += xy[i];
                y += xy[i + 1];
            }
            x *= 2.0F / xy.length;
            y *= 2.0F / xy.length;
            int cx = Mth.clamp(Math.round((x * 0.4F + 0.5F) * 255), 0, 255);
            int cy = Mth.clamp(Math.round((y * 0.4F + 0.5F) * 255), 0, 255);
            int seed = (index * 103 + 59) & 255;
            float back = -0.013F - 0.018F * seed / 255.0F;
            for (int i = 0; i < xy.length; i += 2) {
                int next = (i + 2) % xy.length;
                builder.vertex(x, y, 0).color(cx, cy, seed, 255).uv(1, 0).endVertex();
                builder.vertex(xy[i], xy[i + 1], 0).color(cx, cy, seed, 255).uv(0, 0).endVertex();
                builder.vertex(xy[next], xy[next + 1], 0).color(cx, cy, seed, 255).uv(0, 0).endVertex();
                builder.vertex(x, y, back).color(cx, cy, seed, 255).uv(1, 0).endVertex();
                builder.vertex(xy[next], xy[next + 1], back).color(cx, cy, seed, 255).uv(0, 0).endVertex();
                builder.vertex(xy[i], xy[i + 1], back).color(cx, cy, seed, 255).uv(0, 0).endVertex();
                builder.vertex(xy[i], xy[i + 1], 0).color(cx, cy, seed, 255).uv(0, 1).endVertex();
                builder.vertex(xy[i], xy[i + 1], back).color(cx, cy, seed, 255).uv(0, 1).endVertex();
                builder.vertex(xy[next], xy[next + 1], back).color(cx, cy, seed, 255).uv(0, 1).endVertex();
                builder.vertex(xy[i], xy[i + 1], 0).color(cx, cy, seed, 255).uv(0, 1).endVertex();
                builder.vertex(xy[next], xy[next + 1], back).color(cx, cy, seed, 255).uv(0, 1).endVertex();
                builder.vertex(xy[next], xy[next + 1], 0).color(cx, cy, seed, 255).uv(0, 1).endVertex();
            }
        }
    }

    @Override
    public ResourceLocation getTextureLocation(SpaceRiftEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
