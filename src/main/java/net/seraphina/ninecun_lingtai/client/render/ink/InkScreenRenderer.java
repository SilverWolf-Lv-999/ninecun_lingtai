package net.seraphina.ninecun_lingtai.client.render.ink;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RegisterShadersEvent;
import org.joml.Matrix4f;

import java.io.IOException;

public final class InkScreenRenderer implements AutoCloseable {
    private static ShaderInstance shader;
    private RenderTarget target;

    public static void registerShader(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
                ResourceLocation.fromNamespaceAndPath("ninecun_lingtai", "lingtai_ink"),
                DefaultVertexFormat.POSITION_COLOR_TEX), instance -> shader = instance);
    }

    public void begin(GuiGraphics graphics) {
        graphics.flush();
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        if (this.target == null) {
            this.target = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
            this.target.setClearColor(0, 0, 0, 0);
        } else if (this.target.width != main.width || this.target.height != main.height) {
            this.target.resize(main.width, main.height, Minecraft.ON_OSX);
        }
        this.target.clear(Minecraft.ON_OSX);
        this.target.bindWrite(false);
    }

    public void drawInk(GuiGraphics graphics, int width, int height, long now,
                        float inkX, float inkY, float inkWidth, float inkHeight) {
        shader.safeGetUniform("InkBounds").set(inkX, inkY, inkWidth, inkHeight);
        shader.safeGetUniform("Mode").set(0);
        shader.safeGetUniform("Time").set((now % 1000000L) / 1000.0F);
        shader.safeGetUniform("ScreenSize").set((float) width, (float) height);
        RenderSystem.setShaderTexture(0, 0);
        this.draw(graphics, width, height);
    }

    public void end(GuiGraphics graphics, int width, int height, int phase, float progress,
                    float pageX, float pageY, float pageWidth, float pageHeight) {
        graphics.flush();
        Minecraft.getInstance().getMainRenderTarget().bindWrite(false);
        shader.safeGetUniform("Mode").set(1);
        shader.safeGetUniform("Phase").set(phase);
        shader.safeGetUniform("Progress").set(progress);
        shader.safeGetUniform("PageBounds").set(pageX, pageY, pageWidth, pageHeight);
        RenderSystem.setShaderTexture(0, this.target.getColorTextureId());
        this.draw(graphics, width, height);
        RenderSystem.setShaderTexture(0, 0);
    }

    private void draw(GuiGraphics graphics, int width, int height) {
        graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(() -> shader);
        Matrix4f matrix = graphics.pose().last().pose();
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
        buffer.vertex(matrix, 0, 0, 0).color(255, 255, 255, 255).uv(0, 0).endVertex();
        buffer.vertex(matrix, 0, height, 0).color(255, 255, 255, 255).uv(0, 1).endVertex();
        buffer.vertex(matrix, width, height, 0).color(255, 255, 255, 255).uv(1, 1).endVertex();
        buffer.vertex(matrix, width, 0, 0).color(255, 255, 255, 255).uv(1, 0).endVertex();
        BufferUploader.drawWithShader(buffer.end());
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    @Override
    public void close() {
        if (this.target != null) {
            this.target.destroyBuffers();
            this.target = null;
        }
    }
}
