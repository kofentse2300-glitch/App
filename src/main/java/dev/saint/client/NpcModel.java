package dev.saint.client;

import dev.saint.entity.Race;
import dev.saint.entity.SfNpc;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A person: the usual humanoid with horns, ears, fins and wings switched on by race. */
public class NpcModel extends HumanoidModel<SfNpc> {
    private final ModelPart hornR, hornL, earR, earL, fin, wingR, wingL;

    public NpcModel(ModelPart root) {
        super(root);
        hornR = head.getChild("horn_r");
        hornL = head.getChild("horn_l");
        earR = head.getChild("ear_r");
        earL = head.getChild("ear_l");
        fin = head.getChild("fin");
        wingR = body.getChild("wing_r");
        wingL = body.getChild("wing_l");
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0f);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.getChild("head");
        head.addOrReplaceChild("horn_r", CubeListBuilder.create().texOffs(0, 32).addBox(-1f, -4f, -1f, 2, 4, 2), PartPose.offsetAndRotation(-2.5f, -7.5f, -1f, -0.25f, 0f, -0.4f));
        head.addOrReplaceChild("horn_l", CubeListBuilder.create().texOffs(0, 32).mirror().addBox(-1f, -4f, -1f, 2, 4, 2), PartPose.offsetAndRotation(2.5f, -7.5f, -1f, -0.25f, 0f, 0.4f));
        head.addOrReplaceChild("ear_r", CubeListBuilder.create().texOffs(10, 32).addBox(-3f, -1f, -0.5f, 3, 2, 1), PartPose.offsetAndRotation(-3.8f, -4f, 0f, 0f, 0f, 0.4f));
        head.addOrReplaceChild("ear_l", CubeListBuilder.create().texOffs(10, 32).mirror().addBox(0f, -1f, -0.5f, 3, 2, 1), PartPose.offsetAndRotation(3.8f, -4f, 0f, 0f, 0f, -0.4f));
        head.addOrReplaceChild("fin", CubeListBuilder.create().texOffs(0, 44).addBox(-0.5f, -5f, -3f, 1, 5, 6), PartPose.offset(0f, -8f, 0f));
        PartDefinition body = root.getChild("body");
        body.addOrReplaceChild("wing_r", CubeListBuilder.create().texOffs(24, 32).addBox(-10f, -2f, 0f, 10, 14, 1), PartPose.offsetAndRotation(-1.5f, 2f, 2f, 0f, 0.5f, 0f));
        body.addOrReplaceChild("wing_l", CubeListBuilder.create().texOffs(24, 32).mirror().addBox(0f, -2f, 0f, 10, 14, 1), PartPose.offsetAndRotation(1.5f, 2f, 2f, 0f, -0.5f, 0f));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(SfNpc e, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.riding = e.isSitting();
        super.setupAnim(e, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        Race r = e.race();
        boolean horns = r == Race.ONI || r == Race.DRAGONKIN;
        hornR.visible = hornL.visible = horns;
        earR.visible = earL.visible = r == Race.ELF || r == Race.DARK_ELF;
        fin.visible = r == Race.FISHMAN || r == Race.MERFOLK;
        boolean wings = r == Race.DRAGONKIN;
        wingR.visible = wingL.visible = wings;
        if (wings) {
            float flap = e.isFlyingNpc() ? Mth.sin(ageInTicks * 0.45f) * 0.55f : Mth.sin(ageInTicks * 0.08f) * 0.06f;
            wingR.yRot = 0.5f + flap;
            wingL.yRot = -0.5f - flap;
        }
        if (e.isFlyingNpc()) {
            rightArm.zRot = 1.3f;
            leftArm.zRot = -1.3f;
            rightArm.xRot = 0;
            leftArm.xRot = 0;
            rightLeg.xRot = 0.2f;
            leftLeg.xRot = 0.2f;
        }
        if (r == Race.SAINT) {
            // the Saint keeps his hands folded in his sleeves
            rightArm.xRot = -0.9f;
            leftArm.xRot = -0.9f;
            rightArm.yRot = -0.5f;
            leftArm.yRot = 0.5f;
        }
    }
}
