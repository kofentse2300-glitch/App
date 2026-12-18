package com.godshand.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class GodsHandRenderer extends BlockEntityWithoutLevelRenderer {
    public GodsHandRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack,
                             MultiBufferSource buffer, int packedLight, int packedOverlay) {
        Minecraft mc = Minecraft.getInstance();
        float time = (mc.level != null ? mc.level.getGameTime() : 0L) + mc.getFrameTime();
        float timeSec = time / 20.0f;

        boolean left = context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
        boolean inHand = context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                || context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;

        poseStack.pushPose();
        poseStack.translate(0.5f, 0.5f, 0.5f);

        if (context == ItemDisplayContext.GUI) {
            poseStack.scale(1.45f, 1.45f, 1.45f);
            poseStack.translate(0.0f, 0.02f, 0.0f);
            poseStack.mulPose(Axis.YP.rotationDegrees(timeSec * 22.0f));
        } else if (context == ItemDisplayContext.GROUND) {
            poseStack.scale(1.1f, 1.1f, 1.1f);
            poseStack.translate(0.0f, 0.1f + (float) Math.sin(timeSec * 2.5f) * 0.06f, 0.0f);
            poseStack.mulPose(Axis.YP.rotationDegrees(timeSec * 36.0f));
        } else if (context == ItemDisplayContext.FIXED) {
            poseStack.scale(1.4f, 1.4f, 1.4f);
        } else {
            poseStack.scale(1.3f, 1.3f, 1.3f);
        }

        GodsHandModel.render(poseStack, timeSec, left, inHand);
        poseStack.popPose();
    }
}
