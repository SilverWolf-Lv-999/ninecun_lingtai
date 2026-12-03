package net.seraphina.ninecun_lingtai.client.utility;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.seraphina.ninecun_lingtai.ModMain;
import net.seraphina.ninecun_lingtai.client.render.TribulationBoltRenderer;
import net.seraphina.ninecun_lingtai.client.render.TribulationCloudShader;
import net.seraphina.ninecun_lingtai.client.tribulation.ClientTribulationManager;
import org.joml.Matrix4f;

public final class TribulationCloudRenderUtility {
    private static final ResourceLocation DENSITY = ResourceLocation.fromNamespaceAndPath(
            ModMain.MOD_ID, "textures/effect/tribulation/cloud_density.png");
    // Corner bits are X, Y, Z. Each opposing pair bounds a single ray interval.
    private static final int[][] FACES = {
            {0, 4, 6, 2}, {1, 3, 7, 5}, {0, 1, 5, 4},
            {2, 6, 7, 3}, {0, 2, 3, 1}, {4, 5, 7, 6}
    };

    public static void renderWorld(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER) return;
        var level = Minecraft.getInstance().level;
        ShaderInstance shader = TribulationCloudShader.getTribulationCloudShader();
        if (level == null || shader == null || ClientTribulationManager.getStates().isEmpty()) return;

        Vec3 camera = event.getCamera().getPosition();
        float partial = event.getPartialTick();
        for (var state : ClientTribulationManager.getStates().values()) {
            if (!state.dimension().equals(level.dimension().location())) continue;
            float progress = ClientTribulationManager.getCloudIntensity(state, partial);
            float radius = Mth.clamp(state.radius() * 1.45F, 44.0F, 150.0F) * 3.0F;
            float cloudHeight = level.effects().getCloudHeight();
            if (!Float.isFinite(cloudHeight)) {
                cloudHeight = (float) state.center().y + 13.0F;
            }
            Vec3 origin = new Vec3(state.center().x, cloudHeight + 0.33F, state.center().z);
            if (progress <= 0.001F || origin.distanceToSqr(camera) > Mth.square(radius + 128)) continue;
            Vec3 eye = camera.subtract(origin).multiply(1 / radius, 1.0 / 65.0, 1 / radius);
            var bolt = ClientTribulationManager.latestBolt(state);
            float flash = ClientTribulationManager.flash(bolt, partial);
            Vec3 source = bolt == null ? Vec3.ZERO : bolt.position().add(TribulationBoltRenderer.source(bolt)).subtract(origin);
            shader.safeGetUniform("CloudEye").set((float)eye.x, (float)eye.y, (float)eye.z);
            shader.safeGetUniform("CloudProgress").set(progress);
            shader.safeGetUniform("CloudTime").set((level.getGameTime() % 72000L + partial) / 20.0F);
            shader.safeGetUniform("FlashSource").set((float)source.x / radius, (float)source.z / radius, flash);
            shader.safeGetUniform("SkyLight").set(Math.max(
                    0.03F,
                    level.getSkyDarken(partial)
                            * (1.0F - ClientTribulationManager.getLocalDarkness(partial) * 0.85F)
            ));
            // AFTER_WEATHER already includes the camera rotation in ModelViewMat.
            Matrix4f matrix = new Matrix4f()
                    .translate((float)(origin.x - camera.x), (float)(origin.y - camera.y), (float)(origin.z - camera.z))
                    .scale(radius, 65.0F, radius);
            drawVolume(shader, matrix, eye);
        }
    }

    private static void drawVolume(ShaderInstance shader, Matrix4f matrix, Vec3 eye) {
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, DENSITY);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        boolean inside = Math.abs(eye.x) <= 1 && eye.y >= 0 && eye.y <= 1 && Math.abs(eye.z) <= 1;
        for (int i = 0; i < FACES.length; i++) {
            boolean visible = switch (i) {
                case 0 -> eye.x < -1;
                case 1 -> eye.x > 1;
                case 2 -> eye.y < 0;
                case 3 -> eye.y > 1;
                case 4 -> eye.z < -1;
                default -> eye.z > 1;
            };
            if (!inside && !visible) continue;
            for (int corner : FACES[i]) {
                int x = corner & 1, y = (corner >> 1) & 1, z = (corner >> 2) & 1;
                buffer.vertex(matrix, 2*x-1, y, 2*z-1).color(x*255, y*255, z*255, 255).endVertex();
            }
        }
        BufferUploader.drawWithShader(buffer.end());
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }
}
