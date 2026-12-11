package net.seraphina.ninecun_lingtai.client.utility;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.seraphina.ninecun_lingtai.ModMain;
import net.seraphina.ninecun_lingtai.common.cultivation.QiGuidingSession;
import net.seraphina.ninecun_lingtai.utility.QiGuidingLayoutUtility;
import net.seraphina.ninecun_lingtai.utility.QiGuidingLayoutUtility.Point;
import org.joml.Matrix4f;

import java.io.IOException;

public final class QiGuidingRenderUtility {
    private static ShaderInstance shader;
    private static ShaderInstance bodyShader;
    private static Point[][] meridians;

    public static void register(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
                ResourceLocation.fromNamespaceAndPath(ModMain.MOD_ID, "qi_guiding"), DefaultVertexFormat.POSITION_COLOR_TEX),
                instance -> shader = instance);
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
                ResourceLocation.fromNamespaceAndPath(ModMain.MOD_ID, "qi_meridian_body"), DefaultVertexFormat.NEW_ENTITY),
                instance -> bodyShader = instance);
    }

    public static RenderType body(ResourceLocation skin) {
        return RenderType.create("qi_meridian_body", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS,
                1536, false, true, RenderType.CompositeState.builder()
                        .setShaderState(new RenderStateShard.ShaderStateShard(() -> bodyShader))
                        .setTextureState(new RenderStateShard.TextureStateShard(skin, false, false))
                        .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .createCompositeState(false));
    }

    public static BufferBuilder begin(float time, int effect) {
        RenderSystem.setShader(() -> shader);
        shader.getUniform("Time").set(time);
        shader.getUniform("Effect").set(effect);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
        return buffer;
    }

    public static void render(GuiGraphics graphics, QiGuidingSession session, float centerX, float centerY,
                              float scale, float time, int color, Point cursor, int meridianCount) {
        if (shader == null) {
            return;
        }
        if (meridians == null || meridians.length != meridianCount) {
            meridians = QiGuidingLayoutUtility.meridians(meridianCount);
        }
        graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        graphics.pose().pushPose();
        graphics.pose().translate(centerX, centerY, 200);
        graphics.pose().scale(scale, scale, 1);
        Matrix4f matrix = graphics.pose().last().pose();
        BufferBuilder buffer = begin(time, 1);
        int meridianColor = (((color >> 16 & 255) * 3 + 255) / 4 << 16)
                | (((color >> 8 & 255) * 3 + 255) / 4 << 8) | ((color & 255) * 3 + 255) / 4;
        for (int pathIndex = 0; pathIndex < meridians.length; pathIndex++) {
            Point[] path = meridians[pathIndex];
            for (int i = 1; i < path.length; i++) {
                line(buffer, matrix, path[i - 1], path[i], pathIndex < 36 ? 0.009F : 0.005F,
                        meridianColor, pathIndex < 36 ? 0.6F : 0.24F);
            }
        }
        if (session != null) {
            for (int i = 1; i < session.circuit.length; i++) {
                boolean completed = i < session.nextNode;
                line(buffer, matrix, session.circuit[i - 1], session.circuit[i],
                        completed ? 0.009F : 0.006F, completed ? 0xF6F3CF : color,
                        completed ? 0.95F : session.collectedCount == 10 ? 0.65F : 0.18F);
            }
            if (session.collectedCount < 10) {
                for (int i = 1; i < session.collectedCount; i++) {
                    line(buffer, matrix, session.motes[session.collected[i - 1]],
                            session.motes[session.collected[i]], 0.008F, color, 0.85F);
                }
                if (session.collectedCount > 0 && session.holding) {
                    line(buffer, matrix, session.motes[session.collected[session.collectedCount - 1]],
                            cursor, 0.008F, color, 0.85F);
                }
            } else {
                Point tail = new Point(cursor.x() - 0.10F, cursor.y() + 0.05F);
                line(buffer, matrix, tail, cursor, 0.025F, color, 1.0F);
            }
        }
        BufferUploader.drawWithShader(buffer.end());
        buffer = begin(time, 0);
        if (session != null) {
            for (int i = 0; i < session.motes.length; i++) {
                boolean collected = false;
                for (int j = 0; j < session.collectedCount; j++) {
                    collected |= session.collected[j] == i;
                }
                if (!collected) {
                    Point point = session.motes[i];
                    float pulse = 0.8F + 0.2F * (float) Math.sin(time * 2.0F + i * 2.4F);
                    star(buffer, matrix, point, 0.055F * pulse, color, pulse);
                }
            }
            if (session.collectedCount == 10) {
                star(buffer, matrix, cursor, 0.06F, color, 1.0F);
                int index = Math.min(session.nextNode, session.circuit.length - 1);
                star(buffer, matrix, session.circuit[index], 0.048F, 0xFFF5BC, 1.0F);
                for (int i = 0; i < 8 && index > 0; i++) {
                    float t = (time * 0.7F + i / 8.0F) % 1.0F;
                    Point a = session.circuit[index - 1];
                    Point b = session.circuit[index];
                    star(buffer, matrix, new Point(a.x() + (b.x() - a.x()) * t,
                            a.y() + (b.y() - a.y()) * t), 0.011F, 0xFFF5BC, 0.7F);
                }
            }
        }
        BufferUploader.drawWithShader(buffer.end());
        graphics.pose().popPose();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    public static void line(BufferBuilder buffer, Matrix4f matrix, Point a, Point b,
                            float width, int color, float alpha) {
        float dx = b.x() - a.x();
        float dy = b.y() - a.y();
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length < 0.00001F) {
            return;
        }
        float nx = -dy / length * width;
        float ny = dx / length * width;
        vertex(buffer, matrix, a.x() - nx, a.y() - ny, 0, 0, 0, color, alpha);
        vertex(buffer, matrix, b.x() - nx, b.y() - ny, 0, 1, 0, color, alpha);
        vertex(buffer, matrix, b.x() + nx, b.y() + ny, 0, 1, 1, color, alpha);
        vertex(buffer, matrix, a.x() + nx, a.y() + ny, 0, 0, 1, color, alpha);
    }

    public static void star(BufferBuilder buffer, Matrix4f matrix, Point point, float radius,
                            int color, float alpha) {
        vertex(buffer, matrix, point.x() - radius, point.y() - radius, 0, 0, 0, color, alpha);
        vertex(buffer, matrix, point.x() + radius, point.y() - radius, 0, 1, 0, color, alpha);
        vertex(buffer, matrix, point.x() + radius, point.y() + radius, 0, 1, 1, color, alpha);
        vertex(buffer, matrix, point.x() - radius, point.y() + radius, 0, 0, 1, color, alpha);
    }

    private static void vertex(BufferBuilder buffer, Matrix4f matrix, float x, float y, float z,
                               float u, float v, int color, float alpha) {
        buffer.vertex(matrix, x, y, z).color((color >> 16 & 255) / 255.0F,
                (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F, alpha).uv(u, v).endVertex();
    }
}
