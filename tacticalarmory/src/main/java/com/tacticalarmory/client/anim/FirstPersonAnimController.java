package com.tacticalarmory.client.anim;

public class FirstPersonAnimController {
    public float adsProgress = 0.0F;
    public float sprintProgress = 0.0F;
    public float recoilKickZ = 0.0F;
    public float recoilPitchDeg = 0.0F;
    public float recoilRollDeg = 0.0F;
    public float slideBlowback = 0.0F;
    public float swayX = 0.0F;
    public float swayY = 0.0F;
    public float strafeRollDeg = 0.0F;
    public float inspectProgress = 0.0F;
    public float muzzleFlash = 0.0F;
    public float landDip = 0.0F;
    public float bodyMotionIntensity = 1.0F;

    public static class Pose {
        public float tx, ty, tz;
        public float rx, ry, rz;
        public float magDropY;
        public float magTiltDeg;
        public float actionPullZ;
        public float flashScale;
    }

    public void triggerRecoil(float kickPower, boolean isHeavy) {
        this.recoilKickZ = Math.min(0.24F, this.recoilKickZ + 0.075F * kickPower);
        this.recoilPitchDeg = Math.min(16.0F, this.recoilPitchDeg + (isHeavy ? 6.0F : 2.8F) * kickPower);
        this.recoilRollDeg = (float) ((Math.random() - 0.5) * 3.8F * kickPower);
        this.slideBlowback = 1.0F;
        this.muzzleFlash = 1.0F;
    }

    public void triggerLandDip(float strength) {
        this.landDip = Math.min(0.20F, this.landDip + strength);
    }

    public void step(float dt, boolean aiming, boolean sprinting, boolean inspecting,
                     float turnYawVel, float turnPitchVel, float strafeInput) {
        float lerpFast = Math.min(1.0F, dt * 13.0F);
        float lerpMed = Math.min(1.0F, dt * 8.5F);
        adsProgress += ((aiming && !sprinting ? 1.0F : 0.0F) - adsProgress) * lerpFast;
        sprintProgress += ((sprinting && !aiming ? 1.0F : 0.0F) - sprintProgress) * lerpMed;
        inspectProgress += ((inspecting && !aiming ? 1.0F : 0.0F) - inspectProgress) * Math.min(1.0F, dt * 6.0F);

        recoilKickZ *= (float) Math.pow(0.015, dt);
        recoilPitchDeg *= (float) Math.pow(0.02, dt);
        recoilRollDeg *= (float) Math.pow(0.015, dt);
        slideBlowback = Math.max(0.0F, slideBlowback - dt * 9.5F);
        muzzleFlash = Math.max(0.0F, muzzleFlash - dt * 22.0F);
        landDip *= (float) Math.pow(0.01, dt);

        float targetSwayX = Math.max(-0.06F, Math.min(0.06F, -turnYawVel * 0.0018F));
        float targetSwayY = Math.max(-0.05F, Math.min(0.05F, turnPitchVel * 0.0015F));
        swayX += (targetSwayX - swayX) * lerpMed;
        swayY += (targetSwayY - swayY) * lerpMed;

        float targetRoll = Math.max(-6.5F, Math.min(6.5F, strafeInput * 4.5F));
        strafeRollDeg += (targetRoll - strafeRollDeg) * lerpMed;
    }

    /** Backwards-compatible default evaluation used by unit tests. */
    public Pose evaluate(float timeSec, float walkAmount, float walkPhase, float reloadProgress, boolean hasOptic) {
        return evaluateCalibrated(timeSec, walkAmount, walkPhase, reloadProgress,
                0.34F, -0.34F, -0.78F,
                0.0F, hasOptic ? -0.241F : -0.226F, -0.58F);
    }

    /** Exact per-gun calibrated pose aligning each gun's optic/sights straight onto screen center during ADS. */
    public Pose evaluateCalibrated(float timeSec, float walkAmount, float walkPhase, float reloadProgress,
                                   float hipX, float hipY, float hipZ,
                                   float adsX, float adsY, float adsZ) {
        Pose p = new Pose();
        float hipScale = 1.0F - adsProgress * 0.86F;

        float breathX = (float) Math.sin(timeSec * 1.15F) * 0.006F * hipScale;
        float breathY = (float) Math.sin(timeSec * 2.30F) * 0.007F * hipScale;
        float breathRoll = (float) Math.sin(timeSec * 1.15F) * 0.55F * hipScale;

        float bobScale = walkAmount * hipScale * bodyMotionIntensity;
        float walkX = (float) Math.sin(walkPhase) * 0.022F * bobScale;
        float walkY = (float) Math.abs(Math.cos(walkPhase)) * -0.022F * bobScale;
        float walkRoll = (float) Math.sin(walkPhase) * 1.8F * bobScale;

        float baseX = lerp(hipX, adsX, adsProgress);
        float baseY = lerp(hipY, adsY, adsProgress);
        float baseZ = lerp(hipZ, adsZ, adsProgress);

        // Tactical low-ready sprint cant across chest
        float sprX = -0.14F * sprintProgress;
        float sprY = -0.07F * sprintProgress;
        float sprYaw = 30.0F * sprintProgress;
        float sprPitch = -10.0F * sprintProgress;
        float sprRoll = 12.0F * sprintProgress;

        // Slight inward ergonomic hipfire angle so barrel naturally aims toward crosshair
        float baseYaw = lerp(2.0F, 0.0F, adsProgress);
        float basePitch = lerp(-1.2F, 0.0F, adsProgress);

        float reloadPitch = 0.0F;
        float reloadRoll = 0.0F;
        float reloadYaw = 0.0F;
        float reloadDropY = 0.0F;
        if (reloadProgress > 0.001F && reloadProgress < 0.999F) {
            if (reloadProgress < 0.22F) {
                float k = smooth(reloadProgress / 0.22F);
                reloadRoll = -22.0F * k;
                reloadPitch = 14.0F * k;
                reloadYaw = -10.0F * k;
                reloadDropY = -0.05F * k;
            } else if (reloadProgress < 0.45F) {
                float k = (reloadProgress - 0.22F) / 0.23F;
                reloadRoll = -22.0F;
                reloadPitch = 14.0F + (float) Math.sin(k * Math.PI) * 4.0F;
                reloadYaw = -10.0F;
                reloadDropY = -0.05F;
                p.magDropY = -0.32F * smooth(k);
                p.magTiltDeg = 20.0F * k;
            } else if (reloadProgress < 0.72F) {
                float k = (reloadProgress - 0.45F) / 0.27F;
                reloadRoll = -22.0F + 5.0F * k;
                reloadPitch = 14.0F - 4.0F * (float) Math.sin(k * Math.PI);
                reloadYaw = -10.0F;
                reloadDropY = -0.05F + 0.02F * k;
                p.magDropY = -0.32F * (1.0F - smooth(k));
                p.magTiltDeg = 20.0F * (1.0F - k);
            } else if (reloadProgress < 0.88F) {
                float k = (reloadProgress - 0.72F) / 0.16F;
                float pull = (float) Math.sin(k * Math.PI);
                p.actionPullZ = 0.10F * pull;
                reloadRoll = -17.0F * (1.0F - k * 0.5F);
                reloadPitch = 10.0F - 6.0F * pull;
                reloadYaw = -10.0F * (1.0F - k * 0.5F);
                reloadDropY = -0.03F * (1.0F - k * 0.5F);
            } else {
                float k = smooth((reloadProgress - 0.88F) / 0.12F);
                reloadRoll = -8.5F * (1.0F - k);
                reloadPitch = 10.0F * (1.0F - k);
                reloadYaw = -5.0F * (1.0F - k);
                reloadDropY = -0.015F * (1.0F - k);
            }
        } else {
            p.actionPullZ = slideBlowback * 0.08F;
        }

        float inspYaw = inspectProgress * -32.0F;
        float inspRoll = inspectProgress * -20.0F;
        float inspX = inspectProgress * -0.08F;

        p.tx = baseX + breathX + walkX + swayX * hipScale + sprX + inspX;
        p.ty = baseY + breathY + walkY + swayY * hipScale + sprY - landDip * 0.40F + reloadDropY;
        p.tz = baseZ + recoilKickZ * (1.0F - adsProgress * 0.45F);
        p.rx = basePitch + recoilPitchDeg * (1.0F - adsProgress * 0.35F) + sprPitch + reloadPitch;
        p.ry = baseYaw + sprYaw + reloadYaw + inspYaw;
        p.rz = breathRoll + walkRoll + strafeRollDeg * hipScale + recoilRollDeg + sprRoll + reloadRoll + inspRoll;
        p.flashScale = muzzleFlash;
        return p;
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float smooth(float t) {
        float c = Math.max(0.0F, Math.min(1.0F, t));
        return c * c * (3.0F - 2.0F * c);
    }
}
