package net.seraphina.ninecun_lingtai.client.model;

import com.google.common.collect.Iterables;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.seraphina.ninecun_lingtai.common.cultivation.QiMeditationPose;

import java.util.List;

public final class QiMeditationModel extends PlayerModel<AbstractClientPlayer> {
    private final ModelPart[] limbs;
    private final ModelPart[] clothing;
    private final List<ModelPart> additionalParts;

    public QiMeditationModel(boolean slim) {
        this(createRoot(slim), slim);
    }

    private QiMeditationModel(ModelPart root, boolean slim) {
        super(root, slim);
        this.limbs = new ModelPart[]{this.rightArm, this.leftArm, root.getChild("right_forearm"),
                root.getChild("left_forearm"), this.rightLeg, this.leftLeg,
                root.getChild("right_shin"), root.getChild("left_shin")};
        this.clothing = new ModelPart[]{this.rightSleeve, this.leftSleeve, root.getChild("right_forearm_sleeve"),
                root.getChild("left_forearm_sleeve"), this.rightPants, this.leftPants,
                root.getChild("right_shin_pants"), root.getChild("left_shin_pants")};
        this.additionalParts = List.of(this.limbs[2], this.limbs[3], this.limbs[6], this.limbs[7],
                this.clothing[2], this.clothing[3], this.clothing[6], this.clothing[7]);
        this.setupAnim(null, 0, 0, 0, 0, 0);
    }

    private static ModelPart createRoot(boolean slim) {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, slim);
        String[] names = {"right_arm", "left_arm", "right_forearm", "left_forearm", "right_leg", "left_leg", "right_shin", "left_shin"};
        String[] clothes = {"right_sleeve", "left_sleeve", "right_forearm_sleeve", "left_forearm_sleeve", "right_pants", "left_pants", "right_shin_pants", "left_shin_pants"};
        int[][] skinUv = {{40,16}, {32,48}, {40,22}, {32,54}, {0,16}, {16,48}, {0,22}, {16,54}};
        int[][] clothingUv = {{40,32}, {48,48}, {40,38}, {48,54}, {0,32}, {0,48}, {0,38}, {0,54}};
        for (int i = 0; i < names.length; i++) {
            float width = i < 4 && slim ? 3 : 4;
            mesh.getRoot().addOrReplaceChild(names[i], CubeListBuilder.create().texOffs(skinUv[i][0], skinUv[i][1])
                    .addBox(-width / 2, 0, -2, width, 6, 4), PartPose.ZERO);
            mesh.getRoot().addOrReplaceChild(clothes[i], CubeListBuilder.create().texOffs(clothingUv[i][0], clothingUv[i][1])
                    .addBox(-width / 2, 0, -2, width, 6, 4, new CubeDeformation(0.25F)), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }

    @Override
    protected Iterable<ModelPart> bodyParts() {
        return Iterables.concat(super.bodyParts(), this.additionalParts);
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay,
                               float red, float green, float blue, float alpha) {
        for (ModelPart part : this.headParts()) {
            part.render(pose, buffer, light, overlay, red, green, blue, alpha);
        }
        for (ModelPart part : this.bodyParts()) {
            part.render(pose, buffer, light, overlay, red, green, blue, alpha);
        }
    }

    @Override
    public void setupAnim(AbstractClientPlayer player, float walk, float amount, float age, float yaw, float pitch) {
        this.head.setPos(0, 8, 0);
        this.head.setRotation(0.04F, 0, 0);
        this.hat.copyFrom(this.head);
        this.body.setPos(0, 8, 0);
        this.body.setRotation(0, 0, 0);
        this.jacket.copyFrom(this.body);
        this.crouching = false;
        this.riding = false;
        for (int i = 0; i < this.limbs.length; i++) {
            float[] bone = QiMeditationPose.LIMBS[i];
            float dx = bone[3] - bone[0], dy = bone[4] - bone[1], dz = bone[5] - bone[2];
            float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            ModelPart part = this.limbs[i];
            part.setPos(bone[0], bone[1], bone[2]);
            part.setRotation((float) Math.asin(dz / length), 0, (float) Math.atan2(-dx, dy));
            part.yScale = length / 6.0F;
            this.clothing[i].copyFrom(part);
            this.clothing[i].visible = player == null || (i < 4
                    ? (i % 2 == 0 ? this.rightSleeve.visible : this.leftSleeve.visible)
                    : (i % 2 == 0 ? this.rightPants.visible : this.leftPants.visible));
        }
    }
}
