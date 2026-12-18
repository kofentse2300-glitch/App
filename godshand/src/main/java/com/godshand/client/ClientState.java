package com.godshand.client;

import com.godshand.client.cutscene.SpaceCutsceneRenderer;
import net.minecraft.util.Mth;

public final class ClientState {
    private static int asteroidCdTicks = 0;
    private static int asteroidCdMax = 220;
    private static int bloodCdTicks = 0;
    private static int bloodCdMax = 180;

    private static float cutsceneElapsed = -1.0f;
    private static long cutsceneSeed = 0L;

    private static float asteroidAnimTicks = -1.0f;
    private static final float ASTEROID_ANIM_DURATION = 96.0f;

    private static float bloodAnimTicks = -1.0f;
    private static final float BLOOD_ANIM_DURATION = 78.0f;

    private ClientState() {}

    public static void setCooldown(int abilityId, int ticks) {
        if (abilityId == 0) {
            asteroidCdTicks = ticks;
            asteroidCdMax = Math.max(1, ticks);
        } else {
            bloodCdTicks = ticks;
            bloodCdMax = Math.max(1, ticks);
        }
    }

    public static float getAsteroidCooldownRatio() {
        return Mth.clamp((float) asteroidCdTicks / Math.max(1, asteroidCdMax), 0.0f, 1.0f);
    }

    public static float getBloodCooldownRatio() {
        return Mth.clamp((float) bloodCdTicks / Math.max(1, bloodCdMax), 0.0f, 1.0f);
    }

    public static void startAsteroidCutscene(long seed) {
        cutsceneElapsed = 0.0f;
        cutsceneSeed = seed;
        asteroidAnimTicks = 0.0f;
    }

    public static void startBloodAnim() {
        bloodAnimTicks = 0.0f;
    }

    public static boolean isCutsceneActive() {
        return cutsceneElapsed >= SpaceCutsceneRenderer.START_TICK
                && cutsceneElapsed <= SpaceCutsceneRenderer.END_TICK;
    }

    public static float getCutsceneElapsed() {
        return cutsceneElapsed;
    }

    public static long getCutsceneSeed() {
        return cutsceneSeed;
    }

    public static float getAsteroidAnimWeight() {
        if (asteroidAnimTicks < 0.0f || asteroidAnimTicks > ASTEROID_ANIM_DURATION) return 0.0f;
        float t = asteroidAnimTicks / ASTEROID_ANIM_DURATION;
        if (t < 0.1f) return t / 0.1f;
        if (t > 0.85f) return (1.0f - t) / 0.15f;
        return 1.0f;
    }

    public static float getAsteroidAnimPhase() {
        if (asteroidAnimTicks < 0.0f) return 0.0f;
        return Mth.clamp(asteroidAnimTicks / ASTEROID_ANIM_DURATION, 0.0f, 1.0f);
    }

    public static float getBloodAnimWeight() {
        if (bloodAnimTicks < 0.0f || bloodAnimTicks > BLOOD_ANIM_DURATION) return 0.0f;
        float t = bloodAnimTicks / BLOOD_ANIM_DURATION;
        if (t < 0.1f) return t / 0.1f;
        if (t > 0.85f) return (1.0f - t) / 0.15f;
        return 1.0f;
    }

    public static float getBloodAnimPhase() {
        if (bloodAnimTicks < 0.0f) return 0.0f;
        return Mth.clamp(bloodAnimTicks / BLOOD_ANIM_DURATION, 0.0f, 1.0f);
    }

    public static void tick(float dtTicks) {
        if (asteroidCdTicks > 0) asteroidCdTicks = Math.max(0, asteroidCdTicks - 1);
        if (bloodCdTicks > 0) bloodCdTicks = Math.max(0, bloodCdTicks - 1);

        if (cutsceneElapsed >= 0.0f) {
            cutsceneElapsed += dtTicks;
            if (cutsceneElapsed > SpaceCutsceneRenderer.END_TICK + 2.0f) {
                cutsceneElapsed = -1.0f;
            }
        }
        if (asteroidAnimTicks >= 0.0f) {
            asteroidAnimTicks += dtTicks;
            if (asteroidAnimTicks > ASTEROID_ANIM_DURATION) asteroidAnimTicks = -1.0f;
        }
        if (bloodAnimTicks >= 0.0f) {
            bloodAnimTicks += dtTicks;
            if (bloodAnimTicks > BLOOD_ANIM_DURATION) bloodAnimTicks = -1.0f;
        }
    }

    public static void reset() {
        asteroidCdTicks = 0;
        bloodCdTicks = 0;
        cutsceneElapsed = -1.0f;
        asteroidAnimTicks = -1.0f;
        bloodAnimTicks = -1.0f;
    }
}
