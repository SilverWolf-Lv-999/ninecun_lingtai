package net.seraphina.ninecun_lingtai.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.model.PlayerModel;
import net.seraphina.ninecun_lingtai.client.model.QiMeditationModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.Util;
import net.seraphina.ninecun_lingtai.client.player.ClientCultivationInfoManager;
import net.seraphina.ninecun_lingtai.client.utility.QiGuidingRenderUtility;
import net.seraphina.ninecun_lingtai.common.config.ClientConfig;
import net.seraphina.ninecun_lingtai.common.cultivation.QiGuidingSession;
import net.seraphina.ninecun_lingtai.common.network.ModNetwork;
import net.seraphina.ninecun_lingtai.common.network.packet.QiGuidingInputPacket;
import net.seraphina.ninecun_lingtai.common.network.packet.QiGuidingStatePacket;
import net.seraphina.ninecun_lingtai.common.network.packet.SetMeditationStatePacket;
import net.seraphina.ninecun_lingtai.utility.QiGuidingLayoutUtility.Point;
import net.seraphina.ninecun_lingtai.utility.SpiritualRootUtility;

import java.util.Optional;

public final class QiGuidingScreen extends Screen {
    private QiGuidingSession session;
    private PlayerModel<AbstractClientPlayer> model;
    private RenderType bodyRenderType;
    private float scale;
    private float centerY;
    private float cursorX;
    private float cursorY;
    private boolean holding;
    private boolean finished;
    private final long openedAt = Util.getMillis();

    public QiGuidingScreen() {
        super(Component.translatable("screen.ninecun_lingtai.qi_guiding"));
        ModNetwork.sendToServer(new SetMeditationStatePacket(true, Optional.empty(), true));
    }

    @Override
    protected void init() {
        this.scale = Math.min(this.width / 2.35F, Math.max(50, this.height - 100) / 1.7F);
        this.centerY = this.height / 2.0F - 3;
        if (this.minecraft.player != null) {
            boolean slim = "slim".equals(this.minecraft.player.getModelName());
            this.model = new QiMeditationModel(slim);
            this.bodyRenderType = QiGuidingRenderUtility.body(this.minecraft.player.getSkinTextureLocation());
        }
    }

    public static void accept(QiGuidingStatePacket packet) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft.screen instanceof QiGuidingScreen screen)) {
            return;
        }
        if (!packet.open()) {
            screen.finished = true;
            minecraft.setScreen(null);
            return;
        }
        if (screen.session == null || screen.session.seed != packet.seed()) {
            screen.session = new QiGuidingSession(packet.seed(), packet.cycles());
        }
        screen.session.collectedCount = packet.collected().length;
        System.arraycopy(packet.collected(), 0, screen.session.collected, 0, packet.collected().length);
        screen.session.nextNode = packet.nextNode();
        screen.session.holding = screen.holding;
    }

    @Override
    public void tick() {
        if (this.minecraft.player == null || !this.minecraft.player.isAlive()) {
            this.onClose();
        } else if (this.session != null && this.holding) {
            sendInput(true);
        } else if (this.session == null && Util.getMillis() - this.openedAt > 10000L) {
            this.onClose();
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.cursorX = (mouseX - this.width / 2.0F) / this.scale;
        this.cursorY = (mouseY - this.centerY) / this.scale;
        graphics.fillGradient(0, 0, this.width, this.height, 0xFF08101C, 0xFF101C27);
        int color = ClientCultivationInfoManager.getCultivationInfo().flatMap(info -> info.spiritualRoot())
                .map(root -> SpiritualRootUtility.getSpiritualRootGlowColor(root.elements())).orElse(0x9FE6DF);
        if (this.model != null && this.minecraft.player != null) {
            graphics.flush();
            graphics.pose().pushPose();
            graphics.pose().translate(this.width / 2.0F, this.centerY - this.scale * 0.72F, 100);
            graphics.pose().scale(this.scale * 0.96F, this.scale * 0.96F, -this.scale * 0.96F);
            this.model.renderToBuffer(graphics.pose(), graphics.bufferSource().getBuffer(this.bodyRenderType),
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1,
                    ClientConfig.QI_GUIDING_MODEL_OPACITY.get().floatValue());
            graphics.flush();
            graphics.pose().popPose();
        }
        QiGuidingRenderUtility.render(graphics, this.session, this.width / 2.0F, this.centerY, this.scale,
                (Util.getMillis() - this.openedAt) / 1000.0F, color, new Point(this.cursorX, this.cursorY),
                ClientConfig.QI_GUIDING_MERIDIANS.get());
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 15, 0xFFEBCB);
        int cycles = this.session == null ? 0 : this.session.completedCycles;
        graphics.drawCenteredString(this.font, Component.translatable("screen.ninecun_lingtai.qi_guiding_progress", cycles),
                this.width / 2, 30, 0xACCACB);
        int count = this.session == null ? 0 : this.session.collectedCount;
        String instruction = this.session == null ? "waiting" : count < 10 ? "collect"
                : this.session.nextNode == 0 ? "enter" : "circulate";
        graphics.drawCenteredString(this.font, Component.translatable("screen.ninecun_lingtai.qi_guiding_" + instruction, count),
                this.width / 2, this.height - 43, 0xFFEBCB);
        graphics.drawCenteredString(this.font, Component.translatable("screen.ninecun_lingtai.qi_guiding_exit"),
                this.width / 2, this.height - 19, 0x789491);
        int barWidth = Math.min(240, this.width - 40);
        int left = (this.width - barWidth) / 2;
        graphics.fill(left, this.height - 30, left + barWidth, this.height - 28, 0xFF263F46);
        graphics.fill(left, this.height - 30, left + barWidth * cycles / 36, this.height - 28, 0xFF000000 | color);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.holding = true;
            this.cursorX = (float) (mouseX - this.width / 2.0F) / this.scale;
            this.cursorY = (float) (mouseY - this.centerY) / this.scale;
            sendInput(true);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.holding = false;
            sendInput(false);
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void sendInput(boolean down) {
        if (this.session != null) {
            this.session.holding = down;
            ModNetwork.sendToServer(new QiGuidingInputPacket(this.session.seed, this.cursorX, this.cursorY, down));
        }
    }

    @Override
    public void removed() {
        if (!this.finished) {
            ModNetwork.sendToServer(new SetMeditationStatePacket(false));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
