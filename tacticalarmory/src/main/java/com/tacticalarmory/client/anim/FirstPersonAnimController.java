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
        this.recoilKickZ = Math.min(0.26F, this.recoilKickZ + 0.085F * kickPower);
        this.recoilPitchDeg = Math.min(18.0F, this.recoilPitchDeg + (isHeavy ? 6.8F : 3.2F) * kickPower);
        this.recoilRollDeg = (float) ((Math.random() - 0.5) * 4.5F * kickPower);
        this.slideBlowback = 1.0F;
        this.muzzleFlash = 1.0F;
    }

    public void triggerLandDip(float strength) {
        this.landDip = Math.min(0.22F, this.landDip + strength);
    }

    public void step(float dt, boolean aiming, boolean sprinting, boolean inspecting,
                     float turnYawVel, float turnPitchVel, float strafeInput) {
        float lerpFast = Math.min(1.0F, dt * 12.0F);
        float lerpMed = Math.min(1.0F, dt * 8.0F);

        adsProgress += ((aiming && !sprinting ? 1.0F : 0.0F) - adsProgress) * lerpFast;
        sprintProgress += ((sprinting && !aiming ? 1.0F : 0.0F) - sprintProgress) * lerpMed;
        inspectProgress += ((inspecting && !aiming ? 1.0F : 0.0F) - inspectProgress) * Math.min(1.0F, dt * 6.0F);

        recoilKickZ *= (float) Math.pow(0.015, dt);
        recoilPitchDeg *= (float) Math.pow(0.02, dt);
        recoilRollDeg *= (float) Math.pow(0.015, dt);
        slideBlowback = Math.max(0.0F, slideBlowback - dt * 9.5F);
        muzzleFlash = Math.max(0.0F, muzzleFlash - dt * 22.0F);
        landDip *= (float) Math.pow(0.01, dt);

        float targetSwayX = Math.max(-0.08F, Math.min(0.08F, -turnYawVel * 0.0022F));
        float targetSwayY = Math.max(-0.06F, Math.min(0.06F, turnPitchVel * 0.0018F));
        swayX += (targetSwayX - swayX) * lerpMed;
        swayY += (targetSwayY - swayY) * lerpMed;

        float targetRoll = Math.max(-7.5F, Math.min(7.5F, strafeInput * 5.2F));
        strafeRollDeg += (targetRoll - strafeRollDeg) * lerpMed;
    }

    public Pose evaluate(float timeSec, float walkAmount, float walkPhase, float reloadProgress, boolean hasOptic) {
        Pose p = new Pose();
        float hipScale = 1.0F - adsProgress * 0.80F;

        // Idle figure-8 breathing
        float breathX = (float) Math.sin(timeSec * 1.15F) * 0.008F * hipScale;
        float breathY = (float) Math.sin(timeSec * 2.30F) * 0.009F * hipScale;
        float breathRoll = (float) Math.sin(timeSec * 1.15F) * 0.7F * hipScale;

        // Walking stride bob (figure-8 realistic weight transfer)
        float bobScale = walkAmount * hipScale * bodyMotionIntensity;
        float walkX = (float) Math.sin(walkPhase) * 0.028F * bobScale;
        float walkY = (float) Math.abs(Math.cos(walkPhase)) * -0.026F * bobScale;
        float walkRoll = (float) Math.sin(walkPhase) * 2.2F * bobScale;

        // Base hipfire vs ADS placement
        float baseX = lerp(0.32F, 0.0F, adsProgress);
        float baseY = lerp(-0.24F, hasOptic ? -0.155F : -0.135F, adsProgress);
        float baseZ = lerp(-0.56F, -0.44F, adsProgress);

        // Sprint tactical cant
        float sprX = -0.14F * sprintProgress;
        float sprY = -0.06F * sprintProgress;
        float sprYaw = 34.0F * sprintProgress;
        float sprPitch = -14.0F * sprintProgress;
        float sprRoll = 14.0F * sprintProgress;

        // Multi-phase reload choreography: cant -> drop mag -> seat mag -> rack bolt/slide -> recover
        float reloadPitch = 0.0F;
        float reloadRoll = 0.0F;
        float reloadYaw = 0.0F;
        float reloadDropY = 0.0F;
        if (reloadProgress > 0.001F && reloadProgress < 0.999F) {
            if (reloadProgress < 0.22F) {
                float k = smooth(reloadProgress / 0.22F);
                reloadRoll = -28.0F * k;
                reloadPitch = 16.0F * k;
                reloadYaw = -12.0F * k;
                reloadDropY = -0.06F * k;
            } else if (reloadProgress < 0.45F) {
                float k = (reloadProgress - 0.22F) / 0.23F;
                reloadRoll = -28.0F;
                reloadPitch = 16.0F + (float) Math.sin(k * Math.PI) * 5.0F;
                reloadYaw = -12.0F;
                reloadDropY = -0.06F;
                p.magDropY = -0.34F * smooth(k);
                p.magTiltDeg = 22.0F * k;
            } else if (reloadProgress < 0.72F) {
                float k = (reloadProgress - 0.45F) / 0.27F;
                reloadRoll = -28.0F + 6.0F * k;
                reloadPitch = 16.0F - 5.0F * (float) Math.sin(k * Math.PI);
                reloadYaw = -12.0F;
                reloadDropY = -0.06F + 0.02F * k;
                p.magDropY = -0.34F * (1.0F - smooth(k));
                p.magTiltDeg = 22.0F * (1.0F - k);
            } else if (reloadProgress < 0.88F) {
                float k = (reloadProgress - 0.72F) / 0.16F;
                float pull = (float) Math.sin(k * Math.PI);
                p.actionPullZ = 0.11F * pull;
                reloadRoll = -22.0F * (1.0F - k * 0.5F);
                reloadPitch = 11.0F - 7.0F * pull;
                reloadYaw = -12.0F * (1.0F - k * 0.5F);
                reloadDropY = -0.04F * (1.0F - k * 0.5F);
            } else {
                float k = smooth((reloadProgress - 0.88F) / 0.12F);
                reloadRoll = -11.0F * (1.0F - k);
                reloadPitch = 11.0F * (1.0F - k);
                reloadYaw = -6.0F * (1.0F - k);
                reloadDropY = -0.02F * (1.0F - k);
            }
        } else {
            p.actionPullZ = slideBlowback * 0.08F;
        }

        // Inspect weapon tilt
        float inspYaw = inspectProgress * -36.0F;
        float inspRoll = inspectProgress * -24.0F;
        float inspX = inspectProgress * -0.09F;

        p.tx = baseX + breathX + walkX + swayX * hipScale + sprX + inspX;
        p.ty = baseY + breathY + walkY + swayY * hipScale + sprY - landDip * 0.45F + reloadDropY;
        p.tz = baseZ + recoilKickZ;

        p.rx = recoilPitchDeg + sprPitch + reloadPitch;
        p.ry = sprYaw + reloadYaw + inspYaw;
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
