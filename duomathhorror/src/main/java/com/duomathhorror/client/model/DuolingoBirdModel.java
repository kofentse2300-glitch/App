package com.duomathhorror.client.model;

import com.duomathhorror.DuoMathHorrorMod;
import com.duomathhorror.client.animation.DuolingoBirdAnimations;
import com.duomathhorror.entity.DuolingoBirdEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class DuolingoBirdModel<T extends DuolingoBirdEntity> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(new ResourceLocation(DuoMathHorrorMod.MODID, "duolingo_bird"), "main");

    private final ModelPart root;
    private final ModelPart neckUpper;
    private final ModelPart head;
    private final ModelPart lowerJaw;
    private final ModelPart[] leftPrimaryFeathers = new ModelPart[4];
    private final ModelPart[] rightPrimaryFeathers = new ModelPart[4];
    private final ModelPart[] leftSecondaryFeathers = new ModelPart[3];
    private final ModelPart[] rightSecondaryFeathers = new ModelPart[3];
    private final ModelPart[] tailFeathers = new ModelPart[5];
    private final ModelPart[] crestFeathers = new ModelPart[5];
    private final ModelPart[] ruffFeathers = new ModelPart[4];

    public DuolingoBirdModel(ModelPart root) {
        this.root = root.getChild("root");
        ModelPart pelvis = this.root.getChild("pelvis");
        ModelPart torso = pelvis.getChild("torso");
        ModelPart neckLower = torso.getChild("neck_lower");
        this.neckUpper = neckLower.getChild("neck_upper");
        this.head = this.neckUpper.getChild("head");
        this.lowerJaw = this.head.getChild("lower_jaw");

        ModelPart lUpper = torso.getChild("left_shoulder").getChild("left_upper_wing");
        ModelPart lFore = lUpper.getChild("left_forewing");
        ModelPart rUpper = torso.getChild("right_shoulder").getChild("right_upper_wing");
        ModelPart rFore = rUpper.getChild("right_forewing");

        for (int i = 0; i < 4; i++) {
            this.leftPrimaryFeathers[i] = lFore.getChild("left_primary_feather_" + (i + 1));
            this.rightPrimaryFeathers[i] = rFore.getChild("right_primary_feather_" + (i + 1));
            this.ruffFeathers[i] = torso.getChild("ruff_feather_" + (i + 1));
        }
        for (int i = 0; i < 3; i++) {
            this.leftSecondaryFeathers[i] = lUpper.getChild("left_secondary_feather_" + (i + 1));
            this.rightSecondaryFeathers[i] = rUpper.getChild("right_secondary_feather_" + (i + 1));
        }

        ModelPart tailTip = pelvis.getChild("tail_base").getChild("tail_mid").getChild("tail_tip");
        for (int i = 0; i < 5; i++) {
            this.tailFeathers[i] = tailTip.getChild("tail_feather_" + (i + 1));
        }

        ModelPart lTuft = this.head.getChild("left_ear_tuft");
        ModelPart rTuft = this.head.getChild("right_ear_tuft");
        this.crestFeathers[0] = lTuft.getChild("left_crest_feather_1");
        this.crestFeathers[1] = lTuft.getChild("left_crest_feather_2");
        this.crestFeathers[2] = this.head.getChild("crown_feather");
        this.crestFeathers[3] = rTuft.getChild("right_crest_feather_1");
        this.crestFeathers[4] = rTuft.getChild("right_crest_feather_2");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition rootDef = mesh.getRoot();

        PartDefinition root = rootDef.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition pelvis = root.addOrReplaceChild("pelvis", CubeListBuilder.create(), PartPose.offset(0.0F, -9.0F, 0.0F));

        PartDefinition torso = pelvis.addOrReplaceChild("torso",
                CubeListBuilder.create().texOffs(0, 0).addBox(-7.0F, -14.0F, -6.0F, 14.0F, 14.0F, 12.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, -1.0F, 0.0F));

        torso.addOrReplaceChild("chest",
                CubeListBuilder.create().texOffs(0, 26).addBox(-5.5F, -5.0F, -1.5F, 11.0F, 10.0F, 3.0F),
                PartPose.offset(0.0F, -7.0F, -5.5F));

        float[] ruffX = {-4.5F, -1.5F, 1.5F, 4.5F};
        for (int i = 0; i < 4; i++) {
            torso.addOrReplaceChild("ruff_feather_" + (i + 1),
                    CubeListBuilder.create().texOffs(34, 74).addBox(-1.0F, 0.0F, -0.5F, 2.0F, 3.5F, 1.0F),
                    PartPose.offset(ruffX[i], -12.5F, -6.0F));
        }

        PartDefinition neckLower = torso.addOrReplaceChild("neck_lower",
                CubeListBuilder.create().texOffs(52, 0).addBox(-4.0F, -4.0F, -3.5F, 8.0F, 4.0F, 7.0F),
                PartPose.offset(0.0F, -14.0F, 0.0F));

        PartDefinition neckUpper = neckLower.addOrReplaceChild("neck_upper",
                CubeListBuilder.create().texOffs(52, 11).addBox(-3.5F, -4.0F, -3.0F, 7.0F, 4.0F, 6.0F),
                PartPose.offset(0.0F, -4.0F, 0.0F));

        PartDefinition head = neckUpper.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 40).addBox(-8.0F, -13.0F, -6.5F, 16.0F, 13.0F, 13.0F),
                PartPose.offset(0.0F, -4.0F, 0.0F));

        PartDefinition lTuft = head.addOrReplaceChild("left_ear_tuft", CubeListBuilder.create().texOffs(58, 22).addBox(-2.0F, -3.5F, -1.5F, 3.0F, 3.5F, 3.0F), PartPose.offset(-6.5F, -13.0F, 0.0F));
        lTuft.addOrReplaceChild("left_crest_feather_1", CubeListBuilder.create().texOffs(70, 22).addBox(-0.6F, -3.5F, -0.6F, 1.2F, 3.5F, 1.2F), PartPose.offset(-1.0F, -3.5F, -0.5F));
        lTuft.addOrReplaceChild("left_crest_feather_2", CubeListBuilder.create().texOffs(70, 22).addBox(-0.6F, -3.0F, -0.6F, 1.2F, 3.0F, 1.2F), PartPose.offset(0.5F, -3.5F, 0.8F));

        PartDefinition rTuft = head.addOrReplaceChild("right_ear_tuft", CubeListBuilder.create().texOffs(58, 22).addBox(-1.0F, -3.5F, -1.5F, 3.0F, 3.5F, 3.0F), PartPose.offset(6.5F, -13.0F, 0.0F));
        rTuft.addOrReplaceChild("right_crest_feather_1", CubeListBuilder.create().texOffs(70, 22).addBox(-0.6F, -3.5F, -0.6F, 1.2F, 3.5F, 1.2F), PartPose.offset(1.0F, -3.5F, -0.5F));
        rTuft.addOrReplaceChild("right_crest_feather_2", CubeListBuilder.create().texOffs(70, 22).addBox(-0.6F, -3.0F, -0.6F, 1.2F, 3.0F, 1.2F), PartPose.offset(-0.5F, -3.5F, 0.8F));

        head.addOrReplaceChild("crown_feather", CubeListBuilder.create().texOffs(70, 22).addBox(-0.6F, -3.2F, -0.6F, 1.2F, 3.2F, 1.2F), PartPose.offset(0.0F, -13.0F, 0.5F));

        head.addOrReplaceChild("left_eye", CubeListBuilder.create().texOffs(0, 66).addBox(-2.5F, -2.5F, -1.0F, 5.0F, 5.0F, 2.0F), PartPose.offset(-4.0F, -7.0F, -6.5F));
        head.addOrReplaceChild("right_eye", CubeListBuilder.create().texOffs(0, 66).addBox(-2.5F, -2.5F, -1.0F, 5.0F, 5.0F, 2.0F), PartPose.offset(4.0F, -7.0F, -6.5F));
        head.addOrReplaceChild("upper_beak", CubeListBuilder.create().texOffs(16, 66).addBox(-2.0F, -1.5F, -4.0F, 4.0F, 2.0F, 4.0F), PartPose.offset(0.0F, -4.0F, -6.5F));

        PartDefinition lowerJaw = head.addOrReplaceChild("lower_jaw",
                CubeListBuilder.create().texOffs(16, 73).addBox(-1.8F, -0.5F, -3.5F, 3.6F, 1.5F, 3.5F),
                PartPose.offset(0.0F, -2.3F, -6.0F));
        lowerJaw.addOrReplaceChild("tongue_tendril",
                CubeListBuilder.create().texOffs(34, 66).addBox(-0.8F, -0.4F, -4.5F, 1.6F, 1.0F, 4.5F),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        // Left & Right Wings with Individual Secondary & Primary Feather Bones
        PartDefinition lShoulder = torso.addOrReplaceChild("left_shoulder", CubeListBuilder.create().texOffs(46, 40).addBox(-2.0F, -1.0F, -2.5F, 3.0F, 3.0F, 5.0F), PartPose.offset(-7.5F, -11.0F, 0.0F));
        PartDefinition lUpper = lShoulder.addOrReplaceChild("left_upper_wing", CubeListBuilder.create().texOffs(58, 40).addBox(-2.0F, 0.0F, -3.0F, 2.0F, 8.0F, 6.0F), PartPose.offset(-1.5F, 1.0F, 0.0F));
        for (int i = 0; i < 3; i++) {
            lUpper.addOrReplaceChild("left_secondary_feather_" + (i + 1),
                    CubeListBuilder.create().texOffs(74, 40).addBox(-0.5F, 0.0F, -0.8F, 1.0F, 5.5F, 1.6F),
                    PartPose.offset(-1.4F, 2.5F + i * 1.3F, 2.2F - i * 1.8F));
        }
        PartDefinition lFore = lUpper.addOrReplaceChild("left_forewing", CubeListBuilder.create().texOffs(58, 54).addBox(-1.5F, 0.0F, -2.5F, 1.5F, 7.0F, 5.0F), PartPose.offset(0.0F, 8.0F, 0.0F));
        for (int i = 0; i < 4; i++) {
            lFore.addOrReplaceChild("left_primary_feather_" + (i + 1),
                    CubeListBuilder.create().texOffs(74, 54).addBox(-0.4F, 0.0F, -0.7F, 0.8F, 6.5F - i * 0.5F, 1.4F),
                    PartPose.offset(-0.8F, 5.0F + i * 0.6F, 2.0F - i * 1.3F));
        }
        lFore.addOrReplaceChild("left_wing_claws", CubeListBuilder.create().texOffs(46, 54).addBox(-1.0F, 0.0F, -2.0F, 1.0F, 3.0F, 4.0F), PartPose.offset(0.0F, 7.0F, 0.0F));

        PartDefinition rShoulder = torso.addOrReplaceChild("right_shoulder", CubeListBuilder.create().texOffs(46, 40).addBox(-1.0F, -1.0F, -2.5F, 3.0F, 3.0F, 5.0F), PartPose.offset(7.5F, -11.0F, 0.0F));
        PartDefinition rUpper = rShoulder.addOrReplaceChild("right_upper_wing", CubeListBuilder.create().texOffs(58, 40).addBox(0.0F, 0.0F, -3.0F, 2.0F, 8.0F, 6.0F), PartPose.offset(1.5F, 1.0F, 0.0F));
        for (int i = 0; i < 3; i++) {
            rUpper.addOrReplaceChild("right_secondary_feather_" + (i + 1),
                    CubeListBuilder.create().texOffs(74, 40).addBox(-0.5F, 0.0F, -0.8F, 1.0F, 5.5F, 1.6F),
                    PartPose.offset(1.4F, 2.5F + i * 1.3F, 2.2F - i * 1.8F));
        }
        PartDefinition rFore = rUpper.addOrReplaceChild("right_forewing", CubeListBuilder.create().texOffs(58, 54).addBox(0.0F, 0.0F, -2.5F, 1.5F, 7.0F, 5.0F), PartPose.offset(0.0F, 8.0F, 0.0F));
        for (int i = 0; i < 4; i++) {
            rFore.addOrReplaceChild("right_primary_feather_" + (i + 1),
                    CubeListBuilder.create().texOffs(74, 54).addBox(-0.4F, 0.0F, -0.7F, 0.8F, 6.5F - i * 0.5F, 1.4F),
                    PartPose.offset(0.8F, 5.0F + i * 0.6F, 2.0F - i * 1.3F));
        }
        rFore.addOrReplaceChild("right_wing_claws", CubeListBuilder.create().texOffs(46, 54).addBox(0.0F, 0.0F, -2.0F, 1.0F, 3.0F, 4.0F), PartPose.offset(0.0F, 7.0F, 0.0F));

        // 3-bone tail + 5 individual tail fan feathers
        PartDefinition tailBase = pelvis.addOrReplaceChild("tail_base", CubeListBuilder.create().texOffs(28, 26).addBox(-3.5F, -1.0F, 0.0F, 7.0F, 2.0F, 4.0F), PartPose.offset(0.0F, -2.0F, 5.5F));
        PartDefinition tailMid = tailBase.addOrReplaceChild("tail_mid", CubeListBuilder.create().texOffs(28, 32).addBox(-3.0F, -1.0F, 0.0F, 6.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 4.0F));
        PartDefinition tailTip = tailMid.addOrReplaceChild("tail_tip", CubeListBuilder.create().texOffs(28, 38).addBox(-2.0F, -0.5F, 0.0F, 4.0F, 1.5F, 3.5F), PartPose.offset(0.0F, 0.0F, 4.0F));
        for (int i = 0; i < 5; i++) {
            float offsetX = (i - 2) * 1.4F;
            tailTip.addOrReplaceChild("tail_feather_" + (i + 1),
                    CubeListBuilder.create().texOffs(74, 70).addBox(-0.7F, -0.35F, 0.0F, 1.4F, 0.7F, 5.5F - Math.abs(i - 2) * 0.7F),
                    PartPose.offsetAndRotation(offsetX, 0.0F, 3.0F, 0.0F, offsetX * 0.14F, 0.0F));
        }

        // Legs (Thigh -> Shin -> Talons)
        PartDefinition lThigh = pelvis.addOrReplaceChild("left_thigh", CubeListBuilder.create().texOffs(0, 74).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 4.0F, 3.0F), PartPose.offset(-3.5F, 0.0F, 0.0F));
        PartDefinition lShin = lThigh.addOrReplaceChild("left_shin", CubeListBuilder.create().texOffs(0, 81).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offset(0.0F, 4.0F, 0.0F));
        lShin.addOrReplaceChild("left_talons", CubeListBuilder.create().texOffs(0, 88).addBox(-1.5F, 0.0F, -3.0F, 3.0F, 1.0F, 4.0F), PartPose.offset(0.0F, 4.0F, 0.0F));

        PartDefinition rThigh = pelvis.addOrReplaceChild("right_thigh", CubeListBuilder.create().texOffs(0, 74).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 4.0F, 3.0F), PartPose.offset(3.5F, 0.0F, 0.0F));
        PartDefinition rShin = rThigh.addOrReplaceChild("right_shin", CubeListBuilder.create().texOffs(0, 81).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offset(0.0F, 4.0F, 0.0F));
        rShin.addOrReplaceChild("right_talons", CubeListBuilder.create().texOffs(0, 88).addBox(-1.5F, 0.0F, -3.0F, 3.0F, 1.0F, 4.0F), PartPose.offset(0.0F, 4.0F, 0.0F));

        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180F);
        this.head.xRot = headPitch * ((float) Math.PI / 180F);

        this.animateWalk(DuolingoBirdAnimations.WALK, limbSwing, limbSwingAmount, 2.0F, 2.5F);
        this.animate(entity.idleAnimationState, DuolingoBirdAnimations.IDLE, ageInTicks, 1.0F);
        this.animate(entity.happyAnimationState, DuolingoBirdAnimations.HAPPY, ageInTicks, 1.0F);
        this.animate(entity.angryAnimationState, DuolingoBirdAnimations.ANGRY, ageInTicks, 1.0F);
        this.animate(entity.huntAnimationState, DuolingoBirdAnimations.HUNT, ageInTicks, 1.0F);
        this.animate(entity.jumpscareAnimationState, DuolingoBirdAnimations.JUMPSCARE, ageInTicks, 1.0F);
        this.animate(entity.apologyAnimationState, DuolingoBirdAnimations.APOLOGY, ageInTicks, 1.0F);

        int phase = entity.getPhase();
        boolean feral = phase == DuolingoBirdEntity.PHASE_HUNT || phase == DuolingoBirdEntity.PHASE_JUMPSCARE;
        boolean angry = feral || phase == DuolingoBirdEntity.PHASE_ANGRY;
        float speed = feral ? 0.85F : angry ? 0.55F : 0.16F;
        float bristle = feral ? 0.52F : angry ? 0.34F : 0.08F;

        for (int i = 0; i < 4; i++) {
            float wave = Mth.sin(ageInTicks * speed - i * 0.65F) * (feral ? 0.32F : 0.12F);
            this.leftPrimaryFeathers[i].xRot = bristle + wave;
            this.leftPrimaryFeathers[i].zRot = -(0.12F * i + (feral ? 0.22F : 0.04F));
            this.rightPrimaryFeathers[i].xRot = bristle - wave;
            this.rightPrimaryFeathers[i].zRot = 0.12F * i + (feral ? 0.22F : 0.04F);
            this.ruffFeathers[i].xRot = -(bristle * 0.9F + Mth.cos(ageInTicks * speed + i) * 0.12F);
        }
        for (int i = 0; i < 3; i++) {
            float wave = Mth.cos(ageInTicks * speed - i * 0.5F) * 0.15F;
            this.leftSecondaryFeathers[i].xRot = bristle * 0.7F + wave;
            this.rightSecondaryFeathers[i].xRot = bristle * 0.7F - wave;
        }
        for (int i = 0; i < 5; i++) {
            this.tailFeathers[i].xRot = Mth.sin(ageInTicks * speed + i * 0.7F) * (feral ? 0.26F : 0.08F);
            this.crestFeathers[i].xRot = -(bristle * 0.8F) + Mth.sin(ageInTicks * speed + i) * 0.15F;
        }

        if (phase == DuolingoBirdEntity.PHASE_HUNT) {
            this.neckUpper.y -= 3.5F;
            this.lowerJaw.xRot += 0.65F;
        }
    }
}
