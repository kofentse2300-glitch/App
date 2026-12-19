package com.thirdarm.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.MapItem;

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

    public static boolean renderEmptyOffHand(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            float equipProgress,
            float swingProgress
    ) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || player.isInvisible() || !mc.options.getCameraType().isFirstPerson()) {
            return false;
        }
        if (player.getMainHandItem().getItem() instanceof MapItem) {
            return false;
        }

        EntityRenderer<? super AbstractClientPlayer> entityRenderer =
                mc.getEntityRenderDispatcher().getRenderer(player);
        if (!(entityRenderer instanceof PlayerRenderer playerRenderer)) {
            return false;
        }

        // Mirror the vanilla main-hand arm placement so the empty off-hand stays visible at resting height.
        HumanoidArm offArm = player.getMainArm().getOpposite();
        boolean isRight = offArm == HumanoidArm.RIGHT;
        float f = isRight ? 1.0F : -1.0F;
        float f1 = Mth.sqrt(swingProgress);
        float f2 = -0.3F * Mth.sin(f1 * (float) Math.PI);
        float f3 = 0.4F * Mth.sin(f1 * ((float) Math.PI * 2.0F));
        float f4 = -0.4F * Mth.sin(swingProgress * (float) Math.PI);

        poseStack.pushPose();
        poseStack.translate(f * (f2 + 0.64000005F), f3 + -0.6F, f4 + -0.71999997F);
        poseStack.mulPose(Axis.YP.rotationDegrees(f * 45.0F));
        float f5 = Mth.sin(swingProgress * swingProgress * (float) Math.PI);
        float f6 = Mth.sin(f1 * (float) Math.PI);
        poseStack.mulPose(Axis.YP.rotationDegrees(f * f6 * 70.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(f * f5 * -20.0F));
        poseStack.translate(f * -1.0F, 3.6F, 3.5F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(f * 120.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(200.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(f * -135.0F));
        poseStack.translate(f * 5.6F, 0.0F, 0.0F);
        if (isRight) {
            playerRenderer.renderRightHand(poseStack, bufferSource, packedLight, player);
        } else {
            playerRenderer.renderLeftHand(poseStack, bufferSource, packedLight, player);
        }
        poseStack.popPose();
        return true;
    }
}
