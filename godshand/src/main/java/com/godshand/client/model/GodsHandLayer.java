package com.godshand.client.model;

import com.godshand.item.GodsHandItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

/**
 * Renders the sculpted 3D God's Hand gauntlet directly over the player's off-hand forearm
 * in third-person view.
 */
public class GodsHandLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public GodsHandLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                       AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!GodsHandItem.isInOffHand(player)) {
            return;
        }
        poseStack.pushPose();
        getParentModel().leftArm.translateAndRotate(poseStack);
        // Align over the lower half of the left arm extending past the hand
        poseStack.translate(0.065f, 0.56f, 0.0f);
        poseStack.mulPose(Axis.XP.rotationDegrees(180.0f));
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0f));
        poseStack.scale(0.95f, 0.95f, 0.95f);

        GodsHandModel.render(poseStack, ageInTicks / 20.0f, true, true);
        poseStack.popPose();
    }
}
