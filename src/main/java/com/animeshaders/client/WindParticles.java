package com.animeshaders.client;

import com.animeshaders.AnimeConfig;
import com.animeshaders.AnimeShaders;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/** Real in-world wind: curved streak ribbons and petals that follow the same wind as the swaying plants. */
public final class WindParticles {
    private static final ResourceLocation STREAK_TEX = new ResourceLocation(AnimeShaders.MODID, "textures/particle/streak.png");
    static int streaks = 0, leaves = 0;

    private WindParticles() {}

    static final ParticleRenderType STREAK_TYPE = new ParticleRenderType() {
        @Override
        public void begin(BufferBuilder b, TextureManager tm) {
            RenderSystem.depthMask(false);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getParticleShader);
            RenderSystem.setShaderTexture(0, STREAK_TEX);
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public void end(Tesselator t) {
            t.end();
            RenderSystem.depthMask(true);
        }

        @Override
        public String toString() { return "animeshaders:wind_streak"; }
    };

    public static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.isPaused()) return;
        double density = AnimeConfig.WIND_PARTICLES.get();
        if (!AnimeConfig.ENABLED.get() || density <= 0) return;
        RandomSource r = level.random;
        BlockPos pp = mc.player.blockPosition();
        if (level.getBrightness(LightLayer.SKY, pp) < 8) return; // not outdoors

        double dx = WindController.dirX, dz = WindController.dirZ;
        double px = -dz, pz = dx;

        if (streaks < 18 * density && r.nextFloat() < 0.3 * density) {
            spawnAt(mc, level, dx, dz, px, pz, 12 + r.nextDouble() * 12, (r.nextDouble() - 0.5) * 40, true);
        }
        if (leaves < 50 * density && r.nextFloat() < 0.5 * density) {
            spawnAt(mc, level, dx, dz, px, pz, (r.nextDouble() - 0.3) * 30, (r.nextDouble() - 0.5) * 40, false);
        }
    }

    private static void spawnAt(Minecraft mc, ClientLevel level, double dx, double dz, double px, double pz,
                                double upwind, double lateral, boolean streak) {
        RandomSource r = level.random;
        double x = mc.player.getX() - dx * upwind + px * lateral;
        double z = mc.player.getZ() - dz * upwind + pz * lateral;
        BlockPos col = BlockPos.containing(x, mc.player.getY(), z);
        if (!level.hasChunkAt(col)) return;
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, col.getX(), col.getZ());
        if (Math.abs(ground - mc.player.getY()) > 20) return;
        if (streak) {
            mc.particleEngine.add(new StreakParticle(level, x, ground + 0.6 + r.nextDouble() * 3.5, z));
        } else {
            TextureAtlasSprite sprite = mc.getTextureAtlas(TextureAtlas.LOCATION_PARTICLES)
                    .apply(new ResourceLocation("cherry_" + r.nextInt(12)));
            mc.particleEngine.add(new LeafParticle(level, x, ground + 1.0 + r.nextDouble() * 5.0, z, sprite));
        }
    }

    /** A petal that is steered by the global wind every tick. */
    static final class LeafParticle extends TextureSheetParticle {
        private final float seed;

        LeafParticle(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
            super(level, x, y, z);
            this.seed = random.nextFloat() * 6.2831f;
            setSprite(sprite);
            this.lifetime = 100 + random.nextInt(100);
            this.quadSize = 0.08f + random.nextFloat() * 0.05f;
            this.gravity = 0f;
            this.hasPhysics = true;
            this.xd = this.yd = this.zd = 0;
            this.roll = this.oRoll = random.nextFloat() * 6.2831f;
            setColor(1f, 0.85f + random.nextFloat() * 0.15f, 0.92f);
            leaves++;
        }

        @Override
        public void tick() {
            xo = x; yo = y; zo = z;
            if (age++ >= lifetime || onGround) { remove(); return; }
            double sp = 0.07 + 0.06 * WindController.strength;
            double sw = Math.sin(age * 0.28 + seed) * 0.035;
            double tx = WindController.dirX * sp - WindController.dirZ * sw;
            double tz = WindController.dirZ * sp + WindController.dirX * sw;
            xd += (tx - xd) * 0.15;
            zd += (tz - zd) * 0.15;
            yd = -0.015 + Math.sin(age * 0.21 + seed * 2) * 0.02;
            move(xd, yd, zd);
            oRoll = roll;
            roll += 0.08f + (float) Math.sin(age * 0.3 + seed) * 0.08f;
        }

        @Override
        public void remove() {
            if (isAlive()) leaves--;
            super.remove();
        }

        @Override
        public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }
    }

    /** A long, tapered, curving ribbon of white that swoops along with the wind (the classic anime wind line). */
    static final class StreakParticle extends Particle {
        private static final int TRAIL = 16;
        private final ArrayDeque<Vec3> trail = new ArrayDeque<>();
        private final float seed;
        private final float width;

        StreakParticle(ClientLevel level, double x, double y, double z) {
            super(level, x, y, z);
            this.seed = random.nextFloat() * 6.2831f;
            this.lifetime = 28 + random.nextInt(24);
            this.width = 0.03f + random.nextFloat() * 0.03f;
            streaks++;
        }

        @Override
        public void tick() {
            xo = x; yo = y; zo = z;
            if (age++ >= lifetime) { remove(); return; }
            trail.addFirst(new Vec3(x, y, z));
            if (trail.size() > TRAIL) trail.removeLast();
            double sp = 0.30 + 0.18 * WindController.strength;
            double wob = Math.sin(age * 0.32 + seed) * 0.09;
            x += WindController.dirX * sp - WindController.dirZ * wob;
            z += WindController.dirZ * sp + WindController.dirX * wob;
            y += Math.cos(age * 0.22 + seed) * 0.05;
        }

        @Override
        public void render(VertexConsumer vc, Camera cam, float pt) {
            if (trail.size() < 2) return;
            Vec3 cp = cam.getPosition();
            Vector3f lv = cam.getLookVector();
            Vec3 look = new Vec3(lv.x(), lv.y(), lv.z());

            List<Vec3> pts = new ArrayList<>(trail.size() + 1);
            pts.add(new Vec3(Mth.lerp(pt, xo, x), Mth.lerp(pt, yo, y), Mth.lerp(pt, zo, z)));
            pts.addAll(trail);
            int n = pts.size();

            float life = (age + pt) / lifetime;
            float fade = Math.min(1f, life * 6f) * Math.min(1f, (1f - life) * 6f);

            Vec3[] left = new Vec3[n];
            Vec3[] right = new Vec3[n];
            float[] alpha = new float[n];
            for (int i = 0; i < n; i++) {
                Vec3 p = pts.get(i).subtract(cp);
                Vec3 tan = pts.get(Math.max(i - 1, 0)).subtract(pts.get(Math.min(i + 1, n - 1)));
                Vec3 side = tan.cross(look);
                side = side.lengthSqr() < 1e-8 ? new Vec3(0, 1, 0) : side.normalize();
                float g = 1f - i / (float) (n - 1);                  // 1 at head, 0 at tail
                float shape = (float) (Math.pow(g, 0.6) * (1.0 - Math.pow(g, 12.0)));
                float w = width * shape;
                left[i] = p.add(side.scale(w));
                right[i] = p.subtract(side.scale(w));
                alpha[i] = 0.7f * fade * shape;
            }
            for (int i = 0; i < n - 1; i++) {
                float u0 = i / (float) (n - 1), u1 = (i + 1) / (float) (n - 1);
                quadVertex(vc, left[i], u0, 0f, alpha[i]);
                quadVertex(vc, right[i], u0, 1f, alpha[i]);
                quadVertex(vc, right[i + 1], u1, 1f, alpha[i + 1]);
                quadVertex(vc, left[i + 1], u1, 0f, alpha[i + 1]);
            }
        }

        private static void quadVertex(VertexConsumer vc, Vec3 p, float u, float v, float a) {
            vc.vertex(p.x, p.y, p.z).uv(u, v).color(0.95f, 1f, 1f, a).uvLightmap(0xF000F0).endVertex();
        }

        @Override
        public void remove() {
            if (isAlive()) streaks--;
            super.remove();
        }

        @Override
        public ParticleRenderType getRenderType() { return STREAK_TYPE; }
    }
}
