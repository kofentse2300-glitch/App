package com.tacticalarmory.client.anim;

public class BodyCamController {
    public float intensity = 1.0F;

    private float camPitchOffset = 0.0F;
    private float camYawOffset = 0.0F;
    private float camRollOffset = 0.0F;
    private float recoilPitch = 0.0F;
    private float recoilYaw = 0.0F;
    private float recoilVelPitch = 0.0F;
    private float landDip = 0.0F;
    private float landVel = 0.0F;
    private float airLift = 0.0F;
    private float strafeRoll = 0.0F;
    private float sprintLean = 0.0F;
    private float fovKick = 0.0F;

    public float getPitchOffset() { return camPitchOffset; }
    public float getYawOffset() { return camYawOffset; }
    public float getRollOffset() { return camRollOffset; }
    public float getFovKick() { return fovKick; }

    public void addRecoil(float pitchDeg, float yawDeg) {
        this.recoilVelPitch += pitchDeg * 14.0F;
        this.recoilPitch = Math.min(12.0F, this.recoilPitch + pitchDeg * 0.72F);
        this.recoilYaw = Math.max(-5.0F, Math.min(5.0F, this.recoilYaw + yawDeg));
        this.fovKick = Math.min(0.05F, this.fovKick + 0.015F);
    }

    public void triggerLanding(float fallDistance) {
        float impact = Math.max(0.35F, Math.min(2.2F, fallDistance * 0.38F));
        this.landVel += impact * 18.0F;
    }

    public void step(float dt, float elapsedSec, float walkAmount, float walkPhase,
                     boolean sprinting, boolean onGround, float verticalVel, float strafeInput) {
        float clampedDt = Math.max(0.001F, Math.min(0.05F, dt));

        // Spring-damper recoil recovery
        recoilVelPitch += (-recoilPitch * 85.0F - recoilVelPitch * 13.0F) * clampedDt;
        recoilPitch = Math.max(-2.0F, Math.min(14.0F, recoilPitch + recoilVelPitch * clampedDt));
        recoilYaw *= (float) Math.pow(0.003, clampedDt);
        fovKick *= (float) Math.pow(0.004, clampedDt);

        // Spring-damper landing thud
        landVel += (-landDip * 70.0F - landVel * 11.5F) * clampedDt;
        landDip = Math.max(-2.5F, Math.min(9.0F, landDip + landVel * clampedDt));

        // Jump lift vs falling weightlessness
        float targetAir = onGround ? 0.0F : Math.max(-3.6F, Math.min(3.2F, -verticalVel * 4.5F));
        airLift += (targetAir - airLift) * Math.min(1.0F, clampedDt * 9.0F);

        // Strafe banking & sprint forward lean
        float targetStrafe = -strafeInput * 3.8F;
        strafeRoll += (targetStrafe - strafeRoll) * Math.min(1.0F, clampedDt * 10.0F);
        float targetLean = sprinting ? 3.2F : 0.0F;
        sprintLean += (targetLean - sprintLean) * Math.min(1.0F, clampedDt * 8.0F);

        // Idle organic dual-sine breathing
        float breathPitch = (float) Math.sin(elapsedSec * 1.35F) * 0.24F + (float) Math.sin(elapsedSec * 0.62F) * 0.14F;
        float breathRoll = (float) Math.sin(elapsedSec * 0.92F) * 0.18F;

        // Footstep-synced body-cam cadence
        float cadenceAmp = sprinting ? 1.55F : 1.0F;
        float stridePitch = (float) Math.abs(Math.cos(walkPhase)) * 0.95F * walkAmount * cadenceAmp;
        float strideRoll = (float) Math.sin(walkPhase) * 1.65F * walkAmount * cadenceAmp;

        camPitchOffset = (breathPitch - stridePitch + sprintLean + airLift + landDip) * intensity - recoilPitch;
        camYawOffset = recoilYaw;
        camRollOffset = (breathRoll + strideRoll + strafeRoll) * intensity + recoilYaw * 0.5F;
    }
}
