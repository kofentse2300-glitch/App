package com.ninjagomod.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.ninjagomod.client.ClientPacketHandler;
import com.ninjagomod.data.PlayerNinjagoData;
import com.ninjagomod.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class FourArmsLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private final ModelPart extraRightArm;
    private final ModelPart extraLeftArm;

    public FourArmsLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
        ModelPart root = createArmsLayer().bakeRoot();
        this.extraRightArm = root.getChild("extra_right_arm");
        this.extraLeftArm = root.getChild("extra_left_arm");
    }

    private static LayerDefinition createArmsLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("extra_right_arm",
                CubeListBuilder.create().texOffs(40, 16)
                        .addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.05F)),
                PartPose.offset(-5.5F, 5.5F, 1.5F));
        root.addOrReplaceChild("extra_left_arm",
                CubeListBuilder.create().texOffs(32, 48)
                        .addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.05F)),
                PartPose.offset(5.5F, 5.5F, 1.5F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                       AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        PlayerNinjagoData data = ClientPacketHandler.getPlayerData(player.getUUID());
        if (!data.isFourArmsActive() || player.isInvisible()) return;

        PlayerModel<AbstractClientPlayer> parent = getParentModel();
        float wave = (float) Math.sin(ageInTicks * 0.12F) * 0.08F;

        extraRightArm.xRot = parent.rightArm.xRot * 0.85F - 0.35F + wave;
        extraRightArm.yRot = parent.rightArm.yRot - 0.15F;
        extraRightArm.zRot = 0.25F;

        extraLeftArm.xRot = parent.leftArm.xRot * 0.85F - 0.35F - wave;
        extraLeftArm.yRot = parent.leftArm.yRot + 0.15F;
        extraLeftArm.zRot = -0.25F;

        VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucent(player.getSkinTextureLocation()));
        extraRightArm.render(poseStack, vc, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 0.92F, 0.78F, 1.0F);
        extraLeftArm.render(poseStack, vc, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 0.92F, 0.78F, 1.0F);

        // Render Golden Weapons held in the two extra arms
        renderExtraHeldWeapon(poseStack, buffer, packedLight, player, extraRightArm,
                new ItemStack(ModItems.SCYTHE_OF_QUAKES.get()), true);
        renderExtraHeldWeapon(poseStack, buffer, packedLight, player, extraLeftArm,
                new ItemStack(ModItems.NUNCHUCKS_OF_LIGHTNING.get()), false);
    }

    private void renderExtraHeldWeapon(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                       AbstractClientPlayer player, ModelPart arm, ItemStack stack, boolean rightSide) {
        poseStack.pushPose();
        arm.translateAndRotate(poseStack);
        poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        poseStack.translate(rightSide ? -0.06D : 0.06D, 0.12D, -0.62D);
        poseStack.scale(0.85F, 0.85F, 0.85F);
        Minecraft.getInstance().getItemRenderer().renderStatic(
                stack,
                rightSide ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.THIRD_PERSON_LEFT_HAND,
                packedLight,
                OverlayTexture.NO_OVERLAY,
                poseStack,
                buffer,
                player.level(),
                player.getId()
        );
        poseStack.popPose();
    }
}
