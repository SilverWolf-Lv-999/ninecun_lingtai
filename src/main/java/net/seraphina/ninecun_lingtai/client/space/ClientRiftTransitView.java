package net.seraphina.ninecun_lingtai.client.space;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.seraphina.ninecun_lingtai.ModMain;
import net.seraphina.ninecun_lingtai.client.render.SpaceRiftShader;
import net.seraphina.ninecun_lingtai.common.entity.ability.SpaceRiftEntity;
import net.seraphina.ninecun_lingtai.utility.SpaceRiftGeometryUtility;
import org.joml.Matrix4f;

import java.util.UUID;

@Mod.EventBusSubscriber(modid = ModMain.MOD_ID, value = Dist.CLIENT)
public final class ClientRiftTransitView {
    private static SpaceRiftEntity gate;
    private static Vec3 lastEye;
    private static Vec3 relativeEye;
    private static long started;
    private static long fadeStart;
    private static int fadeFrames;
    private static boolean confirmed;
    private static boolean arrived;
    private static double entrySide;
    private static final UUID SOURCE_TEXTURE = UUID.randomUUID();

    public static void observe(SpaceRiftEntity rift, Vec3 eye) {
        if (started != 0 || rift == gate || rift.terrain() == null || eye.distanceToSqr(rift.position()) > 36) return;
        if (gate != null && !gate.isRemoved() && gate.level() == rift.level()
                && eye.distanceToSqr(gate.position()) < eye.distanceToSqr(rift.position())) return;
        gate = rift;
        lastEye = eye;
        entrySide = Math.signum(eye.subtract(rift.position()).dot(rift.getRiftDirection().reverse()));
    }

    public static void crossing(UUID id) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        if (gate == null || !gate.getUUID().equals(id)) {
            clear();
            for (var nearby : mc.level.getEntitiesOfClass(SpaceRiftEntity.class,mc.player.getBoundingBox().inflate(16))) {
                if (nearby.getUUID().equals(id) && nearby.terrain() != null) {
                    gate = nearby;
                    Vec3 previous = new Vec3(mc.player.xOld,mc.player.yOld + mc.player.getEyeHeight(),mc.player.zOld);
                    entrySide = Math.signum(previous.subtract(gate.position()).dot(gate.getRiftDirection().reverse()));
                    break;
                }
            }
            if (gate == null) return;
        }
        confirmed = true;
        started = Util.getMillis();
        relativeEye = mc.gameRenderer.getMainCamera().getPosition().subtract(gate.position());
    }

    public static void arrived(UUID id) {
        if (confirmed && gate != null && gate.getUUID().equals(id)) {
            arrived = true;
            var mc = Minecraft.getInstance();
            if (mc.screen instanceof ProgressScreen || mc.screen instanceof ReceivingLevelScreen) mc.setScreen(null);
        }
    }

    public static void clear() {
        if (started != 0 && gate != null && gate.isRemoved()) SpaceRiftTerrainTexture.release(gate.getUUID());
        SpaceRiftTerrainTexture.release(SOURCE_TEXTURE);
        gate = null;
        lastEye = null;
        relativeEye = null;
        started = fadeStart = 0;
        fadeFrames = 0;
        confirmed = arrived = false;
    }

    @SubscribeEvent
    public static void opening(ScreenEvent.Opening event) {
        if (confirmed && !arrived && Util.getMillis() - started < 3000
                && (event.getNewScreen() instanceof ReceivingLevelScreen || event.getNewScreen() instanceof ProgressScreen)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void frame(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || gate == null) return;
        var mc = Minecraft.getInstance();
        Vec3 eye = event.getCamera().getPosition();
        long now = Util.getMillis();
        if (started == 0) {
            if (gate.isRemoved() || gate.level() != mc.level || eye.distanceToSqr(gate.position()) > 64) {
                clear();
                return;
            }
            Vec3 normal = gate.getRiftDirection().reverse();
            Vec3 center = gate.position().add(SpaceRiftGeometryUtility.centerOffset(normal));
            Vec3 step = eye.subtract(lastEye);
            Vec3 ahead = eye.add(step.normalize().scale(0.19));
            int age = Math.round(gate.getProgress(event.getPartialTick()) * 200);
            boolean entered = step.lengthSqr() > 1.0E-10 && SpaceRiftGeometryUtility.crosses(lastEye,ahead,center,normal,age);
            if (entered) entrySide = Math.signum(lastEye.subtract(center).dot(normal));
            lastEye = eye;
            if (!entered) return;
            relativeEye = eye.subtract(gate.position());
            started = now;
        }
        if (mc.player == null || now - started > (confirmed ? 5000 : 750)) {
            clear();
            return;
        }
        Vec3 anchor = arrived ? gate.getRiftDestination() : gate.position();
        if (eye.distanceToSqr(anchor) < 144) relativeEye = eye.subtract(anchor);
        if (arrived && eye.distanceToSqr(anchor) < 144 && fadeStart == 0) {
            Vec3 ahead = eye.add(new Vec3(event.getCamera().getLookVector()).scale(6.0));
            if (mc.levelRenderer.isChunkCompiled(BlockPos.containing(eye))
                    && mc.levelRenderer.isChunkCompiled(BlockPos.containing(eye).below(2))
                    && mc.levelRenderer.isChunkCompiled(BlockPos.containing(ahead))) fadeStart = now;
        }
        float opacity = fadeStart == 0 ? 1 : 1 - Mth.clamp(Math.min((now - fadeStart) / 260.0F,fadeFrames++ / 5.0F),0,1);
        if (opacity <= 0) clear();
        else draw(event,opacity);
    }

    private static void draw(RenderLevelStageEvent event, float opacity) {
        var shader = SpaceRiftShader.getSpaceRiftShader();
        if (shader == null) return;
        var terrain = gate.terrain();
        Vec3 origin = terrain.origin().add(relativeEye);
        Matrix4f inverse = new Matrix4f().set(RenderSystem.getInverseViewRotationMatrix())
                .mul(new Matrix4f(event.getProjectionMatrix()).invert());
        var previous = RenderSystem.getShader();
        int atlas = RenderSystem.getShaderTexture(0), data = RenderSystem.getShaderTexture(1);
        int source = RenderSystem.getShaderTexture(3), lightmap = RenderSystem.getShaderTexture(4);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        try {
            RenderSystem.setShader(() -> shader);
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS);
            RenderSystem.setShaderTexture(1, SpaceRiftTerrainTexture.get(gate.getUUID(),terrain));
            var sourceTerrain = gate.sourceTerrain();
            RenderSystem.setShaderTexture(3,SpaceRiftTerrainTexture.get(SOURCE_TEXTURE,sourceTerrain));
            SpaceRiftTerrainTexture.bindLightmap();
            var level = Minecraft.getInstance().level;
            shader.safeGetUniform("DestinationLight").set(terrain.ambient(),terrain.daylight(),
                    gate.targetDimension().equals(level.dimension().location()) ? 1F : 0F);
            shader.safeGetUniform("SourceLight").set(sourceTerrain.ambient(),sourceTerrain.daylight(),
                    gate.level().dimension().equals(level.dimension()) ? 1F : 0F);
            shader.safeGetUniform("ClientGamma").set(Minecraft.getInstance().options.gamma().get().floatValue());
            Vec3 n = gate.getRiftDirection().reverse();
            Vec3 center = terrain.origin().add(SpaceRiftGeometryUtility.centerOffset(n));
            Vec3 delta = sourceTerrain.origin().subtract(terrain.origin());
            shader.safeGetUniform("TransitPlane").set((float)n.x,(float)n.y,(float)n.z,(float)entrySide);
            shader.safeGetUniform("TransitCenter").set((float)center.x,(float)center.y,(float)center.z);
            shader.safeGetUniform("SourceDelta").set((float)delta.x,(float)delta.y,(float)delta.z);
            shader.safeGetUniform("SourceSky").set((sourceTerrain.sky()>>16&255)/255F,(sourceTerrain.sky()>>8&255)/255F,(sourceTerrain.sky()&255)/255F);
            shader.safeGetUniform("TransitOpacity").set(opacity);
            shader.safeGetUniform("RiftMat").set(inverse);
            shader.safeGetUniform("TerrainOrigin").set((float)origin.x,(float)origin.y,(float)origin.z);
            shader.safeGetUniform("TerrainSky").set((terrain.sky() >> 16 & 255)/255F,(terrain.sky() >> 8 & 255)/255F,(terrain.sky() & 255)/255F);
            var builder = Tesselator.getInstance().getBuilder();
            builder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR_TEX);
            builder.vertex(-1,-1,0).color(255,255,255,255).uv(0,0).endVertex();
            builder.vertex(3,-1,0).color(255,255,255,255).uv(0,0).endVertex();
            builder.vertex(-1,3,0).color(255,255,255,255).uv(0,0).endVertex();
            BufferUploader.drawWithShader(builder.end());
        } finally {
            shader.safeGetUniform("TransitOpacity").set(0F);
            RenderSystem.setShaderTexture(0,atlas);
            RenderSystem.setShaderTexture(1,data);
            RenderSystem.setShaderTexture(3,source);
            RenderSystem.setShaderTexture(4,lightmap);
            RenderSystem.setShader(() -> previous);
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
        }
    }
}
