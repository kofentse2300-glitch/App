package com.tacticalarmory.client.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tacticalarmory.injury.ClientInjuryCache;
import com.tacticalarmory.injury.MobInjuryState;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;

public final class MobAnimHelper {
    private MobAnimHelper() {}

    public static void applyBodyRotations(LivingEntity entity, PoseStack poseStack, float ageInTicks) {
        MobInjuryState st = ClientInjuryCache.get(entity.getId());
        if (st == null || !st.hasAnyInjury()) return;

        if (st.chestWounded) {
            // Collapse down onto ground/back clutching chest
            float bleedPulse = (float) Math.sin(ageInTicks * 0.35F) * 2.5F;
            poseStack.translate(0.0D, 0.14D, 0.0D);
            poseStack.mulPose(Axis.XP.rotationDegrees(-78.0F + bleedPulse));
            poseStack.mulPose(Axis.ZP.rotationDegrees(6.0F));
            return;
        }

        if (st.isCrawling()) {
            // Drop horizontal and crawl across ground
            float crawlSway = (float) Math.sin(ageInTicks * 0.28F) * 6.0F;
            poseStack.translate(0.0D, 0.18D, 0.0D);
            poseStack.mulPose(Axis.XP.rotationDegrees(82.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(crawlSway));
            return;
        }

        if (st.isLimping()) {
            float side = st.leftLegInjured ? 1.0F : -1.0F;
            float hop = Math.abs((float) Math.sin(ageInTicks * 0.26F));
            poseStack.translate(0.0D, -0.07D * hop, 0.0D);
            poseStack.mulPose(Axis.ZP.rotationDegrees(side * (9.5F + hop * 7.5F)));
            poseStack.mulPose(Axis.XP.rotationDegrees(4.0F + hop * 6.0F));
        }

        if (st.headSnapTicks > 0) {
            float snap = Math.min(1.0F, st.headSnapTicks / 16.0F);
            // Whole upper torso reels backward on headshot!
            poseStack.mulPose(Axis.XP.rotationDegrees(-18.0F * snap));
        }
    }

    public static void applyHumanoidPose(LivingEntity entity, HumanoidModel<?> model, float ageInTicks) {
        MobInjuryState st = ClientInjuryCache.get(entity.getId());
        if (st == null || !st.hasAnyInjury()) return;

        // Head bend back on headshot
        if (st.headSnapTicks > 0 || (st.headShot && !entity.isAlive())) {
            float k = !entity.isAlive() ? 1.0F : Math.min(1.0F, st.headSnapTicks / 12.0F);
            model.head.xRot = -1.25F * k;
            model.hat.xRot = model.head.xRot;
        }

        if (st.chestWounded) {
            // Clutching chest in agony while bleeding out
            float shiver = (float) Math.sin(ageInTicks * 0.9F) * 0.06F;
            model.rightArm.xRot = -1.35F + shiver;
            model.rightArm.yRot = -0.58F;
            model.rightArm.zRot = -0.18F;
            model.leftArm.xRot = -1.32F - shiver;
            model.leftArm.yRot = 0.58F;
            model.leftArm.zRot = 0.18F;
            model.rightLeg.xRot = 0.35F;
            model.leftLeg.xRot = 0.55F;
            model.head.xRot = 0.45F + shiver;
            model.hat.xRot = model.head.xRot;
            return;
        }

        if (st.isCrawling()) {
            // Arms pull forward rhythmically dragging the body
            float reach = (float) Math.sin(ageInTicks * 0.28F) * 0.65F;
            model.rightArm.xRot = -2.45F + reach;
            model.leftArm.xRot = -2.45F - reach;
            model.rightLeg.xRot = 0.12F;
            model.leftLeg.xRot = -0.08F;
            model.head.xRot = -1.15F; // Look up while prone
            model.hat.xRot = model.head.xRot;
            return;
        }

        if (st.leftLegInjured) {
            model.leftLeg.xRot = Math.min(0.15F, model.leftLeg.xRot * 0.35F + 0.42F);
        }
        if (st.rightLegInjured) {
            model.rightLeg.xRot = Math.min(0.15F, model.rightLeg.xRot * 0.35F + 0.42F);
        }

        if (st.leftArmInjured) {
            model.leftArm.xRot = 0.18F;
            model.leftArm.zRot = -0.22F;
        }
        if (st.rightArmInjured) {
            model.rightArm.xRot = 0.18F;
            model.rightArm.zRot = 0.22F;
        }
    }
}
