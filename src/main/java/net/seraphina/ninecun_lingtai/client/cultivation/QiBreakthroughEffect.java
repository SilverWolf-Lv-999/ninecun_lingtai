package net.seraphina.ninecun_lingtai.client.cultivation;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.seraphina.ninecun_lingtai.ModMain;
import net.seraphina.ninecun_lingtai.api.aptitude.SpiritualRoot;
import net.seraphina.ninecun_lingtai.client.render.shader.screen.ScreenShaderEffects;
import net.seraphina.ninecun_lingtai.utility.SpiritualRootUtility;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Mod.EventBusSubscriber(modid = ModMain.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class QiBreakthroughEffect {
    private record Burst(Entity entity, Vec3 origin, long startTime, int color) {
    }

    private static final List<Burst> BURSTS = new ArrayList<>();
    public static final float[][] ORIGINS = new float[4][4];
    public static final float[][] COLORS = new float[4][3];
    public static final float[] INVERSE_VIEW_PROJECTION = new float[16];
    public static final float[] VIEW_ROTATION = new float[16];

    public static void start(int entityId, int elementMask) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        Entity entity = minecraft.level.getEntity(entityId);
        if (entity == null) {
            return;
        }
        int color = SpiritualRoot.fromElementMask(elementMask, 1.0F)
                .map(root -> SpiritualRootUtility.getSpiritualRootGlowColor(root.elements())).orElse(0xB1E7ED);
        BURSTS.removeIf(burst -> burst.entity == entity);
        BURSTS.add(new Burst(entity, entity.position(), Util.getMillis(), color));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            Minecraft minecraft = Minecraft.getInstance();
            BURSTS.removeIf(burst -> Util.getMillis() - burst.startTime >= 3000L
                    || burst.entity.isRemoved() || burst.entity.level() != minecraft.level);
        }
    }

    public static boolean isActive(Entity entity) {
        return BURSTS.stream().anyMatch(burst -> burst.entity == entity
                && Util.getMillis() - burst.startTime < 3000L);
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        BURSTS.clear();
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (BURSTS.isEmpty()) {
            return;
        }
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            new Matrix4f(event.getProjectionMatrix()).mul(event.getPoseStack().last().pose())
                    .invert().get(INVERSE_VIEW_PROJECTION);
            event.getPoseStack().last().pose().get(VIEW_ROTATION);
            return;
        }
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            return;
        }
        var effect = ScreenShaderEffects.QI_BREAKTHROUGH;
        var chain = effect.current();
        if (chain == null) {
            return;
        }
        for (float[] origin : ORIGINS) {
            Arrays.fill(origin, 0);
            origin[3] = -1;
        }
        Vec3 camera = event.getCamera().getPosition();
        for (int i = 0; i < Math.min(ORIGINS.length, BURSTS.size()); i++) {
            Burst burst = BURSTS.get(i);
            Vec3 relative = burst.origin.subtract(camera);
            ORIGINS[i][0] = (float) relative.x;
            ORIGINS[i][1] = (float) relative.y;
            ORIGINS[i][2] = (float) relative.z;
            ORIGINS[i][3] = (Util.getMillis() - burst.startTime) / 1000.0F;
            COLORS[i][0] = (burst.color >> 16 & 255) / 255.0F;
            COLORS[i][1] = (burst.color >> 8 & 255) / 255.0F;
            COLORS[i][2] = (burst.color & 255) / 255.0F;
        }
        Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        var sorting = RenderSystem.getVertexSorting();
        effect.onRenderTick(event.getPartialTick());
        chain.process(event.getPartialTick());
        Minecraft.getInstance().getMainRenderTarget().bindWrite(false);
        RenderSystem.setProjectionMatrix(projection, sorting);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(515);
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }
}
