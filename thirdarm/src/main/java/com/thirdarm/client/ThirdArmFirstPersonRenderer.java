package com.thirdarm.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelPart;

public final class ThirdArmFirstPersonRenderer {
    private static final float FORWARD_X_ROT = -(float) (Math.PI / 2.0);
    private static final float IDLE_X_ROT = -1.25F;

    private static ThirdArmModel cachedModel;

    private ThirdArmFirstPersonRenderer() {}

    public static void init(EntityModelSet modelSet) {
        cachedModel = new ThirdArmModel(modelSet.bakeLayer(ThirdArmModel.LAYER_LOCATION));
    }

    public static void render(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            float partialTick
    ) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || player.isInvisible() || !mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        if (cachedModel == null) {
            cachedModel = new ThirdArmModel(mc.getEntityModels().bakeLayer(ThirdArmModel.LAYER_LOCATION));
        }

        boolean petting = ClientPettingState.isPetting(player.getId());
        boolean showSleeve = player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE);
        float ageInTicks = player.tickCount + partialTick;

        poseStack.pushPose();
        if (petting) {
            // Moves strictly back and forth along the camera forward (-Z) axis.
            float stroke = Mth.sin(ageInTicks * 0.45F) * 0.16F;
            poseStack.translate(0.0F, -0.44F, -0.30F - stroke);
            cachedModel.setPose(FORWARD_X_ROT, 0.0F, 0.0F);
        } else {
            // Visible static chest arm at bottom center of first-person view.
            poseStack.translate(0.0F, -0.52F, -0.24F);
            cachedModel.setPose(IDLE_X_ROT, 0.0F, 0.0F);
        }

        // Convert camera space (+Y up) to model space (+Y down) while keeping -Z forward.
        poseStack.scale(-0.75F, -0.75F, 0.75F);

        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityTranslucent(player.getSkinTextureLocation()));
        cachedModel.render(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY, showSleeve);
        poseStack.popPose();
    }
}
