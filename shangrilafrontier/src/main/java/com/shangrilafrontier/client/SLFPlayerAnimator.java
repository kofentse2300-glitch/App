package com.shangrilafrontier.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.shangrilafrontier.ShangriLaFrontierMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Full anime-style player animation controller.
 * Drives smooth blended torso lean, articulated limbs (arms/legs/head), crouching coil,
 * jump tuck, anime forward sprint, 4-hit alternating combo slashes, and ability poses
 * in both third-person RPG camera and first-person combat view.
 */
@Mod.EventBusSubscriber(modid = ShangriLaFrontierMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class SLFPlayerAnimator {

    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        AbstractClientPlayer player = (AbstractClientPlayer) event.getEntity();
        float pt = event.getPartialTick();
        float t = SLFClientState.animPhase + pt * 0.22f;
        float walk = SLFClientState.animWalkBlend;
        float sprint = SLFClientState.animSprintBlend;
        float crouch = SLFClientState.animCrouchBlend;
        float air = SLFClientState.animAirBlend;
        float swing = SLFClientState.animSwingProgress;
        float abilityPose = SLFClientState.animAbilityTimer;

        PoseStack ps = event.getPoseStack();
        // Smooth vertical bounce / crouch drop / jump squash-stretch
        float breathe = (float) Math.sin(t * 0.5f) * 0.025f;
        float runBob = Math.abs((float) Math.sin(t * 1.4f)) * 0.09f * walk;
        float crouchDrop = crouch * -0.18f;
        float jumpTuck = air * 0.08f;
        ps.translate(0, breathe + runBob + crouchDrop + jumpTuck, 0);

        // Anime dramatic forward sprint lean & combat twist
        float forwardLean = sprint * 22f + crouch * 12f + air * (player.getDeltaMovement().y > 0 ? -10f : 14f);
        float twist = 0f;
        if (SLFClientState.animAbilityKind == 4 && abilityPose > 0.01f) {
            // C: Vorpal Tempest 360° spinning cyclone!
            twist = (1f - abilityPose) * 1080f;
        } else if (SLFClientState.animAbilityKind == 2 && abilityPose > 0.01f) {
            // G: Twin Moon crossed slash spin
            twist = Mth.sin(abilityPose * (float) Math.PI) * 180f;
        } else if (swing > 0.02f) {
            // Alternating 4-hit combo twist
            float dir = (SLFClientState.animComboHand == 0) ? 1f : -1f;
            twist = swing * 34f * dir;
            forwardLean += swing * 10f;
        }

        ps.mulPose(Axis.XP.rotationDegrees(forwardLean));
        ps.mulPose(Axis.YP.rotationDegrees(twist));

        // Drive actual PlayerModel limbs directly for unmistakable expressive animation!
        PlayerModel<AbstractClientPlayer> m = event.getRenderer().getModel();
        if (sprint > 0.3f && swing < 0.1f && abilityPose < 0.05f) {
            // Iconic anime forward run with swept-back arms
            m.rightArm.xRot = 1.05f * sprint;
            m.leftArm.xRot = 1.05f * sprint;
            m.rightArm.zRot = 0.25f * sprint;
            m.leftArm.zRot = -0.25f * sprint;
            m.rightLeg.xRot = Mth.sin(t * 1.9f) * 0.95f * sprint;
            m.leftLeg.xRot = -Mth.sin(t * 1.9f) * 0.95f * sprint;
        } else if (SLFClientState.animAbilityKind == 3 && abilityPose > 0.05f) {
            // Z: Sky Parry crossed-guard counter stance
            m.rightArm.xRot = -1.35f;
            m.rightArm.yRot = -0.55f;
            m.leftArm.xRot = -1.35f;
            m.leftArm.yRot = 0.55f;
        } else if (swing > 0.05f) {
            // Sweeping combo strike arm pose
            float dir = (SLFClientState.animComboHand == 0) ? 1f : -1f;
            m.rightArm.xRot = -1.6f + (1f - swing) * 2.2f;
            m.rightArm.yRot = dir * (-0.75f + (1f - swing) * 1.5f);
            m.leftArm.xRot = -0.6f + (1f - swing) * 0.8f;
        } else if (air > 0.4f) {
            // Mid-air knee tuck
            m.rightLeg.xRot = -0.55f * air;
            m.leftLeg.xRot = 0.35f * air;
            m.rightArm.zRot = 0.45f * air;
            m.leftArm.zRot = -0.45f * air;
        }
        // Subtle idle head breathing look
        m.head.xRot += breathe * 1.2f;
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        float t = SLFClientState.animPhase + event.getPartialTick() * 0.25f;
        float swing = SLFClientState.animSwingProgress;
        float sprint = SLFClientState.animSprintBlend;
        float crouch = SLFClientState.animCrouchBlend;

        PoseStack ps = event.getPoseStack();
        // Smooth weapon breathing, sprint bob, and sweeping slash recoil in First-Person
        float bobX = (float) Math.cos(t * 0.9f) * 0.025f * (0.3f + SLFClientState.animWalkBlend);
        float bobY = Math.abs((float) Math.sin(t * 0.9f)) * 0.03f * (0.3f + SLFClientState.animWalkBlend);
        ps.translate(bobX, bobY - crouch * 0.08f, -sprint * 0.05f);
        if (swing > 0.01f) {
            float dir = (SLFClientState.animComboHand == 0) ? 1f : -1f;
            ps.translate(-0.14f * swing * dir, 0.08f * swing, -0.18f * swing);
            ps.mulPose(Axis.ZP.rotationDegrees(dir * swing * 28f));
        }
        if (SLFClientState.animAbilityKind == 4 && SLFClientState.animAbilityTimer > 0.05f) {
            ps.mulPose(Axis.YP.rotationDegrees(SLFClientState.animAbilityTimer * 360f));
        }
    }

    private SLFPlayerAnimator() {}
}
