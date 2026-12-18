package com.godshand.client.fx;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Manages all world-space realistic custom OpenGL VFX (zero vanilla Minecraft particles):
 *  - Orbital asteroid targeting sigils, fiery descent, plasma dome, Mach shockwaves, smoke plumes, debris
 *  - Crimson arterial tendrils, glossy pulsating blood clot spheres, detonation wave, and realistic blood rain
 */
public final class WorldFxManager {
    private static final List<AsteroidBeaconFx> ASTEROID_BEACONS = new ArrayList<>();
    private static final List<AsteroidImpactFx> ASTEROID_IMPACTS = new ArrayList<>();
    private static final List<BloodVortexFx> BLOOD_VORTEXES = new ArrayList<>();
    private static final List<BloodRainFx> BLOOD_RAINS = new ArrayList<>();

    private WorldFxManager() {}

    public static void clear() {
        ASTEROID_BEACONS.clear();
        ASTEROID_IMPACTS.clear();
        BLOOD_VORTEXES.clear();
        BLOOD_RAINS.clear();
    }

    public static void spawnAsteroidBeacon(double x, double y, double z, long seed) {
        ASTEROID_BEACONS.add(new AsteroidBeaconFx(new Vec3(x, y, z), seed));
    }

    public static void spawnAsteroidImpact(double x, double y, double z, long seed) {
        ASTEROID_IMPACTS.add(new AsteroidImpactFx(new Vec3(x, y, z), seed));
    }

    public static void spawnBloodVortex(int casterId, double cx, double cy, double cz, int[] entityIds, long seed) {
        BLOOD_VORTEXES.add(new BloodVortexFx(casterId, new Vec3(cx, cy, cz), entityIds, seed));
    }

    public static void spawnBloodDetonation(double cx, double cy, double cz, long seed) {
        BLOOD_VORTEXES.removeIf(v -> v.center.distanceToSqr(cx, cy, cz) < 25.0);
        BLOOD_RAINS.add(new BloodRainFx(new Vec3(cx, cy, cz), seed));
    }

    public static void tick() {
        ASTEROID_BEACONS.removeIf(AsteroidBeaconFx::tick);
        ASTEROID_IMPACTS.removeIf(AsteroidImpactFx::tick);
        BLOOD_VORTEXES.removeIf(BloodVortexFx::tick);
        BLOOD_RAINS.removeIf(BloodRainFx::tick);
    }

    public static void render(PoseStack poseStack, Camera camera, float partialTick) {
        if (ASTEROID_BEACONS.isEmpty() && ASTEROID_IMPACTS.isEmpty()
                && BLOOD_VORTEXES.isEmpty() && BLOOD_RAINS.isEmpty()) {
            return;
        }
        ProceduralTextures.ensureInitialized();

        Vec3 camPos = camera.getPosition();
        Vector3f rightF = new Vector3f(1, 0, 0).rotate(camera.rotation());
        Vector3f upF = new Vector3f(0, 1, 0).rotate(camera.rotation());
        Vec3 camRight = new Vec3(rightF.x, rightF.y, rightF.z);
        Vec3 camUp = new Vec3(upF.x, upF.y, upF.z);

        RenderSystem.enableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);

        for (AsteroidBeaconFx fx : ASTEROID_BEACONS) {
            fx.render(poseStack, camPos, camRight, camUp, partialTick);
        }
        for (AsteroidImpactFx fx : ASTEROID_IMPACTS) {
            fx.render(poseStack, camPos, camRight, camUp, partialTick);
        }
        for (BloodVortexFx fx : BLOOD_VORTEXES) {
            fx.render(poseStack, camPos, camRight, camUp, partialTick);
        }
        for (BloodRainFx fx : BLOOD_RAINS) {
            fx.render(poseStack, camPos, camRight, camUp, partialTick);
        }

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        MeshPrimitives.useAlphaBlend();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    // -----------------------------------------------------------------------
    // 1. ASTEROID SUMMON BEACON & WORLD DESCENT
    // -----------------------------------------------------------------------
    private static final class AsteroidBeaconFx {
        final Vec3 target;
        final long seed;
        int age = 0;
        static final int MAX_AGE = 88;

        AsteroidBeaconFx(Vec3 target, long seed) {
            this.target = target;
            this.seed = seed;
        }

        boolean tick() {
            return ++age >= MAX_AGE;
        }

        void render(PoseStack ps, Vec3 camPos, Vec3 camRight, Vec3 camUp, float pt) {
            float t = (age + pt) / MAX_AGE;
            float fade = Math.min(1.0f, (age + pt) / 10.0f);
            float rx = (float) (target.x - camPos.x);
            float ry = (float) (target.y - camPos.y) + 0.08f;
            float rz = (float) (target.z - camPos.z);

            Matrix4f m = ps.last().pose();
            Tesselator tess = Tesselator.getInstance();
            BufferBuilder buf = tess.getBuilder();

            // Rotating ground celestial targeting sigil
            MeshPrimitives.useAdditiveBlend();
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, ProceduralTextures.SIGIL);
            buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            float sigilR = 11.5f + Mth.sin(t * 14.0f) * 0.5f;
            float ang = (age + pt) * 0.055f;
            MeshPrimitives.emitFlatQuadXZ(buf, m, rx, ry, rz, sigilR,
                    Mth.cos(ang), Mth.sin(ang), 1.0f, 0.55f, 0.16f, fade * 0.9f);
            MeshPrimitives.emitFlatQuadXZ(buf, m, rx, ry + 0.15f, rz, sigilR * 0.62f,
                    Mth.cos(-ang * 1.6f), Mth.sin(-ang * 1.6f), 1.0f, 0.88f, 0.50f, fade * 0.75f);
            tess.end();

            // World-space blazing meteor descending from sky (last 30 ticks)
            if (age + pt > 52.0f) {
                float dropT = Mth.clamp(((age + pt) - 52.0f) / 34.0f, 0.0f, 1.0f);
                float ease = dropT * dropT;
                Vec3 start = target.add(-48.0, 118.0, -34.0);
                Vec3 pos = start.lerp(target, ease);
                Vec3 tail = pos.add(start.subtract(target).normalize().scale(36.0));

                ps.pushPose();
                ps.translate(pos.x - camPos.x, pos.y - camPos.y, pos.z - camPos.z);
                ps.mulPose(Axis.XP.rotationDegrees((age + pt) * 9.0f));
                ps.mulPose(Axis.YP.rotationDegrees((age + pt) * 13.0f));
                RenderSystem.depthMask(true);
                MeshPrimitives.useAlphaBlend();
                MeshPrimitives.drawDisplacedAsteroid(ps.last().pose(), ProceduralTextures.ASTEROID_ROCK,
                        5.2f, 14, 20, seed, 0.95f);
                RenderSystem.depthMask(false);
                ps.popPose();

                // Incandescent plasma bow-shock glow & superheated streak tail
                MeshPrimitives.useAdditiveBlend();
                RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
                RenderSystem.setShaderTexture(0, ProceduralTextures.STREAK);
                buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                MeshPrimitives.emitStreakQuad(buf, m,
                        pos.x - camPos.x, pos.y - camPos.y, pos.z - camPos.z,
                        tail.x - camPos.x, tail.y - camPos.y, tail.z - camPos.z,
                        Vec3.ZERO, 9.5f, 1.0f, 0.56f, 0.14f, 0.92f);
                MeshPrimitives.emitStreakQuad(buf, m,
                        pos.x - camPos.x, pos.y - camPos.y, pos.z - camPos.z,
                        tail.x - camPos.x, tail.y - camPos.y, tail.z - camPos.z,
                        Vec3.ZERO, 4.4f, 1.0f, 0.95f, 0.78f, 0.98f);
                tess.end();

                RenderSystem.setShaderTexture(0, ProceduralTextures.SOFT_GLOW);
                buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                MeshPrimitives.emitBillboardQuad(buf, m, camRight, camUp,
                        pos.x - camPos.x, pos.y - camPos.y, pos.z - camPos.z,
                        18.5f, 1.0f, 0.65f, 0.22f, 0.95f);
                tess.end();
            }
        }
    }

    // -----------------------------------------------------------------------
    // 2. ASTEROID IMPACT: PLASMA DOME, MACH RINGS, VOLUMETRIC PLUME & SHARDS
    // -----------------------------------------------------------------------
    private static final class AsteroidImpactFx {
        final Vec3 center;
        final List<Debris> debris = new ArrayList<>();
        final List<SmokePuff> smoke = new ArrayList<>();
        int age = 0;
        static final int MAX_AGE = 120;

        AsteroidImpactFx(Vec3 center, long seed) {
            this.center = center;
            Random r = new Random(seed);
            for (int i = 0; i < 64; i++) {
                double ang = r.nextDouble() * Math.PI * 2.0;
                double spd = 0.45 + r.nextDouble() * 1.45;
                double up = 0.55 + r.nextDouble() * 1.35;
                debris.add(new Debris(
                        center.add(0, 1.2, 0),
                        new Vec3(Math.cos(ang) * spd, up, Math.sin(ang) * spd),
                        0.4f + r.nextFloat() * 0.9f,
                        r.nextInt(3) == 0
                ));
            }
            for (int i = 0; i < 52; i++) {
                double ang = r.nextDouble() * Math.PI * 2.0;
                double rad = r.nextDouble() * 6.5;
                double up = 0.14 + r.nextDouble() * 0.55;
                double out = 0.08 + r.nextDouble() * 0.35;
                smoke.add(new SmokePuff(
                        center.add(Math.cos(ang) * rad, 0.8 + r.nextDouble() * 2.2, Math.sin(ang) * rad),
                        new Vec3(Math.cos(ang) * out, up, Math.sin(ang) * out),
                        2.8f + r.nextFloat() * 4.5f,
                        r.nextFloat() * 0.5f
                ));
            }
        }

        boolean tick() {
            age++;
            for (Debris d : debris) {
                d.prevPos = d.pos;
                d.pos = d.pos.add(d.vel);
                d.vel = d.vel.add(0, -0.048, 0).scale(0.985);
            }
            for (SmokePuff s : smoke) {
                s.pos = s.pos.add(s.vel);
                s.vel = s.vel.scale(0.965).add(0, 0.008, 0);
                s.size += 0.16f;
            }
            return age >= MAX_AGE;
        }

        void render(PoseStack ps, Vec3 camPos, Vec3 camRight, Vec3 camUp, float pt) {
            float t = (age + pt) / MAX_AGE;
            float rx = (float) (center.x - camPos.x);
            float ry = (float) (center.y - camPos.y);
            float rz = (float) (center.z - camPos.z);
            Tesselator tess = Tesselator.getInstance();
            BufferBuilder buf = tess.getBuilder();
            Matrix4f m = ps.last().pose();

            // Superheated expanding plasma dome
            if (age + pt < 38.0f) {
                float dp = (age + pt) / 38.0f;
                float ease = 1.0f - (float) Math.pow(1.0 - dp, 3.0);
                float domeR = 2.0f + ease * 28.0f;
                float domeA = (1.0f - dp) * 0.82f;
                MeshPrimitives.useAdditiveBlend();
                ps.pushPose();
                ps.translate(rx, ry, rz);
                MeshPrimitives.drawTexturedSphere(ps.last().pose(), ProceduralTextures.SOFT_GLOW,
                        domeR, 18, 28, 1.0f, 0.52f - dp * 0.35f, 0.14f, domeA,
                        0.0f, 0.0f, false, 0, 1, 0);
                MeshPrimitives.drawTexturedSphere(ps.last().pose(), ProceduralTextures.SOFT_GLOW,
                        domeR * 0.65f, 14, 22, 1.0f, 0.94f, 0.72f, domeA * 0.85f,
                        0.0f, 0.0f, false, 0, 1, 0);
                ps.popPose();
            }

            // Concentric ground-hugging Mach shockwave rings
            MeshPrimitives.useAdditiveBlend();
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, ProceduralTextures.SHOCK_RING);
            buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            for (int k = 0; k < 3; k++) {
                float delay = k * 5.0f;
                float local = (age + pt) - delay;
                if (local < 0 || local > 42.0f) continue;
                float rp = local / 42.0f;
                float ease = 1.0f - (1.0f - rp) * (1.0f - rp);
                float ringR = 3.0f + ease * (38.0f + k * 9.0f);
                float ra = (1.0f - rp) * (0.95f - k * 0.18f);
                MeshPrimitives.emitFlatQuadXZ(buf, m, rx, ry + 0.5f + k * 1.4f, rz, ringR, 1, 0,
                        1.0f, 0.76f - k * 0.18f, 0.36f, ra);
            }
            tess.end();

            // Volumetric billowy mushroom dust & ember smoke plume
            MeshPrimitives.useAlphaBlend();
            RenderSystem.setShaderTexture(0, ProceduralTextures.SMOKE_PUFF);
            buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            float smokeFade = t < 0.7f ? 1.0f : 1.0f - (t - 0.7f) / 0.3f;
            for (SmokePuff s : smoke) {
                float heat = Math.max(0.0f, 1.0f - (age + pt) / 36.0f);
                float cr = Mth.lerp(heat, 0.16f + s.tint * 0.12f, 0.98f);
                float cg = Mth.lerp(heat, 0.14f + s.tint * 0.10f, 0.42f);
                float cb = Mth.lerp(heat, 0.15f + s.tint * 0.08f, 0.14f);
                MeshPrimitives.emitBillboardQuad(buf, m, camRight, camUp,
                        s.pos.x - camPos.x, s.pos.y - camPos.y, s.pos.z - camPos.z,
                        s.size, cr, cg, cb, smokeFade * 0.58f);
            }
            tess.end();

            // Flying molten rock & incandescent debris streak ribbons
            MeshPrimitives.useAdditiveBlend();
            RenderSystem.setShaderTexture(0, ProceduralTextures.STREAK);
            buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            float debrisFade = Math.max(0.0f, 1.0f - t * 1.25f);
            for (Debris d : debris) {
                Vec3 tail = d.pos.subtract(d.vel.scale(3.6));
                MeshPrimitives.emitStreakQuad(buf, m,
                        d.pos.x - camPos.x, d.pos.y - camPos.y, d.pos.z - camPos.z,
                        tail.x - camPos.x, tail.y - camPos.y, tail.z - camPos.z,
                        Vec3.ZERO, d.size * 0.65f,
                        1.0f, d.bright ? 0.92f : 0.48f, d.bright ? 0.56f : 0.10f, debrisFade);
            }
            tess.end();
        }
    }

    // -----------------------------------------------------------------------
    // 3. BLOOD VORTEX: ARTERIAL TENDRILS & PULSATING GLOSSY CLOT SPHERES
    // -----------------------------------------------------------------------
    private static final class BloodVortexFx {
        final int casterId;
        final Vec3 center;
        final int[] entityIds;
        final long seed;
        int age = 0;
        static final int MAX_AGE = 70;

        BloodVortexFx(int casterId, Vec3 center, int[] entityIds, long seed) {
            this.casterId = casterId;
            this.center = center;
            this.entityIds = entityIds;
            this.seed = seed;
        }

        boolean tick() {
            return ++age >= MAX_AGE;
        }

        void render(PoseStack ps, Vec3 camPos, Vec3 camRight, Vec3 camUp, float pt) {
            Level level = Minecraft.getInstance().level;
            if (level == null) return;
            float elapsed = age + pt;
            float timeSec = elapsed / 20.0f;
            float build = Mth.clamp(elapsed / 56.0f, 0.0f, 1.0f);
            float heartbeat = 1.0f + 0.11f * (float) Math.pow(Math.max(0.0, Math.sin(elapsed * 0.42)), 4.0);

            Entity caster = level.getEntity(casterId);
            Vec3 handPos = caster != null
                    ? caster.getEyePosition(pt).add(caster.getLookAngle().scale(0.8)).add(0, -0.35, 0)
                    : center.add(0, -4, 0);

            Matrix4f m = ps.last().pose();
            Tesselator tess = Tesselator.getInstance();
            BufferBuilder buf = tess.getBuilder();

            // Curved pulsing arterial tendrils linking caster gauntlet -> each floating mob -> apex sphere
            MeshPrimitives.useAlphaBlend();
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, ProceduralTextures.STREAK);
            buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            for (int i = 0; i < entityIds.length; i++) {
                Entity e = level.getEntity(entityIds[i]);
                if (e == null || !e.isAlive()) continue;
                Vec3 ePos = e.getPosition(pt).add(0, e.getBbHeight() * 0.5, 0);
                MeshPrimitives.drawCurvedTendril(buf, m,
                        handPos.subtract(camPos), ePos.subtract(camPos), Vec3.ZERO,
                        10, 0.13f, timeSec, i * 1.3f,
                        0.72f, 0.03f, 0.08f, 0.88f);
                MeshPrimitives.drawCurvedTendril(buf, m,
                        ePos.subtract(camPos), center.subtract(camPos), Vec3.ZERO,
                        8, 0.18f * (0.4f + build * 0.8f), timeSec * 1.4f, i * 2.1f,
                        0.52f, 0.01f, 0.05f, 0.90f);
            }
            tess.end();

            // Glossy displaced blood clot spheres encapsulating every levitating mob
            float clotAlpha = Mth.clamp(elapsed / 26.0f, 0.0f, 1.0f);
            for (int i = 0; i < entityIds.length; i++) {
                Entity e = level.getEntity(entityIds[i]);
                if (e == null || !e.isAlive()) continue;
                Vec3 ePos = e.getPosition(pt).add(0, e.getBbHeight() * 0.5, 0);
                float mobRadius = Math.max(0.72f, Math.max(e.getBbWidth(), e.getBbHeight()) * 0.62f)
                        * (0.35f + 0.72f * clotAlpha) * heartbeat;

                ps.pushPose();
                ps.translate(ePos.x - camPos.x, ePos.y - camPos.y, ePos.z - camPos.z);
                ps.mulPose(Axis.YP.rotationDegrees(elapsed * 2.4f + i * 37.0f));
                MeshPrimitives.drawTexturedSphere(ps.last().pose(), ProceduralTextures.BLOOD_VEIN,
                        mobRadius, 12, 18, 0.92f, 0.12f, 0.16f, 0.86f * clotAlpha,
                        mobRadius * 0.14f, timeSec + i, true, 0.4f, 0.8f, 0.5f);
                ps.popPose();
            }

            // Massive central pulsing Apex Blood Core Sphere coalescing overhead
            float coreRadius = (0.85f + build * build * 4.4f) * heartbeat;
            ps.pushPose();
            ps.translate(center.x - camPos.x, center.y - camPos.y, center.z - camPos.z);
            ps.mulPose(Axis.YP.rotationDegrees(elapsed * 3.1f));
            ps.mulPose(Axis.XP.rotationDegrees(elapsed * 1.9f));
            RenderSystem.depthMask(true);
            MeshPrimitives.useAlphaBlend();
            MeshPrimitives.drawTexturedSphere(ps.last().pose(), ProceduralTextures.BLOOD_VEIN,
                    coreRadius, 18, 28, 0.85f, 0.08f, 0.12f, 0.96f,
                    coreRadius * 0.12f, timeSec * 1.3f, true, 0.35f, 0.82f, 0.45f);
            RenderSystem.depthMask(false);

            // Wet crimson specular rim halo around the Apex Sphere
            MeshPrimitives.useAdditiveBlend();
            MeshPrimitives.drawTexturedSphere(ps.last().pose(), ProceduralTextures.SOFT_GLOW,
                    coreRadius * 1.28f, 14, 22, 0.88f, 0.06f, 0.10f, 0.42f + build * 0.32f,
                    0.0f, 0.0f, false, 0, 1, 0);
            ps.popPose();
        }
    }

    // -----------------------------------------------------------------------
    // 4. BLOOD DETONATION & REALISTIC RAINSTORM WITH SPLASHES & PUDDLES
    // -----------------------------------------------------------------------
    private static final class BloodRainFx {
        final Vec3 center;
        final List<BloodDrop> burstDrops = new ArrayList<>();
        final List<RainStreak> rain = new ArrayList<>();
        final List<SplashRipple> splashes = new ArrayList<>();
        final List<BloodPuddle> puddles = new ArrayList<>();
        final Random rand;
        int age = 0;
        static final int MAX_AGE = 145;

        BloodRainFx(Vec3 center, long seed) {
            this.center = center;
            this.rand = new Random(seed);

            // 180 explosive velocity-aligned fluid streaks bursting outward in 3D sphere
            for (int i = 0; i < 180; i++) {
                double th = rand.nextDouble() * Math.PI * 2.0;
                double phi = Math.acos(2.0 * rand.nextDouble() - 1.0);
                double spd = 0.65 + rand.nextDouble() * 1.85;
                Vec3 v = new Vec3(
                        Math.sin(phi) * Math.cos(th) * spd,
                        Math.cos(phi) * spd + 0.35,
                        Math.sin(phi) * Math.sin(th) * spd
                );
                burstDrops.add(new BloodDrop(center, v, 0.18f + rand.nextFloat() * 0.28f));
            }
        }

        boolean tick() {
            age++;
            Level level = Minecraft.getInstance().level;

            // Update explosion burst streaks
            for (BloodDrop d : burstDrops) {
                d.pos = d.pos.add(d.vel);
                d.vel = d.vel.scale(0.955).add(0, -0.055, 0);
            }

            // Spawn dense realistic blood rain across 32-block radius (ticks 4..105)
            if (age > 4 && age < 105 && level != null) {
                int spawns = age < 75 ? 24 : 10;
                for (int i = 0; i < spawns; i++) {
                    double ang = rand.nextDouble() * Math.PI * 2.0;
                    double rad = Math.sqrt(rand.nextDouble()) * 28.0;
                    double rx = center.x + Math.cos(ang) * rad;
                    double rz = center.z + Math.sin(ang) * rad;
                    double ry = center.y + 18.0 + rand.nextDouble() * 14.0;
                    int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING,
                            Mth.floor(rx), Mth.floor(rz));
                    rain.add(new RainStreak(rx, ry, rz, groundY + 0.04,
                            1.55 + rand.nextDouble() * 0.85, 0.055f + rand.nextFloat() * 0.04f));
                }
            }

            // Advance falling raindrops & generate ground impact ripples + puddles
            Iterator<RainStreak> rit = rain.iterator();
            while (rit.hasNext()) {
                RainStreak r = rit.next();
                r.y -= r.speed;
                r.x += 0.06;
                if (r.y <= r.groundY) {
                    if (splashes.size() < 200) {
                        splashes.add(new SplashRipple(r.x, r.groundY, r.z));
                    }
                    if (puddles.size() < 90 && rand.nextFloat() < 0.22f) {
                        puddles.add(new BloodPuddle(r.x, r.groundY + 0.015, r.z,
                                0.55f + rand.nextFloat() * 1.15f, rand.nextFloat() * 6.28f));
                    }
                    rit.remove();
                }
            }

            splashes.removeIf(s -> ++s.age >= 14);
            puddles.removeIf(p -> ++p.age >= 110);

            return age >= MAX_AGE && rain.isEmpty() && puddles.isEmpty();
        }

        void render(PoseStack ps, Vec3 camPos, Vec3 camRight, Vec3 camUp, float pt) {
            float elapsed = age + pt;
            float rx = (float) (center.x - camPos.x);
            float ry = (float) (center.y - camPos.y);
            float rz = (float) (center.z - camPos.z);
            Matrix4f m = ps.last().pose();
            Tesselator tess = Tesselator.getInstance();
            BufferBuilder buf = tess.getBuilder();

            // 1. Explosive wet crimson blast dome & concentric arterial shock rings
            if (elapsed < 34.0f) {
                float bp = elapsed / 34.0f;
                float ease = 1.0f - (float) Math.pow(1.0 - bp, 3.0);
                float domeR = 2.0f + ease * 24.0f;
                MeshPrimitives.useAlphaBlend();
                ps.pushPose();
                ps.translate(rx, ry, rz);
                MeshPrimitives.drawTexturedSphere(ps.last().pose(), ProceduralTextures.BLOOD_VEIN,
                        domeR, 14, 24, 0.92f, 0.05f, 0.09f, (1.0f - bp) * 0.65f,
                        0.0f, 0.0f, false, 0, 1, 0);
                ps.popPose();

                MeshPrimitives.useAdditiveBlend();
                RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
                RenderSystem.setShaderTexture(0, ProceduralTextures.SHOCK_RING);
                buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                MeshPrimitives.emitFlatQuadXZ(buf, m, rx, ry, rz, 3.0f + ease * 32.0f, 1, 0,
                        0.95f, 0.08f, 0.14f, (1.0f - bp) * 0.92f);
                MeshPrimitives.emitFlatQuadXZ(buf, m, rx, ry - 1.5f, rz, 2.0f + ease * 24.0f, 1, 0,
                        0.72f, 0.02f, 0.05f, (1.0f - bp) * 0.85f);
                tess.end();
            }

            // 2. High-velocity stretched blood explosion droplet streaks
            MeshPrimitives.useAlphaBlend();
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, ProceduralTextures.STREAK);
            float burstFade = Mth.clamp(1.0f - elapsed / 68.0f, 0.0f, 1.0f);
            if (burstFade > 0.02f) {
                buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                for (BloodDrop d : burstDrops) {
                    Vec3 tail = d.pos.subtract(d.vel.scale(3.4));
                    MeshPrimitives.emitStreakQuad(buf, m,
                            d.pos.x - camPos.x, d.pos.y - camPos.y, d.pos.z - camPos.z,
                            tail.x - camPos.x, tail.y - camPos.y, tail.z - camPos.z,
                            Vec3.ZERO, d.width,
                            0.74f, 0.03f, 0.06f, burstFade * 0.92f);
                }
                tess.end();
            }

            // 3. Realistic stretched blood rain streaks
            if (!rain.isEmpty()) {
                buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                for (RainStreak r : rain) {
                    double hx = r.x - camPos.x;
                    double hy = r.y - camPos.y;
                    double hz = r.z - camPos.z;
                    MeshPrimitives.emitStreakQuad(buf, m,
                            hx, hy, hz,
                            hx - 0.16, hy + 2.15, hz,
                            Vec3.ZERO, r.width,
                            0.68f, 0.02f, 0.05f, 0.78f);
                }
                tess.end();
            }

            // 4. Ground splash impact ripple crowns
            if (!splashes.isEmpty()) {
                RenderSystem.setShaderTexture(0, ProceduralTextures.SHOCK_RING);
                buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                for (SplashRipple s : splashes) {
                    float sp = (s.age + pt) / 14.0f;
                    MeshPrimitives.emitFlatQuadXZ(buf, m,
                            (float) (s.x - camPos.x), (float) (s.y - camPos.y), (float) (s.z - camPos.z),
                            0.15f + sp * 0.95f, 1, 0,
                            0.85f, 0.06f, 0.10f, (1.0f - sp) * 0.75f);
                }
                tess.end();
            }

            // 5. Shimmering wet crimson ground puddles slowly fading away
            if (!puddles.isEmpty()) {
                RenderSystem.setShaderTexture(0, ProceduralTextures.SOFT_GLOW);
                buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                for (BloodPuddle p : puddles) {
                    float pp = (p.age + pt) / 110.0f;
                    float pa = pp < 0.15f ? pp / 0.15f : 1.0f - (pp - 0.15f) / 0.85f;
                    MeshPrimitives.emitFlatQuadXZ(buf, m,
                            (float) (p.x - camPos.x), (float) (p.y - camPos.y), (float) (p.z - camPos.z),
                            p.radius, Mth.cos(p.rot), Mth.sin(p.rot),
                            0.42f, 0.01f, 0.03f, pa * 0.78f);
                }
                tess.end();
            }
        }
    }

    private static final class Debris {
        Vec3 pos, prevPos, vel;
        final float size;
        final boolean bright;

        Debris(Vec3 pos, Vec3 vel, float size, boolean bright) {
            this.pos = pos;
            this.prevPos = pos;
            this.vel = vel;
            this.size = size;
            this.bright = bright;
        }
    }

    private static final class SmokePuff {
        Vec3 pos, vel;
        float size;
        final float tint;

        SmokePuff(Vec3 pos, Vec3 vel, float size, float tint) {
            this.pos = pos;
            this.vel = vel;
            this.size = size;
            this.tint = tint;
        }
    }

    private static final class BloodDrop {
        Vec3 pos, vel;
        final float width;

        BloodDrop(Vec3 pos, Vec3 vel, float width) {
            this.pos = pos;
            this.vel = vel;
            this.width = width;
        }
    }

    private static final class RainStreak {
        double x, y, z, groundY, speed;
        float width;

        RainStreak(double x, double y, double z, double groundY, double speed, float width) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.groundY = groundY;
            this.speed = speed;
            this.width = width;
        }
    }

    private static final class SplashRipple {
        final double x, y, z;
        int age = 0;

        SplashRipple(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private static final class BloodPuddle {
        final double x, y, z;
        final float radius, rot;
        int age = 0;

        BloodPuddle(double x, double y, double z, float radius, float rot) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.radius = radius;
            this.rot = rot;
        }
    }
}
