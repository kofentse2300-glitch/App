package com.abyssalvoyage.client.shader;

import com.abyssalvoyage.client.ClientWeatherState;
import com.abyssalvoyage.core.IslandGeneratorMath;
import com.abyssalvoyage.core.OceanWeatherEngine;
import com.abyssalvoyage.core.ShipPhysicsEngine;
import com.abyssalvoyage.entity.CustomShipEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Unmistakable, normal-shaded rolling 3D ocean waves + white seafoam crests + breeze ribbons
 * + tsunami walls. Fast zero-allocation precomputed grid tuned for Zalith Launcher 2 (Mali-G51/gl4es).
 */
public final class OceanSurfaceRenderer {
    private static final int MAX_DIM = 32;
    private static final float[] HEIGHTS = new float[(MAX_DIM + 1) * (MAX_DIM + 1)];
    private static final float[] RCOL = new float[(MAX_DIM + 1) * (MAX_DIM + 1)];
    private static final float[] GCOL = new float[(MAX_DIM + 1) * (MAX_DIM + 1)];
    private static final float[] BCOL = new float[(MAX_DIM + 1) * (MAX_DIM + 1)];
    private static final float[] ACOL = new float[(MAX_DIM + 1) * (MAX_DIM + 1)];
    private static final boolean[] DRY = new boolean[(MAX_DIM + 1) * (MAX_DIM + 1)];

    private OceanSurfaceRenderer() {}

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        if (mc.level.dimensionType().hasCeiling()) return;

        Vec3 cam = event.getCamera().getPosition();
        if (cam.y < 10.0 || cam.y > 220.0) return;

        boolean mobile = AbyssalVoyageShaderLoader.isMobileOrGl4es();
        int radius = mobile ? 12 : 16;          // 24x24 on Mali-G51, 32x32 on PC
        float cell = mobile ? 4.0f : 3.5f;      // ~96x96 to 112x112 block rolling sea around player
        int size = radius * 2;
        int stride = size + 1;

        OceanWeatherEngine.WeatherState weather = ClientWeatherState.get();
        double timeTicks = mc.level.getGameTime() + event.getPartialTick();
        boolean tsunamiLive = weather.isTsunamiLive(timeTicks);
        float snapX = (float) (Math.floor(cam.x / cell) * cell);
        float snapZ = (float) (Math.floor(cam.z / cell) * cell);

        float sunElev = (float) Math.cos(mc.level.getTimeOfDay(event.getPartialTick()) * Math.PI * 2.0);
        float daylight = Math.max(0.32f, Math.min(1.0f, sunElev * 0.65f + 0.62f));

        // 1. Precompute grid ONCE per frame with directional sunlight shading from wave slope!
        for (int gz = 0; gz <= size; gz++) {
            float wz = snapZ + (gz - radius) * cell;
            for (int gx = 0; gx <= size; gx++) {
                float wx = snapX + (gx - radius) * cell;
                int idx = gz * stride + gx;

                double rawY = OceanWeatherEngine.sampleWaveHeight(wx, wz, timeTicks, weather);
                double rel = rawY - OceanWeatherEngine.SEA_LEVEL;
                // The shared height function already carries the wave relief, so the drawn sea is exactly the water ships ride.
                float visualY = (float) (OceanWeatherEngine.SEA_LEVEL + 0.42 + rel);
                HEIGHTS[idx] = visualY;
                DRY[idx] = !tsunamiLive && IslandGeneratorMath.surfaceHeightAt((int) Math.floor(wx), (int) Math.floor(wz)) >= IslandGeneratorMath.SEA_LEVEL + 1;

                // Surface normal from analytic finite difference for crisp sunlit crests vs dark wave troughs!
                double[] slope = OceanWeatherEngine.sampleWaveSlope(wx, wz, timeTicks, weather);
                float nx = (float) (-slope[0] * 1.1);
                float ny = 1.0f;
                float nz = (float) (-slope[1] * 1.1);
                float invLen = (float) (1.0 / Math.sqrt(nx * nx + ny * ny + nz * nz));
                nx *= invLen; ny *= invLen; nz *= invLen;
                float sunDot = clamp01(nx * 0.45f + ny * 0.78f + nz * -0.35f);
                float spec = (float) Math.pow(Math.max(0.0, nx * 0.35 + ny * 0.88 - nz * 0.3), 10.0) * 0.65f;

                float distNorm = (float) Math.min(1.0, Math.hypot(wx - cam.x, wz - cam.z) / (radius * cell));
                float crest = clamp01((float) ((rel - 0.30) * 0.55));
                if (tsunamiLive && rel > 1.8) crest = Math.min(1.0f, crest + 0.55f);
                // Steep faces break into white water, more so in strong wind.
                float steep = (float) Math.hypot(slope[0], slope[1]);
                float breaking = clamp01((steep - 0.30f) * 2.4f) * clamp01((float) weather.windStrength * 0.95f);

                // Vibrant sapphire trough -> sunlit tropical teal
                float baseR = lerp(0.02f, 0.08f, sunDot) * daylight + spec;
                float baseG = lerp(0.22f, 0.64f, sunDot) * daylight + spec;
                float baseB = lerp(0.48f, 0.90f, sunDot) * daylight + spec;

                // Fresnel: at grazing angles the sea mirrors the pale sky instead of showing its depth.
                float vx = (float) (cam.x - wx);
                float vy = (float) (cam.y - visualY);
                float vz = (float) (cam.z - wz);
                float vInv = (float) (1.0 / Math.sqrt(vx * vx + vy * vy + vz * vz + 1.0e-4f));
                float nDotV = clamp01(nx * vx * vInv + ny * vy * vInv + nz * vz * vInv);
                float fres = (float) Math.pow(1.0f - nDotV, 4.0) * 0.42f;
                baseR = lerp(baseR, 0.62f * daylight, fres);
                baseG = lerp(baseG, 0.80f * daylight, fres);
                baseB = lerp(baseB, 0.97f * daylight, fres);

                // Sparkling white-cyan crest foam plus breaking-wave whitewater
                float foamMix = Math.max(crest * crest * 0.95f, breaking * 0.70f);
                float r = lerp(baseR, 0.94f * daylight, foamMix);
                float g = lerp(baseG, 0.98f * daylight, foamMix);
                float b = lerp(baseB, 1.00f * daylight, foamMix);

                // Horizon sky fade
                float edgeFade = clamp01((1.0f - distNorm) * 2.4f);
                RCOL[idx] = clamp01(r);
                GCOL[idx] = clamp01(g);
                BCOL[idx] = clamp01(b);
                ACOL[idx] = clamp01((0.76f + crest * 0.22f) * edgeFade);
            }
        }

        // 2. Render opaque-looking sunlit wave surface with clean GL state reset (critical on gl4es!)
        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);

        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();

        boolean useCustom = AbyssalVoyageShaderLoader.shouldUseCustomShader();
        if (useCustom) {
            ShaderInstance custom = AbyssalVoyageShaderLoader.getOceanShader();
            RenderSystem.setShader(() -> custom);
            if (custom.getUniform("AbyssalVoyageTime") != null) custom.getUniform("AbyssalVoyageTime").set((float) (timeTicks * 0.05));
            if (custom.getUniform("WindStrength") != null) custom.getUniform("WindStrength").set((float) weather.windStrength);
            if (custom.getUniform("TsunamiAlert") != null) custom.getUniform("TsunamiAlert").set(tsunamiLive ? 1.0f : 0.0f);
        } else {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
        }

        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, useCustom ? DefaultVertexFormat.POSITION_COLOR_TEX : DefaultVertexFormat.POSITION_COLOR);
        var mat = ps.last().pose();

        for (int gz = 0; gz < size; gz++) {
            float z0 = snapZ + (gz - radius) * cell;
            float z1 = z0 + cell;
            for (int gx = 0; gx < size; gx++) {
                float x0 = snapX + (gx - radius) * cell;
                float x1 = x0 + cell;
                int i00 = gz * stride + gx;
                int i10 = i00 + 1;
                int i01 = i00 + stride;
                int i11 = i01 + 1;
                if (DRY[i00] && DRY[i10] && DRY[i01] && DRY[i11]) continue;

                if (useCustom) {
                    buf.vertex(mat, x0, HEIGHTS[i00], z0).color(RCOL[i00], GCOL[i00], BCOL[i00], ACOL[i00]).uv(0f, 0f).endVertex();
                    buf.vertex(mat, x1, HEIGHTS[i10], z0).color(RCOL[i10], GCOL[i10], BCOL[i10], ACOL[i10]).uv(1f, 0f).endVertex();
                    buf.vertex(mat, x1, HEIGHTS[i11], z1).color(RCOL[i11], GCOL[i11], BCOL[i11], ACOL[i11]).uv(1f, 1f).endVertex();
                    buf.vertex(mat, x0, HEIGHTS[i01], z1).color(RCOL[i01], GCOL[i01], BCOL[i01], ACOL[i01]).uv(0f, 1f).endVertex();
                } else {
                    buf.vertex(mat, x0, HEIGHTS[i00], z0).color(RCOL[i00], GCOL[i00], BCOL[i00], ACOL[i00]).endVertex();
                    buf.vertex(mat, x1, HEIGHTS[i10], z0).color(RCOL[i10], GCOL[i10], BCOL[i10], ACOL[i10]).endVertex();
                    buf.vertex(mat, x1, HEIGHTS[i11], z1).color(RCOL[i11], GCOL[i11], BCOL[i11], ACOL[i11]).endVertex();
                    buf.vertex(mat, x0, HEIGHTS[i01], z1).color(RCOL[i01], GCOL[i01], BCOL[i01], ACOL[i01]).endVertex();
                }
            }
        }
        tess.end();

        // 3. Foam rings and trailing wakes around every ship, then flowing white breeze wind streaks!
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        renderShipFoam(mc, tess, buf, mat, cam, weather, timeTicks, event.getPartialTick());
        double wx = weather.windDirX();
        double wz = weather.windDirZ();
        double rx = -wz, rz = wx;
        float speed = (float) (timeTicks * (0.34 + weather.windStrength * 0.25));
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int streaks = mobile ? 10 : 18;
        for (int s = 0; s < streaks; s++) {
            float hashA = ((s * 37) % 100) / 100.0f - 0.5f;
            float hashB = ((s * 73) % 100) / 100.0f - 0.5f;
            double travel = ((speed + s * 7.3) % 52.0) - 26.0;
            double baseX = snapX + wx * travel + rx * (hashA * 48.0);
            double baseZ = snapZ + wz * travel + rz * (hashA * 48.0);
            float baseY = (float) (OceanWeatherEngine.SEA_LEVEL + 2.4 + (hashB + 0.5) * 4.0);
            double len = 4.0 + weather.windStrength * 4.2;
            float thick = 0.11f;
            float alpha = (float) Math.min(0.55, 0.20 + weather.windStrength * 0.22);

            buf.vertex(mat, (float) (baseX - rx * thick), baseY, (float) (baseZ - rz * thick)).color(0.90f, 0.98f, 1.0f, alpha).endVertex();
            buf.vertex(mat, (float) (baseX + rx * thick), baseY, (float) (baseZ + rz * thick)).color(0.90f, 0.98f, 1.0f, alpha).endVertex();
            buf.vertex(mat, (float) (baseX + wx * len + rx * thick), baseY, (float) (baseZ + wz * len + rz * thick)).color(0.90f, 0.98f, 1.0f, 0.0f).endVertex();
            buf.vertex(mat, (float) (baseX + wx * len - rx * thick), baseY, (float) (baseZ + wz * len - rz * thick)).color(0.90f, 0.98f, 1.0f, 0.0f).endVertex();
        }
        tess.end();

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        ps.popPose();
    }

    private static float foamY(double x, double z, double timeTicks, OceanWeatherEngine.WeatherState weather) {
        return (float) (OceanWeatherEngine.sampleWaveHeight(x, z, timeTicks, weather) + 0.42 + 0.05);
    }

    /**
     * White water hugging each hull and a V-shaped wake trailing behind moving ships. Every vertex samples the
     * same wave height the physics uses, so the foam lies on the sea instead of floating or sinking.
     */
    private static void renderShipFoam(Minecraft mc, Tesselator tess, BufferBuilder buf, Matrix4f mat, Vec3 cam,
                                       OceanWeatherEngine.WeatherState weather, double timeTicks, float partial) {
        List<CustomShipEntity> ships = new ArrayList<>(4);
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof CustomShipEntity ship && ship.distanceToSqr(cam.x, cam.y, cam.z) < 100.0 * 100.0) {
                ships.add(ship);
            }
        }
        if (ships.isEmpty()) return;

        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (CustomShipEntity ship : ships) {
            ShipPhysicsEngine.HullStats hs = ship.getBlueprint().getStats();
            double px = Mth.lerp(partial, ship.xo, ship.getX());
            double pz = Mth.lerp(partial, ship.zo, ship.getZ());
            double yaw = Math.toRadians(Mth.rotLerp(partial, ship.yRotO, ship.getYRot()));
            double fx = -Math.sin(yaw), fz = Math.cos(yaw);
            double rx = Math.cos(yaw), rz = Math.sin(yaw);
            double speed = Math.hypot(ship.getX() - ship.xo, ship.getZ() - ship.zo);
            float sf = (float) Math.min(1.0, speed / 0.30);
            float chop = (float) Math.min(1.0, 0.55 + weather.windStrength * 0.30);

            double x0 = hs.minX - 0.6, x1 = hs.maxX + 0.6;
            double z0 = hs.minZ - 0.6, z1 = hs.maxZ + 0.6;
            double band = 1.1 + 0.9 * sf;

            // Foam band around the hull outline, fading out away from the planks.
            float inner = 0.62f * chop;
            // bow, stern
            foamStrip(buf, mat, px, pz, fx, fz, rx, rz, x0, z1, x1, z1, x1, z1 + band, x0, z1 + band, inner, 0f, timeTicks, weather);
            foamStrip(buf, mat, px, pz, fx, fz, rx, rz, x1, z0, x0, z0, x0, z0 - band, x1, z0 - band, inner * 0.8f, 0f, timeTicks, weather);
            // starboard, port
            foamStrip(buf, mat, px, pz, fx, fz, rx, rz, x1, z1, x1, z0, x1 + band, z0, x1 + band, z1, inner, 0f, timeTicks, weather);
            foamStrip(buf, mat, px, pz, fx, fz, rx, rz, x0, z0, x0, z1, x0 - band, z1, x0 - band, z0, inner, 0f, timeTicks, weather);

            // Wake: turbulent wash directly behind plus two bright diverging edges.
            if (sf > 0.12f) {
                double wakeLen = 5.0 + speed * 70.0 + hs.length * 0.5;
                int segs = 8;
                double halfBeam = Math.max(0.6, hs.beam * 0.5);
                for (int k = 0; k < segs; k++) {
                    double t0 = k / (double) segs, t1 = (k + 1) / (double) segs;
                    double zA = z0 - t0 * wakeLen, zB = z0 - t1 * wakeLen;
                    double eA = halfBeam * 0.9 + t0 * wakeLen * 0.17, eB = halfBeam * 0.9 + t1 * wakeLen * 0.17;
                    float aA = (float) (1.0 - t0) * 0.55f * sf, aB = (float) (1.0 - t1) * 0.55f * sf;
                    // central wash
                    foamStrip(buf, mat, px, pz, fx, fz, rx, rz, -halfBeam * 0.8, zA, halfBeam * 0.8, zA, halfBeam * 0.8, zB, -halfBeam * 0.8, zB, aA * 0.55f, aB * 0.55f, timeTicks, weather);
                    // left and right diverging edges
                    foamStrip(buf, mat, px, pz, fx, fz, rx, rz, -eA - 0.7, zA, -eA + 0.7, zA, -eB + 0.7, zB, -eB - 0.7, zB, aA, aB, timeTicks, weather);
                    foamStrip(buf, mat, px, pz, fx, fz, rx, rz, eA - 0.7, zA, eA + 0.7, zA, eB + 0.7, zB, eB - 0.7, zB, aA, aB, timeTicks, weather);
                }
            }
        }
        tess.end();
    }

    /** One foam quad given in ship-local (x, z) corners; alpha a0 on the first two corners and a1 on the last two. */
    private static void foamStrip(BufferBuilder buf, Matrix4f mat, double px, double pz,
                                  double fx, double fz, double rx, double rz,
                                  double ax, double az, double bx, double bz,
                                  double cx, double cz, double dx, double dz,
                                  float a0, float a1, double timeTicks, OceanWeatherEngine.WeatherState weather) {
        double wx, wz;
        wx = px + rx * ax + fx * az; wz = pz + rz * ax + fz * az;
        buf.vertex(mat, (float) wx, foamY(wx, wz, timeTicks, weather), (float) wz).color(0.93f, 0.98f, 1.0f, a0).endVertex();
        wx = px + rx * bx + fx * bz; wz = pz + rz * bx + fz * bz;
        buf.vertex(mat, (float) wx, foamY(wx, wz, timeTicks, weather), (float) wz).color(0.93f, 0.98f, 1.0f, a0).endVertex();
        wx = px + rx * cx + fx * cz; wz = pz + rz * cx + fz * cz;
        buf.vertex(mat, (float) wx, foamY(wx, wz, timeTicks, weather), (float) wz).color(0.93f, 0.98f, 1.0f, a1).endVertex();
        wx = px + rx * dx + fx * dz; wz = pz + rz * dx + fz * dz;
        buf.vertex(mat, (float) wx, foamY(wx, wz, timeTicks, weather), (float) wz).color(0.93f, 0.98f, 1.0f, a1).endVertex();
    }

    private static float clamp01(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }
    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }
}
