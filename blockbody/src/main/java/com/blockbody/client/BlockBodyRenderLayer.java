package com.blockbody.client;

import com.blockbody.body.BodyAccess;
import com.blockbody.body.BodySlot;
import com.blockbody.body.BodyState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.level.block.state.BlockState;

public final class BlockBodyRenderLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public BlockBodyRenderLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            AbstractClientPlayer player,
            float limbSwing,
            float limbSwingAmount,
            float partialTicks,
            float ageInTicks,
            float netHeadYaw,
            float headPitch
    ) {
        if (player.isInvisible()) {
            return;
        }
        BodyState state = BodyAccess.get(player);
        if (state.getEquippedCount() == 0) {
            return;
        }

        PlayerModel<AbstractClientPlayer> model = getParentModel();
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();

        // 1. Torso (8x12x4 px -> 0.5 x 0.75 x 0.25 blocks)
        if (state.hasTorso()) {
            BlockState bs = state.getBlockState(BodySlot.TORSO);
            renderLimbBlock(dispatcher, bs, model.body, poseStack, buffer, packedLight,
                    0.255f, 0.75f, -0.128f, -0.51f, -0.75f, 0.256f);
        }

        // 2. Right & Left Arms (4x12x4 px -> 0.25 x 0.75 x 0.25 blocks)
        BodySlot rightArmSlot = ClientBodyManager.getArmBodySlot(player, HumanoidArm.RIGHT);
        if (state.has(rightArmSlot)) {
            BlockState bs = state.getBlockState(rightArmSlot);
            renderLimbBlock(dispatcher, bs, model.rightArm, poseStack, buffer, packedLight,
                    0.064f, 0.625f, -0.126f, -0.252f, -0.75f, 0.252f);
        }

        BodySlot leftArmSlot = ClientBodyManager.getArmBodySlot(player, HumanoidArm.LEFT);
        if (state.has(leftArmSlot)) {
            BlockState bs = state.getBlockState(leftArmSlot);
            renderLimbBlock(dispatcher, bs, model.leftArm, poseStack, buffer, packedLight,
                    0.188f, 0.625f, -0.126f, -0.252f, -0.75f, 0.252f);
        }

        // 3. Left & Right Legs (4x12x4 px -> 0.25 x 0.75 x 0.25 blocks)
        if (state.hasRightLeg()) {
            BlockState bs = state.getBlockState(BodySlot.RIGHT_LEG);
            renderLimbBlock(dispatcher, bs, model.rightLeg, poseStack, buffer, packedLight,
                    0.126f, 0.75f, -0.126f, -0.252f, -0.75f, 0.252f);
        }
        if (state.hasLeftLeg()) {
            BlockState bs = state.getBlockState(BodySlot.LEFT_LEG);
            renderLimbBlock(dispatcher, bs, model.leftLeg, poseStack, buffer, packedLight,
                    0.126f, 0.75f, -0.126f, -0.252f, -0.75f, 0.252f);
        }

        // 4. Pulsing Heart Core block (visible inside glass torsos or floating when torso is empty!)
        if (state.hasHeart()) {
            BlockState heartBs = state.getBlockState(BodySlot.HEART);
            float pulse = 1.0f + 0.14f * Mth.sin((player.tickCount + partialTicks) * 0.18f);
            float s = 0.20f * pulse;
            ModelPart anchor = state.hasTorso() ? model.body : model.head;
            poseStack.pushPose();
            anchor.translateAndRotate(poseStack);
            float cy = state.hasTorso() ? 0.34f : (state.hasAnyLeg() ? -0.22f : -0.22f);
            float cz = state.hasTorso() ? -0.02f : 0.0f;
            poseStack.translate(s * 0.5f, cy + s * 0.5f, cz - s * 0.5f);
            poseStack.scale(-s, -s, s);
            dispatcher.renderSingleBlock(heartBs, poseStack, buffer, 0x00F000F0, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
    }

    private static void renderLimbBlock(
            BlockRenderDispatcher dispatcher,
            BlockState blockState,
            ModelPart part,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            float tx, float ty, float tz,
            float sx, float sy, float sz
    ) {
        poseStack.pushPose();
        part.translateAndRotate(poseStack);
        poseStack.translate(tx, ty, tz);
        poseStack.scale(sx, sy, sz);
        dispatcher.renderSingleBlock(blockState, poseStack, buffer, packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
    }
}
