package com.toonphysics.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.toonphysics.ToonPhysicsMod;
import com.toonphysics.client.render.RenderHelper3D;
import com.toonphysics.core.CartoonMath;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Client-only 3D comic visual effects manager rendered in RenderLevelStageEvent.AFTER_PARTICLES:
 *  - Floating camera-facing comic word bursts (BONK!, POW!, WHAM!, BOING!, SPLAT!, ZIP!, CLANG!, BOOM!, YIKES!)
 *  - Oriented 3D expanding shockwave rings (flat on ground for slams/boings, flat on walls for wall-splats!)
 *  - Sweeping 3D motion-blur smear crescent arcs for mallet home-runs & mega-slams
 */
public final class ComicPopManager {
    public static final int WORD_BONK = 0;
    public static final int WORD_POW = 1;
    public static final int WORD_WHAM = 2;
    public static final int WORD_BOING = 3;
    public static final int WORD_SPLAT = 4;
    public static final int WORD_ZIP = 5;
    public static final int WORD_CLANG = 6;
    public static final int WORD_BOOM = 7;
    public static final int WORD_YIKES = 8;

    private static final String[] WORD_NAMES = {
        "bonk", "pow", "wham", "boing", "splat", "zip", "clang", "boom", "yikes"
    };
    private static final ResourceLocation[] WORD_TEX = new ResourceLocation[WORD_NAMES.length];
    static {
        for (int i = 0; i < WORD_NAMES.length; i++) {
            WORD_TEX[i] = new ResourceLocation(ToonPhysicsMod.MOD_ID, "textures/fx/" + WORD_NAMES[i] + ".png");
        }
    }

    private static final class WordPop {
        double x, y, z;
        int wordId;
        float scale, tiltDeg, vy;
        int age, maxAge;
    }

    private static final class RingFx {
        double x, y, z;
        float nx, ny, nz;
        float maxRadius;
        int argb;
        int age, maxAge;
    }

    private static final class SmearFx {
        double x, y, z;
        float yawDeg, radius;
        boolean horizontal;
        int argb;
        int age, maxAge;
    }

    private static final List<WordPop> WORDS = new ArrayList<>();
    private static final List<RingFx> RINGS = new ArrayList<>();
    private static final List<SmearFx> SMEARS = new ArrayList<>();

    private ComicPopManager() {}

    public static void addWord(double x, double y, double z, int wordId, float scale) {
        if (WORDS.size() >= 64) WORDS.remove(0);
        WordPop p = new WordPop();
        p.x = x; p.y = y; p.z = z;
        p.wordId = Math.floorMod(wordId, WORD_TEX.length);
        p.scale = CartoonMath.clamp(scale, 0.55F, 3.2F);
        p.tiltDeg = (float) ThreadLocalRandom.current().nextDouble(-18.0, 18.0);
        p.vy = 0.055F;
        p.age = 0;
        p.maxAge = 20;
        WORDS.add(p);
    }

    public static void addRing(double x, double y, double z, float nx, float ny, float nz,
                               float maxRadius, int argb, int maxAge) {
        if (RINGS.size() >= 48) RINGS.remove(0);
        RingFx r = new RingFx();
        r.x = x; r.y = y; r.z = z;
        r.nx = nx; r.ny = ny; r.nz = nz;
        r.maxRadius = CartoonMath.clamp(maxRadius, 0.6F, 10.0F);
        r.argb = argb;
        r.age = 0;
        r.maxAge = Math.max(6, maxAge);
        RINGS.add(r);
    }

    public static void addSmear(double x, double y, double z, float yawDeg, float radius,
                                boolean horizontal, int argb, int maxAge) {
        if (SMEARS.size() >= 18) SMEARS.remove(0);
        SmearFx s = new SmearFx();
        s.x = x; s.y = y; s.z = z;
        s.yawDeg = yawDeg;
        s.radius = CartoonMath.clamp(radius, 0.9F, 6.0F);
        s.horizontal = horizontal;
        s.argb = argb;
        s.age = 0;
        s.maxAge = Math.max(4, maxAge);
        SMEARS.add(s);
    }

    public static void tick() {
        Iterator<WordPop> wi = WORDS.iterator();
        while (wi.hasNext()) {
            WordPop w = wi.next();
            w.age++;
            w.y += w.vy;
            w.vy *= 0.88F;
            if (w.age >= w.maxAge) wi.remove();
        }
        Iterator<RingFx> ri = RINGS.iterator();
        while (ri.hasNext()) {
            RingFx r = ri.next();
            r.age++;
            if (r.age >= r.maxAge) ri.remove();
        }
        Iterator<SmearFx> si = SMEARS.iterator();
        while (si.hasNext()) {
            SmearFx s = si.next();
            s.age++;
            if (s.age >= s.maxAge) si.remove();
        }
    }

    public static void clear() {
        WORDS.clear();
        RINGS.clear();
        SMEARS.clear();
    }

    public static void renderAll(PoseStack ps, Camera camera, float partialTick) {
        if (WORDS.isEmpty() && RINGS.isEmpty() && SMEARS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        Vec3 camPos = camera.getPosition();

        // 1. 3D oriented expanding shockwave rings
        if (!RINGS.isEmpty() || !SMEARS.isEmpty()) {
            VertexConsumer tvc = buf.getBuffer(RenderType.entityTranslucent(RenderHelper3D.WHITE));
            for (RingFx r : RINGS) {
                float u = CartoonMath.clamp((r.age + partialTick) / r.maxAge, 0.0F, 1.0F);
                float ease = 1.0F - (1.0F - u) * (1.0F - u);
                float outer = 0.25F + r.maxRadius * ease;
                float thick = Math.max(0.08F, r.maxRadius * 0.22F * (1.0F - u * 0.65F));
                float inner = Math.max(0.0F, outer - thick);
                float alpha = CartoonMath.clamp(1.0F - u * u, 0.0F, 1.0F) * 0.92F;
                float cr = ((r.argb >>> 16) & 0xFF) / 255.0F;
                float cg = ((r.argb >>> 8) & 0xFF) / 255.0F;
                float cb = (r.argb & 0xFF) / 255.0F;

                ps.pushPose();
                ps.translate(r.x - camPos.x, r.y - camPos.y, r.z - camPos.z);
                orientToNormal(ps, r.nx, r.ny, r.nz);
                // Bold comic ink rim + bright inner ring
                RenderHelper3D.ring3D(ps, tvc, Math.max(0.0F, inner - 0.07F), outer + 0.07F, 24,
                        0.08F, 0.07F, 0.09F, alpha * 0.78F, LightTexture.FULL_BRIGHT);
                ps.translate(0, 0.012, 0);
                RenderHelper3D.ring3D(ps, tvc, inner, outer, 24, cr, cg, cb, alpha, LightTexture.FULL_BRIGHT);
                ps.popPose();
            }

            // 2. 3D motion-blur smear crescent arcs
            for (SmearFx s : SMEARS) {
                float u = CartoonMath.clamp((s.age + partialTick) / s.maxAge, 0.0F, 1.0F);
                float alpha = CartoonMath.clamp(1.0F - u * 1.15F, 0.0F, 1.0F) * 0.88F;
                float cr = ((s.argb >>> 16) & 0xFF) / 255.0F;
                float cg = ((s.argb >>> 8) & 0xFF) / 255.0F;
                float cb = (s.argb & 0xFF) / 255.0F;

                ps.pushPose();
                ps.translate(s.x - camPos.x, s.y - camPos.y, s.z - camPos.z);
                ps.mulPose(Axis.YP.rotationDegrees(-s.yawDeg));
                if (!s.horizontal) {
                    ps.mulPose(Axis.ZP.rotationDegrees(90.0F));
                }
                float sweepStart = -75.0F + u * 55.0F;
                float sweepEnd = 105.0F + u * 25.0F;
                RenderHelper3D.smearArcXZ(ps, tvc, s.radius * 0.42F, s.radius, sweepStart, sweepEnd, 16,
                        cr, cg, cb, alpha, LightTexture.FULL_BRIGHT);
                ps.translate(0, 0.04, 0);
                RenderHelper3D.smearArcXZ(ps, tvc, s.radius * 0.68F, s.radius * 1.04F, sweepStart + 10.0F, sweepEnd, 14,
                        1.0F, 0.98F, 0.88F, alpha * 0.9F, LightTexture.FULL_BRIGHT);
                ps.popPose();
            }
            buf.endBatch(RenderType.entityTranslucent(RenderHelper3D.WHITE));
        }

        // 3. Camera-facing comic word bursts (BONK!, POW!, WHAM!, ...)
        for (WordPop w : WORDS) {
            float u = CartoonMath.clamp((w.age + partialTick) / w.maxAge, 0.0F, 1.0F);
            float sc;
            if (u < 0.22F) {
                sc = 0.08F + 1.28F * CartoonMath.ease(u / 0.22F, CartoonMath.Easing.OVERSHOOT);
            } else if (u < 0.72F) {
                sc = 1.18F - 0.12F * ((u - 0.22F) / 0.50F);
            } else {
                sc = 1.06F * (1.0F - (u - 0.72F) / 0.28F);
            }
            float hw = 0.88F * w.scale * sc;
            float hh = 0.44F * w.scale * sc;
            float jitter = u < 0.18F ? (float) Math.sin((w.age + partialTick) * 6.5F) * 0.06F : 0.0F;

            ResourceLocation tex = WORD_TEX[w.wordId];
            VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(tex));
            ps.pushPose();
            ps.translate(w.x - camPos.x + jitter, w.y - camPos.y, w.z - camPos.z);
            ps.mulPose(camera.rotation());
            ps.mulPose(Axis.YP.rotationDegrees(180.0F));
            ps.mulPose(Axis.ZP.rotationDegrees(w.tiltDeg));
            ClientCartoonRenderer.quad(ps, vc, -hw, -hh, 0.0F, hw, hh, 0.0F,
                    1.0F, 1.0F, 1.0F, 1.0F, LightTexture.FULL_BRIGHT);
            ps.popPose();
            buf.endBatch(RenderType.entityCutoutNoCull(tex));
        }
    }

    private static void orientToNormal(PoseStack ps, float nx, float ny, float nz) {
        if (Math.abs(ny) > 0.8F) {
            if (ny < 0) ps.mulPose(Axis.XP.rotationDegrees(180.0F));
            return;
        }
        // Wall normal (horizontal)
        float yaw = (float) Math.toDegrees(Math.atan2(nx, nz));
        ps.mulPose(Axis.YP.rotationDegrees(yaw));
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
    }
}
