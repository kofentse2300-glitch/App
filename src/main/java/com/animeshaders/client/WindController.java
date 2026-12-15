package com.animeshaders.client;

import com.animeshaders.AnimeConfig;
import com.mojang.blaze3d.shaders.Uniform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.multiplayer.ClientLevel;

/** Computes the global, slowly meandering wind and pushes it into the terrain shaders. */
public final class WindController {
    /** World-space unit direction. */
    public static float dirX = 1f, dirZ = 0f;
    public static float strength = 1f;
    /** Seconds of world time. */
    public static double seconds = 0;
    /** Radians, wraps at 20*PI so the shader waves stay seamless. */
    public static float timeRad = 0f;

    private WindController() {}

    public static void update(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return;
        double t = (level.getGameTime() + partialTick) / 20.0;
        seconds = t;
        double base = Math.toRadians(AnimeConfig.WIND_DIRECTION_DEGREES.get());
        double ang = base + 0.9 * Math.sin(t * 0.031) + 0.35 * Math.sin(t * 0.11 + 1.3);
        dirX = (float) Math.cos(ang);
        dirZ = (float) Math.sin(ang);
        double gust = 0.5 + 0.5 * Math.sin(t * 0.23 + 1.7 * Math.sin(t * 0.07));
        float rain = level.getRainLevel(partialTick);
        strength = (float) (AnimeConfig.WIND_STRENGTH.get() * (0.65 + 0.35 * gust) * (1.0 + 0.5 * rain));
        timeRad = (float) (t % (20.0 * Math.PI));
    }

    /** Push the wind into the cutout terrain shaders (vertex-sway). */
    public static void applyToTerrainShaders() {
        float s = (AnimeConfig.ENABLED.get() && AnimeConfig.WORLD_WIND.get()) ? strength : 0f;
        set(GameRenderer.getRendertypeCutoutShader(), s);
        set(GameRenderer.getRendertypeCutoutMippedShader(), s);
        // water only needs "enabled" (z > 0) and the time
        float water = (AnimeConfig.ENABLED.get() && AnimeConfig.ANIME_WATER.get()) ? Math.max(strength, 0.01f) : 0f;
        set(GameRenderer.getRendertypeTranslucentShader(), water);
    }

    private static void set(ShaderInstance shader, float s) {
        if (shader == null) return;
        Uniform u = shader.getUniform("AnimeWind");
        if (u != null) u.set(dirX, dirZ, s, timeRad);
    }

    /** Wind direction in screen space (x = right, y = up) for the post shader. */
    public static float[] screenDirection() {
        Minecraft mc = Minecraft.getInstance();
        double yaw = Math.toRadians(mc.gameRenderer.getMainCamera().getYRot());
        double rx = -Math.cos(yaw);
        double rz = -Math.sin(yaw);
        float x = (float) (dirX * rx + dirZ * rz);
        float sign = x >= 0 ? 1f : -1f;
        x = sign * Math.max(Math.abs(x), 0.3f);
        return new float[] { x, 0.16f };
    }
}
