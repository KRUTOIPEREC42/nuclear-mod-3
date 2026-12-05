package com.example.nuclearmod;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

/** Slim player-style model with twin tails and a bow, plus dance / wave / sit poses. */
public class YukiModel extends PlayerModel<YukiEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(NukeMod.MODID, "yuki"), "main");
    private final ModelPart tailL, tailR;

    public YukiModel(ModelPart root) {
        super(root, true);
        this.tailL = root.getChild("head").getChild("tail_l");
        this.tailR = root.getChild("head").getChild("tail_r");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, true);
        PartDefinition head = mesh.getRoot().getChild("head");
        head.addOrReplaceChild("tail_l", CubeListBuilder.create().texOffs(56, 16).addBox(-1F, 0F, -1F, 2F, 8F, 2F),
                PartPose.offsetAndRotation(5.2F, -6.5F, 3.5F, 0F, 0F, -0.12F));
        head.addOrReplaceChild("tail_r", CubeListBuilder.create().texOffs(56, 28).addBox(-1F, 0F, -1F, 2F, 8F, 2F),
                PartPose.offsetAndRotation(-5.2F, -6.5F, 3.5F, 0F, 0F, 0.12F));
        head.addOrReplaceChild("bow", CubeListBuilder.create().texOffs(56, 40).addBox(-1.5F, -1F, -0.5F, 3F, 2F, 1F),
                PartPose.offsetAndRotation(-3.2F, -8.7F, -2.2F, 0F, 0F, 0.35F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(YukiEntity e, float ls, float lsa, float age, float yaw, float pitch) {
        super.setupAnim(e, ls, lsa, age, yaw, pitch);
        if (e.isInSittingPose()) {
            float dy = 10F;
            head.y += dy; body.y += dy; rightArm.y += dy; leftArm.y += dy; rightLeg.y += dy; leftLeg.y += dy;
            rightLeg.xRot = -1.45F; leftLeg.xRot = -1.45F; rightLeg.yRot = 0.2F; leftLeg.yRot = -0.2F;
            rightArm.xRot = -0.6F; leftArm.xRot = -0.6F;
        } else if (e.isDancing()) {
            float t = age * 0.4F, s = (float) Math.sin(t);
            rightArm.xRot = -2.7F + s * 0.35F; leftArm.xRot = -2.7F - s * 0.35F;
            rightArm.zRot = 0.35F + s * 0.25F; leftArm.zRot = -0.35F - s * 0.25F;
            body.zRot = s * 0.08F; head.zRot = -s * 0.12F; head.xRot = -0.1F;
            rightLeg.xRot = s * 0.5F; leftLeg.xRot = -s * 0.5F;
        } else if (e.isWaving()) {
            rightArm.xRot = -2.8F;
            rightArm.zRot = 0.3F + (float) Math.sin(age * 0.6F) * 0.35F;
        }
        float sway = (float) Math.sin(age * 0.12F) * 0.06F, run = lsa * 0.5F * (float) Math.cos(ls * 0.6F);
        tailL.zRot = -0.12F + sway; tailR.zRot = 0.12F - sway;
        tailL.xRot = run; tailR.xRot = run;
        leftPants.copyFrom(leftLeg); rightPants.copyFrom(rightLeg);
        leftSleeve.copyFrom(leftArm); rightSleeve.copyFrom(rightArm);
        jacket.copyFrom(body); hat.copyFrom(head);
    }
}
