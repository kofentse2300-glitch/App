package com.wingmod.client;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;

/** Player model with glide and parkour poses layered on top of the vanilla animation. */
public class GliderPlayerModel extends PlayerModel<AbstractClientPlayer> {

    public GliderPlayerModel(ModelPart root, boolean slim) {
        super(root, slim);
    }

    private static void pose(ModelPart part, float b, float x, float y, float z) {
        part.xRot = Mth.lerp(b, part.xRot, x);
        part.yRot = Mth.lerp(b, part.yRot, y);
        part.zRot = Mth.lerp(b, part.zRot, z);
    }

    @Override
    public void setupAnim(AbstractClientPlayer e, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        super.setupAnim(e, limbSwing, limbSwingAmount, age, headYaw, headPitch);
        if (age <= 0.0F) return; // first person hand render
        PlayerFx fx = FxTracker.get(e.getUUID());
        if (fx == null) return;
        float pt = Mth.clamp(age - e.tickCount, 0f, 1f);
        float gb = fx.glideBlendAt(pt);
        float pb = fx.blendAt(pt);
        if (gb < 0.01f && pb < 0.01f) return;

        if (gb >= 0.01f) glidePose(e, fx, pt, gb);
        if (pb >= 0.01f) parkourPose(e, fx, pt, pb, age);

        this.hat.copyFrom(this.head);
        this.leftPants.copyFrom(this.leftLeg);
        this.rightPants.copyFrom(this.rightLeg);
        this.leftSleeve.copyFrom(this.leftArm);
        this.rightSleeve.copyFrom(this.rightArm);
        this.jacket.copyFrom(this.body);
    }

    private void glidePose(AbstractClientPlayer e, PlayerFx fx, float pt, float b) {
        float phi = WingModel.shoulderRaise(fx, pt);
        float arm = (float) (Math.PI / 2.0) - 0.15f;
        // arms spread sideways like the wing roots; flap raises them toward the back (world up while prone)
        pose(this.rightArm, b, 0f, phi * 0.8f, arm);
        pose(this.leftArm, b, 0f, -phi * 0.8f, -arm);
        pose(this.rightLeg, b, 0.10f - phi * 0.25f, 0f, 0.05f);
        pose(this.leftLeg, b, 0.10f - phi * 0.25f, 0f, -0.05f);
        // head: look along the real view direction relative to the tilted body
        float lookPitch = -e.getViewXRot(pt);
        float tau = (float) (Math.PI / 2.0) - fx.renderElev;
        float headX = -(float) (Math.toRadians(lookPitch) + tau);
        float headYawW = Mth.rotLerp(pt, e.yHeadRotO, e.yHeadRot);
        float rel = Mth.wrapDegrees(headYawW - fx.renderYaw);
        float headY = Mth.clamp((float) Math.toRadians(rel), -1.0f, 1.0f);
        this.head.xRot = Mth.lerp(b, this.head.xRot, Mth.clamp(headX, -2.2f, 0.6f));
        this.head.yRot = Mth.lerp(b, this.head.yRot, headY);
        this.head.zRot = 0f;
    }

    private void parkourPose(AbstractClientPlayer e, PlayerFx fx, float pt, float b, float age) {
        float ph = fx.phaseAt(pt);
        float t = fx.progressAt(pt);
        float sw = (float) Math.sin(age * 0.08f);
        // keep the head from twisting past the wall
        this.head.yRot = Mth.clamp(this.head.yRot, -1.0f, 1.0f);
        switch (fx.parkour) {
            case Pk.CLIMB -> {
                pose(this.rightArm, b, -2.5f + (float) Math.sin(ph) * 0.45f, 0f, 0.25f);
                pose(this.leftArm, b, -2.5f + (float) Math.sin(ph + Math.PI) * 0.45f, 0f, -0.25f);
                pose(this.rightLeg, b, -0.6f + (float) Math.sin(ph + Math.PI) * 0.55f, 0f, 0.05f);
                pose(this.leftLeg, b, -0.6f + (float) Math.sin(ph) * 0.55f, 0f, -0.05f);
                this.head.xRot = Mth.lerp(b, this.head.xRot, -0.35f);
            }
            case Pk.HANG -> {
                pose(this.rightArm, b, -3.0f, 0f, 0.28f);
                pose(this.leftArm, b, -3.0f, 0f, -0.28f);
                pose(this.rightLeg, b, 0.12f + sw * 0.08f, 0f, 0.06f);
                pose(this.leftLeg, b, 0.12f - sw * 0.08f, 0f, -0.06f);
                this.head.xRot = Mth.lerp(b, this.head.xRot, -0.5f);
            }
            case Pk.SHIMMY -> {
                float a = (float) Math.sin(ph);
                pose(this.rightArm, b, -3.05f + Math.max(0f, a) * 0.12f, 0f, 0.25f + a * 0.2f);
                pose(this.leftArm, b, -3.05f + Math.max(0f, -a) * 0.12f, 0f, -0.25f + a * 0.2f);
                pose(this.rightLeg, b, 0.10f, 0f, 0.10f + a * 0.12f);
                pose(this.leftLeg, b, 0.10f, 0f, -0.10f + a * 0.12f);
                this.head.xRot = Mth.lerp(b, this.head.xRot, -0.45f);
            }
            case Pk.MANTLE -> {
                float push = Pk.smooth(t / 0.55f);
                float arms = Mth.lerp(push, -3.0f, -0.7f);
                pose(this.rightArm, b, arms, 0f, 0.2f);
                pose(this.leftArm, b, arms, 0f, -0.2f);
                float knee = (float) Math.sin(Math.PI * Mth.clamp((t - 0.25f) / 0.6f, 0f, 1f));
                pose(this.rightLeg, b, -1.5f * knee, 0f, 0.05f);
                pose(this.leftLeg, b, 0.15f, 0f, -0.05f);
            }
            case Pk.VAULT -> {
                float tuck = (float) Math.sin(Math.PI * t);
                pose(this.rightArm, b, -1.25f, 0f, 0.15f);
                pose(this.leftArm, b, -1.25f, 0f, -0.15f);
                pose(this.rightLeg, b, -1.35f * tuck, 0f, 0.05f);
                pose(this.leftLeg, b, -0.5f * tuck + 0.1f, 0f, -0.05f);
            }
            case Pk.LEAP -> {
                pose(this.rightArm, b, -2.2f, 0f, 0.5f);
                pose(this.leftArm, b, -2.0f, 0f, -0.5f);
                pose(this.rightLeg, b, -0.8f, 0f, 0.05f);
                pose(this.leftLeg, b, 0.4f, 0f, -0.05f);
            }
            default -> {
            }
        }
    }
}
