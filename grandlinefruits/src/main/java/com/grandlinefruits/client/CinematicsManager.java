package com.grandlinefruits.client;

import com.grandlinefruits.ability.CameraProfile;
import com.grandlinefruits.ability.GearForm;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

public final class CinematicsManager {
    private static CameraType savedCameraType = null;
    private static GearForm cutsceneForm = GearForm.NO_GEAR;
    private static int cutsceneTicksLeft = 0;
    private static int cutsceneTotalTicks = 1;

    private static CameraProfile activeProfile = CameraProfile.NONE;
    private static int profileTicksLeft = 0;

    private CinematicsManager() {}

    public static void startCutscene(GearForm form) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.options == null) return;
        cutsceneForm = form != null ? form : GearForm.NO_GEAR;
        cutsceneTotalTicks = Math.max(10, cutsceneForm.getCutsceneTicks());
        cutsceneTicksLeft = cutsceneTotalTicks;
        if (savedCameraType == null) {
            savedCameraType = mc.options.getCameraType();
        }
        if (mc.options.getCameraType() == CameraType.FIRST_PERSON) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        }
    }

    public static void startAttackCamera(CameraProfile profile) {
        if (profile == null || profile == CameraProfile.NONE) return;
        activeProfile = profile;
        profileTicksLeft = Math.max(1, profile.getDurationTicks());
    }

    public static void tick() {
        if (cutsceneTicksLeft > 0) {
            cutsceneTicksLeft--;
            if (cutsceneTicksLeft == 0) {
                restoreCamera();
            }
        }
        if (profileTicksLeft > 0) {
            profileTicksLeft--;
            if (profileTicksLeft == 0) {
                activeProfile = CameraProfile.NONE;
            }
        }
    }

    public static void restoreCamera() {
        Minecraft mc = Minecraft.getInstance();
        if (savedCameraType != null && mc != null && mc.options != null) {
            mc.options.setCameraType(savedCameraType);
        }
        savedCameraType = null;
        cutsceneTicksLeft = 0;
        activeProfile = CameraProfile.NONE;
        profileTicksLeft = 0;
    }

    public static boolean isInCutscene() { return cutsceneTicksLeft > 0; }
    public static GearForm getCutsceneForm() { return cutsceneForm; }

    public static float getCutsceneProgress(float partialTick) {
        if (cutsceneTicksLeft <= 0) return 1.0f;
        float denom = (float) Math.max(1, cutsceneTotalTicks);
        return Mth.clamp(1.0f - (cutsceneTicksLeft - partialTick) / denom, 0.0f, 1.0f);
    }

    public static float getYawOffset(float partialTick) {
        if (cutsceneTicksLeft > 0) {
            float p = getCutsceneProgress(partialTick);
            return Mth.sin(p * Mth.PI) * 26.0f;
        }
        if (profileTicksLeft > 0) {
            float p = Mth.clamp((profileTicksLeft - partialTick) / (float) Math.max(1, activeProfile.getDurationTicks()), 0f, 1f);
            if (activeProfile == CameraProfile.CULVERIN_WHIP) {
                return Mth.sin(p * Mth.PI * 2.0f) * 4.5f;
            }
            float shake = activeProfile.getShakeIntensity();
            return (float) (Math.sin((profileTicksLeft - partialTick) * 3.1) * shake * 2.4 * p);
        }
        return 0.0f;
    }

    public static float getPitchOffset(float partialTick) {
        if (cutsceneTicksLeft > 0) {
            float p = getCutsceneProgress(partialTick);
            return -6.0f * Mth.sin(p * Mth.PI);
        }
        if (profileTicksLeft > 0) {
            float p = Mth.clamp((profileTicksLeft - partialTick) / (float) Math.max(1, activeProfile.getDurationTicks()), 0f, 1f);
            return switch (activeProfile) {
                case BAJRANG_SKY -> -14.0f * Mth.sin(p * Mth.PI);
                case OVERHEAD_AXE -> -8.0f * Mth.sin(p * Mth.PI);
                default -> (float) (Math.cos((profileTicksLeft - partialTick) * 3.7) * activeProfile.getShakeIntensity() * 2.0 * p);
            };
        }
        return 0.0f;
    }

    public static float getRollOffset(float partialTick) {
        if (profileTicksLeft > 0) {
            float p = Mth.clamp((profileTicksLeft - partialTick) / (float) Math.max(1, activeProfile.getDurationTicks()), 0f, 1f);
            return (float) (Math.sin((profileTicksLeft - partialTick) * 4.3) * activeProfile.getShakeIntensity() * 1.8 * p);
        }
        return 0.0f;
    }

    public static double getFovDelta(float partialTick) {
        if (cutsceneTicksLeft > 0) {
            float p = getCutsceneProgress(partialTick);
            return -10.0 * Math.sin(p * Math.PI);
        }
        if (profileTicksLeft > 0) {
            float p = Mth.clamp((profileTicksLeft - partialTick) / (float) Math.max(1, activeProfile.getDurationTicks()), 0f, 1f);
            return activeProfile.getFovDelta() * Math.sin(p * Math.PI);
        }
        return 0.0;
    }
}
