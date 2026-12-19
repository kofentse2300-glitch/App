package com.tacticalarmory.client.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tacticalarmory.injury.ClientInjuryCache;
import com.tacticalarmory.injury.MobInjuryState;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;

public final class MobAnimHelper {
    private MobAnimHelper() {}

    public static void applyBodyRotations(LivingEntity entity, PoseStack ps, float ageInTicks) {
        if (entity.isNoGravity() || entity.isSilent()) return; // Corpse puppet already rotated by RagdollCorpseRenderer
        MobInjuryState st = ClientInjuryCache.get(entity.getId());
        if (st == null || !st.hasAnyInjury()) return;

        if (st.chestWounded) {
            // Completely collapsed flat on ground clutching chest while bleeding out!
            float shiver = (float) Math.sin(ageInTicks * 0.65F) * 2.8F;
            ps.translate(0.0D, 0.16D, 0.0D);
            ps.mulPose(Axis.XP.rotationDegrees(-84.0F + shiver));
            ps.mulPose(Axis.ZP.rotationDegrees(10.0F));
            return;
        }

        if (st.isCrawling()) {
            // Flat prone belly crawl right along the ground!
            float wriggle = (float) Math.sin(ageInTicks * 0.34F) * 9.0F;
            ps.translate(0.0D, 0.16D, -0.15D);
            ps.mulPose(Axis.XP.rotationDegrees(88.0F));
            ps.mulPose(Axis.ZP.rotationDegrees(wriggle));
            return;
        }

        if (st.isLimping()) {
            float side = st.leftLegInjured ? 1.0F : -1.0F;
            float hop = Math.abs((float) Math.sin(ageInTicks * 0.28F));
            // Heavy noticeable dip and sideways lean toward injured leg
            ps.translate(0.0D, -0.14D * hop, 0.0D);
            ps.mulPose(Axis.ZP.rotationDegrees(side * (16.0F + hop * 11.0F)));
            ps.mulPose(Axis.XP.rotationDegrees(8.0F + hop * 9.0F));
        }

        if (st.headSnapTicks > 0) {
            float snap = Math.min(1.0F, st.headSnapTicks / 14.0F);
            ps.mulPose(Axis.XP.rotationDegrees(-28.0F * snap));
        }
    }

    public static void applyHumanoidPose(LivingEntity entity, HumanoidModel<?> model, float ageInTicks) {
        MobInjuryState st = ClientInjuryCache.get(entity.getId());
        if (st == null || !st.hasAnyInjury()) return;

        if (st.headSnapTicks > 0) {
            float k = Math.min(1.0F, st.headSnapTicks / 10.0F);
            model.head.xRot = -1.42F * k;
            model.hat.xRot = model.head.xRot;
        }

        if (st.chestWounded) {
            float shiver = (float) Math.sin(ageInTicks * 1.1F) * 0.08F;
            model.rightArm.xRot = -1.48F + shiver;
            model.rightArm.yRot = -0.68F;
            model.rightArm.zRot = -0.22F;
            model.leftArm.xRot = -1.44F - shiver;
            model.leftArm.yRot = 0.68F;
            model.leftArm.zRot = 0.22F;
            model.rightLeg.xRot = 0.45F;
            model.leftLeg.xRot = 0.68F;
            model.head.xRot = 0.52F + shiver;
            model.hat.xRot = model.head.xRot;
            return;
        }

        if (st.isCrawling()) {
            float pull = (float) Math.sin(ageInTicks * 0.34F) * 0.78F;
            model.rightArm.xRot = -2.62F + pull;
            model.leftArm.xRot = -2.62F - pull;
            model.rightLeg.xRot = 0.14F;
            model.leftLeg.xRot = -0.10F;
            model.head.xRot = -1.28F; // Looking up while dragging forward
            model.hat.xRot = model.head.xRot;
            return;
        }

        if (st.leftLegInjured) {
            model.leftLeg.xRot = 0.62F;
        }
        if (st.rightLegInjured) {
            model.rightLeg.xRot = 0.62F;
        }
        if (st.leftArmInjured) {
            model.leftArm.xRot = 0.32F;
            model.leftArm.zRot = -0.35F;
        }
        if (st.rightArmInjured) {
            model.rightArm.xRot = 0.32F;
            model.rightArm.zRot = 0.35F;
        }
    }
}
