package net.seraphina.ninecun_lingtai.client.screen;

import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.seraphina.ninecun_lingtai.api.scroll.BambooScrollDefinition;
import net.seraphina.ninecun_lingtai.client.animation.BambooScrollAnimation;
import net.seraphina.ninecun_lingtai.common.config.ClientConfig;
import net.seraphina.ninecun_lingtai.common.registry.ModItems;
import net.seraphina.ninecun_lingtai.utility.BambooScrollItemUtility;
import net.seraphina.ninecun_lingtai.utility.BambooScrollLayoutUtility;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Objects;

public final class BambooScrollScreen extends Screen {
    public final BambooScrollDefinition scroll;
    public final InteractionHand hand;
    public final List<String[]> glyphs;
    public final BambooScrollAnimation animation;
    private final ResourceLocation heldId;
    private final Level level;
    private final CameraType originalCameraType;
    private final ItemDisplayContext displayContext;
    private float offset;
    private float maximumOffset;
    private float pixelsPerUnit;
    private boolean dragging;

    public BambooScrollScreen(BambooScrollDefinition scroll, InteractionHand hand) {
        super(Component.literal(scroll.entry().displayName()));
        this.scroll = scroll;
        this.hand = hand;
        Minecraft minecraft = Minecraft.getInstance();
        this.heldId = BambooScrollItemUtility.getId(minecraft.player.getItemInHand(hand));
        this.level = minecraft.level;
        this.originalCameraType = minecraft.options.getCameraType();
        boolean rightHand = (minecraft.player.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT)
                == (hand == InteractionHand.MAIN_HAND);
        this.displayContext = rightHand ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
        this.animation = new BambooScrollAnimation(Util.getMillis(),
                ClientConfig.BAMBOO_SCROLL_ANIMATION_SECONDS.get() * 1000.0D,
                this.originalCameraType.isFirstPerson() ? 0.0D : ClientConfig.BAMBOO_SCROLL_CAMERA_SECONDS.get() * 1000.0D);
        this.glyphs = scroll.slips().stream()
                .map(line -> line.codePoints().mapToObj(code -> new String(Character.toChars(code))).toArray(String[]::new))
                .toList();
    }

    @Override
    protected void init() {
        this.minecraft.options.setCameraType(CameraType.FIRST_PERSON);
    }

    @Override
    public void tick() {
        if (this.minecraft.player == null || this.minecraft.level != this.level || !this.minecraft.player.isAlive()
                || !this.minecraft.player.getItemInHand(this.hand).is(ModItems.BAMBOO_SCROLL.get())
                || !Objects.equals(this.heldId, BambooScrollItemUtility.getId(this.minecraft.player.getItemInHand(this.hand)))
                || this.animation.sample(Util.getMillis()).finished()) {
            this.minecraft.setScreen(null);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        var frame = this.animation.sample(Util.getMillis());
        if (frame.open() == 1.0F && !frame.closing()) {
            graphics.drawCenteredString(this.font, Component.translatable("screen.ninecun_lingtai.bamboo_scroll.controls"),
                    this.width / 2, this.height - 14, 0xFFE8D4A4);
        }
    }

    public void updateCamera(Camera camera) {
        if (this.originalCameraType.isFirstPerson() || camera != this.minecraft.gameRenderer.getMainCamera()) {
            return;
        }
        float progress = (float) Mth.smoothstep(this.animation.sample(Util.getMillis()).camera());
        if (progress >= 1.0F) {
            return;
        }
        Vec3 eye = camera.getPosition();
        float yaw = camera.getYRot();
        float pitch = camera.getXRot();
        float thirdYaw = yaw + (this.originalCameraType.isMirrored() ? 180.0F : 0.0F);
        float thirdPitch = this.originalCameraType.isMirrored() ? -pitch : pitch;
        camera.setRotation(thirdYaw, thirdPitch);
        double distance = camera.getMaxZoom(4.0D);
        camera.move(-distance, 0.0D, 0.0D);
        camera.setPosition(camera.getPosition().lerp(eye, progress));
        camera.setRotation(Mth.rotLerp(progress, thirdYaw, yaw), Mth.lerp(progress, thirdPitch, pitch));
        camera.detached = distance * (1.0F - progress) > 0.5D;
    }

    public boolean rendersContext(ItemDisplayContext context) {
        return context == this.displayContext;
    }

    public float updateViewport(float viewport, float pixelsPerUnit) {
        this.pixelsPerUnit = pixelsPerUnit;
        this.maximumOffset = Math.max(0.0F, this.scroll.entry().slipCount() * BambooScrollLayoutUtility.SLIP_PITCH - viewport);
        this.offset = Mth.clamp(this.offset, 0.0F, this.maximumOffset);
        return this.offset;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 1) {
            this.onClose();
            return true;
        }
        var frame = this.animation.sample(Util.getMillis());
        this.dragging = button == 0 && frame.open() == 1.0F && !frame.closing();
        return this.dragging || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.dragging && button == 0 && this.pixelsPerUnit > 0.0F) {
            this.offset = Mth.clamp(this.offset + (float) (dragX / this.pixelsPerUnit
                    * ClientConfig.BAMBOO_SCROLL_DRAG_SENSITIVITY.get()), 0.0F, this.maximumOffset);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        this.dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || this.minecraft.options.keyInventory.matches(keyCode, scanCode)) {
            this.onClose();
            return true;
        }
        return true;
    }

    @Override
    public void onClose() {
        if (!this.animation.sample(Util.getMillis()).closing()) {
            this.animation.close(Util.getMillis());
            this.dragging = false;
            if (this.minecraft.player != null) {
                this.minecraft.player.playSound(SoundEvents.BOOK_PAGE_TURN, 0.7F, 0.6F);
            }
        }
    }

    @Override
    public void removed() {
        this.minecraft.options.setCameraType(this.originalCameraType);
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
