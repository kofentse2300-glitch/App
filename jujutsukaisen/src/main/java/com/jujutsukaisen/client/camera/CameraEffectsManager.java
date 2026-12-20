package com.jujutsukaisen.client.camera;

import com.jujutsukaisen.network.packet.CameraEffectS2CPacket;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.lang.reflect.Method;

/**
 * Client-side cinematic camera & screen effect manager:
 * - Smooth cubic-eased Domain Expansion camera orbit & close-up framing
 * - Decaying directional screen shake
 * - Dynamic FOV kicks / punches
 * - Hit-stop freeze frame cadence
 * - High-contrast anime Impact Frames (2-4 tick flash)
 * - Sleek letterbox bar interpolation and world darken tint
 */
public final class CameraEffectsManager {
    private static float shakeIntensity = 0.0F;
    private static int shakeTicks = 0;
    private static int shakeDuration = 1;

    private static float fovDelta = 0.0F;
    private static float sprintFovTarget = 0.0F;
    private static float sprintFovCurrent = 0.0F;
    private static int fovTicks = 0;
    private static int fovDuration = 1;

    private static int hitStopTicks = 0;

    private static int impactFrameTicks = 0;
    private static int impactFrameDuration = 1;
    private static int impactFrameColor = 0xFFFF1A2F;

    private static boolean cutsceneActive = false;
    private static int cutsceneId = 0;
    private static int cutsceneTicks = 0;
    private static int cutsceneDuration = 1;
    private static int cutsceneAccentColor = 0xFF3CE0FF;
    private static float cutsceneBaseYaw = 0.0F;

    private static float letterboxAmount = 0.0F;
    private static float worldDarkenAmount = 0.0F;

    private static Method setCameraPosMethod = null;
    private static boolean setCameraPosChecked = false;

    public static void applyPacket(CameraEffectS2CPacket packet) {
        switch (packet.getType()) {
            case SHAKE -> triggerShake(packet.getIntensity(), packet.getDurationTicks());
            case FOV_KICK -> triggerFovKick(packet.getIntensity(), packet.getDurationTicks());
            case HIT_STOP -> triggerHitStop(packet.getDurationTicks());
            case IMPACT_FRAME -> triggerImpactFrame(packet.getDurationTicks(), packet.getAccentColor());
            case CUTSCENE_START -> startCutscene(packet.getCutsceneId(), packet.getDurationTicks(), packet.getAccentColor());
            case CUTSCENE_END -> endCutscene();
        }
    }

    public static void triggerShake(float intensity, int durationTicks) {
        shakeIntensity = Math.max(shakeIntensity, Mth.clamp(intensity, 0.0F, 3.0F));
        shakeDuration = Math.max(1, durationTicks);
        shakeTicks = Math.max(shakeTicks, shakeDuration);
    }

    public static void setSprintFovTarget(float target) {
        sprintFovTarget = Mth.clamp(target, 0.0F, 12.0F);
    }

    public static void triggerFovKick(float delta, int durationTicks) {
        fovDelta = Mth.clamp(delta, -22.0F, 24.0F);
        fovDuration = Math.max(1, durationTicks);
        fovTicks = fovDuration;
    }

    public static void triggerHitStop(int ticks) {
        hitStopTicks = Math.max(hitStopTicks, Math.min(8, ticks));
    }

    public static void triggerImpactFrame(int ticks, int accentColor) {
        impactFrameDuration = Math.max(1, Math.min(6, ticks));
        impactFrameTicks = impactFrameDuration;
        impactFrameColor = accentColor;
    }

    public static void startCutscene(int id, int durationTicks, int accentColor) {
        Minecraft mc = Minecraft.getInstance();
        cutsceneActive = true;
        cutsceneId = id;
        cutsceneTicks = 0;
        cutsceneDuration = Math.max(12, durationTicks);
        cutsceneAccentColor = accentColor;
        cutsceneBaseYaw = mc.player != null ? mc.player.getYRot() : 0.0F;
    }

    public static void endCutscene() {
        cutsceneActive = false;
        cutsceneTicks = 0;
    }

    public static void tick() {
        if (hitStopTicks > 0) {
            hitStopTicks--;
        }
        if (shakeTicks > 0) {
            shakeTicks--;
            if (shakeTicks == 0) {
                shakeIntensity = 0.0F;
            }
        }
        if (fovTicks > 0) {
            fovTicks--;
            if (fovTicks == 0) {
                fovDelta = 0.0F;
        sprintFovTarget = 0.0F;
        sprintFovCurrent = 0.0F;
            }
        }
        if (impactFrameTicks > 0) {
            impactFrameTicks--;
        }
        if (cutsceneActive) {
            cutsceneTicks++;
            if (cutsceneTicks >= cutsceneDuration) {
                endCutscene();
            }
        }

        float targetLetterbox = cutsceneActive ? 1.0F : 0.0F;
        letterboxAmount = Mth.lerp(0.24F, letterboxAmount, targetLetterbox);
        if (letterboxAmount < 0.005F) {
            letterboxAmount = 0.0F;
        }

        sprintFovCurrent = Mth.lerp(0.16F, sprintFovCurrent, sprintFovTarget);
        if (sprintFovCurrent < 0.05F) sprintFovCurrent = 0.0F;

        float targetDarken = cutsceneActive ? 0.42F : 0.0F;
        worldDarkenAmount = Mth.lerp(0.18F, worldDarkenAmount, targetDarken);
        if (worldDarkenAmount < 0.005F) {
            worldDarkenAmount = 0.0F;
        }
    }

    public static void applyCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (mc.level == null || player == null) {
            return;
        }
        float pt = (float) event.getPartialTick();

        // 1. Cinematic Domain Expansion orbit & close-up camera curve
        if (cutsceneActive) {
            float progress = Mth.clamp((cutsceneTicks + pt) / cutsceneDuration, 0.0F, 1.0F);
            float envelope = progress < 0.18F
                    ? easeOutCubic(progress / 0.18F)
                    : (progress > 0.84F ? 1.0F - easeInOutSine((progress - 0.84F) / 0.16F) : 1.0F);

            // Dramatic sweep from front close-up orbiting to side/back heroic angle
            float orbitAngle = cutsceneBaseYaw + Mth.lerp(easeInOutSine(progress), 155.0F, 245.0F);
            float radius = Mth.lerp(envelope, 4.2F, (cutsceneId == 2 ? 3.5F : 2.9F));
            float yOffset = Mth.lerp(easeInOutSine(progress), -0.15F, 0.55F);
            float roll = Mth.sin(progress * Mth.PI) * (cutsceneId == 2 ? -4.5F : 3.5F);

            placeOrbitCamera(mc, player, event, pt, orbitAngle, radius, yOffset, 1.48F, roll);
        }

        // 2. Decaying directional screen shake
        if (shakeTicks > 0 && shakeIntensity > 0.001F) {
            float decay = (float) shakeTicks / shakeDuration;
            float amp = shakeIntensity * decay * decay;
            double time = (mc.level.getGameTime() + pt) * 2.85;
            float yawShake = (float) (Math.sin(time * 3.1) * amp * 2.6);
            float pitchShake = (float) (Math.cos(time * 3.9 + 1.2) * amp * 2.2);
            float rollShake = (float) (Math.sin(time * 4.4 + 0.5) * amp * 1.9);

            event.setYaw(event.getYaw() + yawShake);
            event.setPitch(event.getPitch() + pitchShake);
            event.setRoll(event.getRoll() + rollShake);
        }
    }

    public static void applyFov(ViewportEvent.ComputeFov event) {
        float pt = (float) event.getPartialTick();
        double fov = event.getFOV();

        if (cutsceneActive) {
            float p = Mth.clamp((cutsceneTicks + pt) / cutsceneDuration, 0.0F, 1.0F);
            float curve = p < 0.65F
                    ? -11.0F * Mth.sin((p / 0.65F) * Mth.PI)
                    : 13.0F * Mth.sin(((p - 0.65F) / 0.35F) * Mth.PI);
            fov += curve;
        }

        if (fovTicks > 0 && Math.abs(fovDelta) > 0.01F) {
            float t = Mth.clamp(1.0F - (fovTicks - pt) / fovDuration, 0.0F, 1.0F);
            fov += fovDelta * Mth.sin(t * Mth.PI);
        }

        fov += sprintFovCurrent;
        event.setFOV(fov);
    }

    private static void placeOrbitCamera(Minecraft mc, LocalPlayer player, ViewportEvent.ComputeCameraAngles event,
                                         float pt, float worldDeg, float radius, float yOff, float targetY, float roll) {
        double px = Mth.lerp(pt, player.xo, player.getX());
        double py = Mth.lerp(pt, player.yo, player.getY());
        double pz = Mth.lerp(pt, player.zo, player.getZ());
        Vec3 target = new Vec3(px, py + targetY, pz);
        double rad = Math.toRadians(worldDeg);
        Vec3 desired = new Vec3(
                target.x - Math.sin(rad) * radius,
                target.y + yOff,
                target.z + Math.cos(rad) * radius
        );
        BlockHitResult clip = mc.level.clip(new ClipContext(
                target, desired, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
        Vec3 camPos = clip.getType() == HitResult.Type.BLOCK
                ? target.lerp(clip.getLocation(), 0.85)
                : desired;

        if (invokeSetCameraPosition(event.getCamera(), camPos.x, camPos.y, camPos.z)) {
            double dx = target.x - camPos.x;
            double dy = target.y - camPos.y;
            double dz = target.z - camPos.z;
            double horiz = Math.sqrt(dx * dx + dz * dz);
            float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            float pitch = (float) Math.toDegrees(-Math.atan2(dy, Math.max(0.001, horiz)));
            event.setYaw(yaw);
            event.setPitch(Mth.clamp(pitch, -68.0F, 68.0F));
            event.setRoll(roll);
        }
    }

    private static boolean invokeSetCameraPosition(Camera camera, double x, double y, double z) {
        if (!setCameraPosChecked) {
            setCameraPosChecked = true;
            try {
                setCameraPosMethod = ObfuscationReflectionHelper.findMethod(
                        Camera.class, "m_90584_", double.class, double.class, double.class);
            } catch (Throwable ignored) {
                try {
                    Method m = Camera.class.getDeclaredMethod("setPosition", double.class, double.class, double.class);
                    m.setAccessible(true);
                    setCameraPosMethod = m;
                } catch (Throwable ignored2) {
                    setCameraPosMethod = null;
                }
            }
        }
        if (setCameraPosMethod == null) {
            return false;
        }
        try {
            setCameraPosMethod.invoke(camera, x, y, z);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isHitStopActive() {
        return hitStopTicks > 0;
    }

    public static boolean isCutsceneActive() {
        return cutsceneActive;
    }

    public static float getLetterboxAmount() {
        return letterboxAmount;
    }

    public static float getWorldDarkenAmount() {
        return worldDarkenAmount;
    }

    public static int getCutsceneAccentColor() {
        return cutsceneAccentColor;
    }

    public static int getImpactFrameTicks() {
        return impactFrameTicks;
    }

    public static int getImpactFrameDuration() {
        return impactFrameDuration;
    }

    public static int getImpactFrameColor() {
        return impactFrameColor;
    }

    public static void clear() {
        shakeIntensity = 0.0F;
        shakeTicks = 0;
        fovDelta = 0.0F;
        sprintFovTarget = 0.0F;
        sprintFovCurrent = 0.0F;
        fovTicks = 0;
        hitStopTicks = 0;
        impactFrameTicks = 0;
        cutsceneActive = false;
        cutsceneTicks = 0;
        letterboxAmount = 0.0F;
        worldDarkenAmount = 0.0F;
    }

    private static float easeOutCubic(float t) {
        float inv = 1.0F - Mth.clamp(t, 0.0F, 1.0F);
        return 1.0F - inv * inv * inv;
    }

    private static float easeInOutSine(float t) {
        return (float) (-(Math.cos(Math.PI * Mth.clamp(t, 0.0F, 1.0F)) - 1.0) * 0.5);
    }

    private CameraEffectsManager() {}
}
