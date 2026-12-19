package com.thirdarm.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.thirdarm.ThirdArmMod;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

public class ThirdArmModel {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(new ResourceLocation(ThirdArmMod.MOD_ID, "third_arm"), "main");

    private final ModelPart root;
    private final ModelPart arm;
    private final ModelPart sleeve;

    public ThirdArmModel(ModelPart root) {
        this.root = root;
        this.arm = root.getChild("arm");
        this.sleeve = root.getChild("sleeve");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition part = mesh.getRoot();

        // Standard 4x12x4 Minecraft arm mapped to the player's right arm skin UVs.
        part.addOrReplaceChild(
                "arm",
                CubeListBuilder.create()
                        .texOffs(40, 16)
                        .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.ZERO
        );

        part.addOrReplaceChild(
                "sleeve",
                CubeListBuilder.create()
                        .texOffs(40, 32)
                        .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.25F)),
                PartPose.ZERO
        );

        return LayerDefinition.create(mesh, 64, 64);
    }

    public void setPose(float xRot, float yRot, float zRot) {
        this.arm.xRot = xRot;
        this.arm.yRot = yRot;
        this.arm.zRot = zRot;
        this.sleeve.xRot = xRot;
        this.sleeve.yRot = yRot;
        this.sleeve.zRot = zRot;
    }

    public void render(PoseStack poseStack, VertexConsumer consumer, int packedLight, int packedOverlay, boolean showSleeve) {
        this.arm.render(poseStack, consumer, packedLight, packedOverlay);
        if (showSleeve) {
            this.sleeve.render(poseStack, consumer, packedLight, packedOverlay);
        }
    }
}
