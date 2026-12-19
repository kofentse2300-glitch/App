package com.thirdarm.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelPart;

public class ThirdArmLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final float FORWARD_X_ROT = -(float) (Math.PI / 2.0);
    private static final float IDLE_X_ROT = -1.15F;

    private final ThirdArmModel thirdArmModel;

    public ThirdArmLayer(
            RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent,
            EntityModelSet modelSet
    ) {
        super(parent);
        this.thirdArmModel = new ThirdArmModel(modelSet.bakeLayer(ThirdArmModel.LAYER_LOCATION));
    }

    @Override
    public void render(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            AbstractClientPlayer player,
            float limbSwing,
            float limbSwingAmount,
            float partialTick,
            float ageInTicks,
            float netHeadYaw,
            float headPitch
    ) {
        if (player.isInvisible()) {
            return;
        }

        boolean petting = ClientPettingState.isPetting(player.getId());
        boolean showSleeve = player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE);

        poseStack.pushPose();
        // Attach to the front center of the player's upper chest/torso.
        this.getParentModel().body.translateAndRotate(poseStack);

        if (petting) {
            // Simple back-and-forth petting motion along the forward (-Z) axis only.
            float stroke = Mth.sin(ageInTicks * 0.45F) * 0.12F;
            poseStack.translate(0.0F, 0.28F, -0.14F + stroke);
            this.thirdArmModel.setPose(FORWARD_X_ROT, 0.0F, 0.0F);
        } else {
            // Completely static when idle.
            poseStack.translate(0.0F, 0.28F, -0.125F);
            this.thirdArmModel.setPose(IDLE_X_ROT, 0.0F, 0.0F);
        }

        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityTranslucent(player.getSkinTextureLocation()));
        this.thirdArmModel.render(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY, showSleeve);
        poseStack.popPose();
    }
}
