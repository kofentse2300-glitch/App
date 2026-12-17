package com.devilfruitsmod.client.vfx;

import com.devilfruitsmod.client.ClientState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static com.devilfruitsmod.client.vfx.MeshPrimitives.*;
import static com.devilfruitsmod.network.S2CSpawnVfxPacket.*;

/**
 * Renders all non-blocky, player-attached 3D Gum-Gum / Nika attack meshes and anime VFX.
 * Uses 3 layered render types:
 *  - entityCutoutNoCull: solid cel-shaded fists, arms, open palms, feet (proper depth writing!)
 *  - entityTranslucent: soft fading afterimages, cloud bursts, clean curved steam ribbons
 *  - lightning: crisp additive shock rings, Mach cones, fire ribbons, lightning bolts, comic stars
 */
public final class NikaMeshVfxRenderer {
    public static void renderAll(PoseStack ps, float pt) {
        List<VfxInstance> list = ClientVfxManager.all();
        if (list.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return;

        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        RenderType solidRt = RenderType.entityCutoutNoCull(WHITE_TEX);
        RenderType transRt = RenderType.entityTranslucent(WHITE_TEX);
        RenderType addRt = RenderType.lightning();

        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);

        for (VfxInstance v : list) {
            float p = Mth.clamp((v.age + pt) / (float) v.maxTicks, 0f, 1f);
            float alpha = (p < 0.12f) ? (p / 0.12f) : (p > 0.72f ? (1f - (p - 0.72f) / 0.28f) : 1f);
            alpha = Mth.clamp(alpha, 0f, 1f);
            renderOne(level, v, p, alpha, pt, cam, ps, buf, solidRt, transRt, addRt);
        }

        ps.popPose();
        buf.endBatch(solidRt);
        buf.endBatch(transRt);
        buf.endBatch(addRt);
    }

    /** Elastic stretch extension curve: snaps rapidly out, holds briefly at peak, snaps smoothly back! */
    private static float elasticReach(float p) {
        if (p < 0.26f) {
            float u = p / 0.26f;
            return 1.0f - (float) Math.pow(1.0 - u, 3.0);
        }
        if (p < 0.62f) return 1.04f - 0.04f * ((p - 0.26f) / 0.36f);
        float u = (p - 0.62f) / 0.38f;
        return Math.max(0.05f, 1.0f - u * u);
    }

    private static Vec3 anchorFor(ClientLevel level, VfxInstance v, float pt, int sideSign, boolean isLeg) {
        Entity e = level.getEntity(v.ownerId);
        if (e == null) return v.origin;
        double x = Mth.lerp(pt, e.xo, e.getX());
        double y = Mth.lerp(pt, e.yo, e.getY());
        double z = Mth.lerp(pt, e.zo, e.getZ());
        float yaw = (e instanceof LivingEntity le)
                ? Mth.lerp(pt, le.yBodyRotO, le.yBodyRot)
                : Mth.lerp(pt, e.yRotO, e.getYRot());
        float scale = ClientState.getVisualScale(v.ownerId);
        float rad = (float) Math.toRadians(yaw);
        // Right side vector in Minecraft (+yaw rotates clockwise from above)
        double rx = -Math.cos(rad);
        double rz = -Math.sin(rad);
        double fx = -Math.sin(rad);
        double fz = Math.cos(rad);
        double h = (isLeg ? 0.68 : 1.36) * scale;
        double lat = sideSign * (isLeg ? 0.16 : 0.34) * scale;
        return new Vec3(x + rx * lat + fx * 0.12 * scale, y + h, z + rz * lat + fz * 0.12 * scale);
    }

    private static void renderOne(ClientLevel level, VfxInstance v, float p, float alpha, float pt,
                                  Vec3 cam, PoseStack ps, MultiBufferSource.BufferSource buf, RenderType solidRt, RenderType transRt, RenderType addRt) {
        boolean haki = v.hasFlag(FLAG_HAKI);
        boolean right = v.hasFlag(FLAG_RIGHT_HAND) || !v.hasFlag(FLAG_LEFT_HAND);
        boolean flame = v.hasFlag(FLAG_FLAME);
        boolean nika = v.hasFlag(FLAG_NIKA);
        boolean kick = v.hasFlag(FLAG_KICK);
        boolean light = v.hasFlag(FLAG_LIGHTNING);
        int armSkin = haki ? 0xFFF0C6A6 : v.colorA;
        if (nika && !haki) armSkin = 0xFFFAFBFD;

        switch (v.type) {
            case STRETCH_FIST, COMBO_SLASH_FIST -> {
                Vec3 start = anchorFor(level, v, pt, right ? 1 : -1, kick);
                float ext = elasticReach(p);
                Vec3 tip = start.lerp(v.target, ext);
                Vec3 dir = v.target.subtract(start).normalize();
                RenderType meshRt = (alpha > 0.72f) ? solidRt : transRt;
                int a = (alpha > 0.72f) ? 255 : (int) (alpha * 255);
                float armR = Math.max(0.08f, v.scale * 0.28f);
                drawElasticTube(buf.getBuffer(meshRt), ps, start, tip, armR * 1.1f, armR * 0.68f, v.scale * 0.52f,
                        8, 10, armSkin, v.colorA, v.colorB, a, haki, 0f);
                if (kick) {
                    drawSculptedFoot(buf.getBuffer(meshRt), ps, tip, dir, v.scale * 0.85f, v.colorA, v.colorB, a, haki);
                } else {
                    drawSculptedFist(buf.getBuffer(meshRt), ps, tip, dir, v.scale, v.colorA, v.colorB, a, haki, right);
                }
                if (p < 0.45f) {
                    drawMachCone(buf.getBuffer(addRt), ps, tip.add(dir.scale(v.scale * 0.8f)), dir,
                            v.scale * 2.8f, v.scale * 1.15f, 12, v.colorB, (int) ((1f - p / 0.45f) * 165));
                }
                if (light && p < 0.55f) {
                    drawLightning(buf.getBuffer(addRt), ps, start, tip, cam, 0.08f, 0.55f, 8, v.colorB, 0xFFFFFFFF, (int) ((1f - p / 0.55f) * 200), v.seed + v.age);
                }
            }
            case TWIN_PALM -> {
                float ext = elasticReach(p);
                RenderType meshRt = (alpha > 0.72f) ? solidRt : transRt;
                int a = (alpha > 0.72f) ? 255 : (int) (alpha * 255);
                Vec3 dir = v.target.subtract(v.origin).normalize();
                Vec3[] bas = basis(dir);
                float sep = Math.max(0.52f, v.scale * 1.05f);
                for (int s : new int[]{-1, 1}) {
                    Vec3 start = anchorFor(level, v, pt, s, false);
                    Vec3 end = v.target.add(bas[0].scale(s * sep));
                    Vec3 tip = start.lerp(end, ext);
                    drawElasticTube(buf.getBuffer(meshRt), ps, start, tip, v.scale * 0.22f, v.scale * 0.16f, v.scale * 0.46f,
                            8, 10, armSkin, v.colorA, v.colorB, a, haki, 0f);
                    drawSculptedPalm(buf.getBuffer(meshRt), ps, tip, dir, v.scale, v.colorA, v.colorB, a, haki, s == 1);
                }
                if (p < 0.5f) {
                    drawShockRing(buf.getBuffer(addRt), ps, v.origin.lerp(v.target, ext), dir,
                            v.scale * (0.4f + p * 2.2f), v.scale * (1.2f + p * 3.4f), 20, 0xFFFFFFFF, v.colorB,
                            (int) ((1f - p / 0.5f) * 190), true);
                }
            }
            case GATLING_BARRAGE -> {
                Vec3 centerStart = anchorFor(level, v, pt, 0, false);
                Vec3 dir = v.target.subtract(v.origin).normalize();
                double dist = v.target.distanceTo(v.origin);
                Vec3[] bas = basis(dir);
                int fistCount = haki ? 8 : 14;
                Random rng = new Random(v.seed + v.age * 31L);
                for (int i = 0; i < fistCount; i++) {
                    float phase = ((i / (float) fistCount) + p * 4.5f) % 1.0f;
                    double ox = (rng.nextDouble() - 0.5) * v.scale * 3.4;
                    double oy = (rng.nextDouble() - 0.5) * v.scale * 2.6;
                    Vec3 s = centerStart.add(bas[0].scale(ox * 0.35)).add(bas[1].scale(oy * 0.35));
                    Vec3 end = centerStart.add(dir.scale(dist * (0.45 + 0.60 * phase))).add(bas[0].scale(ox)).add(bas[1].scale(oy));
                    float fa = Mth.sin(phase * Mth.PI) * alpha;
                    int ai = (int) (fa * 165);
                    if (ai < 18) continue;
                    drawElasticTube(buf.getBuffer(transRt), ps, s, end, v.scale * 0.14f, v.scale * 0.10f, v.scale * 0.28f,
                            4, 6, armSkin, v.colorA, v.colorB, ai, haki, 0f);
                    drawSculptedFist(buf.getBuffer(transRt), ps, end, dir, v.scale * 0.62f, v.colorA, v.colorB, ai, haki, i % 2 == 0);
                    if (i % 3 == 0) {
                        drawMachCone(buf.getBuffer(addRt), ps, end.add(dir.scale(v.scale * 0.5f)), dir,
                                v.scale * 1.8f, v.scale * 0.72f, 8, v.colorB, (int) (fa * 130));
                    }
                }
            }
            case RIFLE_SPIRAL -> {
                Vec3 start = anchorFor(level, v, pt, 1, false);
                float ext = elasticReach(p);
                Vec3 tip = start.lerp(v.target, ext);
                Vec3 dir = v.target.subtract(start).normalize();
                RenderType meshRt = (alpha > 0.72f) ? solidRt : transRt;
                int a = (alpha > 0.72f) ? 255 : (int) (alpha * 255);
                // Twisted corkscrew elastic arm!
                drawElasticTube(buf.getBuffer(meshRt), ps, start, tip, v.scale * 0.28f, v.scale * 0.22f, v.scale * 0.48f,
                        14, 10, armSkin, v.colorA, v.colorB, a, haki, Mth.TWO_PI * 6.5f - p * 22f);
                drawSculptedFist(buf.getBuffer(meshRt), ps, tip, dir, v.scale, v.colorA, v.colorB, a, haki, true);
                drawSpiralRibbon(buf.getBuffer(addRt), ps, start.lerp(tip, 0.25), tip, v.scale * 1.15f, 3.5f, p * 18f, cam, 0.16f, 0xFFFFFFFF, v.colorB, (int) (alpha * 200));
            }
            case ROCKET_TETHER -> {
                Vec3 dir = v.target.subtract(v.origin).normalize();
                Vec3[] bas = basis(dir);
                for (int s : new int[]{-1, 1}) {
                    Vec3 hand = anchorFor(level, v, pt, s, false);
                    Vec3 anchor = v.target.add(bas[0].scale(s * 0.55));
                    drawElasticTube(buf.getBuffer(solidRt), ps, hand, anchor, 0.14f, 0.08f, 0.14f, 6, 8, v.colorA, v.colorA, v.colorB, 255, false, 0f);
                }
            }
            case JET_STREAK -> {
                Vec3 start = anchorFor(level, v, pt, right ? 1 : -1, false);
                float ext = Math.min(1.0f, p * 3.8f);
                Vec3 tip = start.lerp(v.target, ext);
                Vec3 dir = v.target.subtract(start).normalize();
                List<Vec3> line = List.of(start, start.lerp(tip, 0.5), tip);
                int a = (int) ((1f - p) * 230);
                drawRibbon(buf.getBuffer(addRt), ps, line, cam, v.scale * 0.34f * (1f - p * 0.5f), 0xFFFFFFFF, v.colorA, a, true);
                drawMachCone(buf.getBuffer(addRt), ps, tip, dir, v.scale * 4.2f, v.scale * 1.35f, 12, 0xFFFFFFFF, a);
                drawMachCone(buf.getBuffer(addRt), ps, start.lerp(tip, 0.65), dir, v.scale * 2.8f, v.scale * 0.95f, 10, v.colorA, (int) (a * 0.7f));
                if (p < 0.45f) {
                    drawSculptedFist(buf.getBuffer(transRt), ps, tip, dir, v.scale * 0.75f, v.colorA, 0xFFFFFFFF, (int) ((1f - p / 0.45f) * 210), haki, right);
                }
            }
            case RED_HAWK_FLAME -> {
                Vec3 start = anchorFor(level, v, pt, 1, false);
                float ext = elasticReach(p);
                Vec3 tip = start.lerp(v.target, ext);
                Vec3 dir = v.target.subtract(start).normalize();
                RenderType meshRt = (alpha > 0.68f) ? solidRt : transRt;
                int a = (alpha > 0.68f) ? 255 : (int) (alpha * 255);
                if (haki) {
                    drawElasticTube(buf.getBuffer(meshRt), ps, start, tip, 0.22f, 0.14f, v.scale * 0.46f, 8, 10, 0xFFF699A2, 0xFF1A141A, 0xFFFF5522, a, true, 0f);
                    drawSculptedFist(buf.getBuffer(meshRt), ps, tip, dir, v.scale * 0.88f, 0xFF1A141A, 0xFFFF6B2B, a, true, true);
                }
                // Clean twin intertwined golden-crimson spiral fire ribbons!
                drawSpiralRibbon(buf.getBuffer(addRt), ps, start, tip, v.scale * 1.25f, 2.6f, p * 12f, cam, 0.28f * v.scale, 0xFFFFE066, 0xFFFF2A14, (int) (alpha * 220));
                drawSpiralRibbon(buf.getBuffer(addRt), ps, start, tip, v.scale * 0.95f, 2.6f, p * 12f + Mth.PI, cam, 0.20f * v.scale, 0xFFFF6B22, 0xFFCC1100, (int) (alpha * 180));
                if (p < 0.65f) {
                    drawShockRing(buf.getBuffer(addRt), ps, tip, dir, v.scale * (0.6f + p * 3.8f), v.scale * (1.8f + p * 5.2f), 22, 0xFFFFE27A, 0xFFFF2E14, (int) ((1f - p / 0.65f) * 210), true);
                }
            }
            case GIANT_FIST_SLAM -> {
                Vec3 start = anchorFor(level, v, pt, right ? 1 : -1, false);
                float ext = elasticReach(p);
                Vec3 tip = start.lerp(v.target, ext);
                Vec3 dir = v.target.subtract(start).normalize();
                RenderType meshRt = (alpha > 0.68f) ? solidRt : transRt;
                int a = (alpha > 0.68f) ? 255 : (int) (alpha * 255);
                float armStartR = Math.max(0.20f, Math.min(0.45f, v.scale * 0.14f));
                drawElasticTube(buf.getBuffer(meshRt), ps, start, tip.subtract(dir.scale(v.scale * 0.65f)),
                        armStartR, armStartR * 1.35f, v.scale * 0.72f,
                        10, 12, 0xFFF0C6A6, v.colorA, v.colorB, a, true, 0f);
                drawSculptedFist(buf.getBuffer(meshRt), ps, tip, dir, v.scale, v.colorA, v.colorB, a, true, right);
                if (p < 0.55f) {
                    drawShockRing(buf.getBuffer(addRt), ps, tip.subtract(dir.scale(v.scale * 0.9f)), dir,
                            v.scale * 0.85f, v.scale * (1.45f + p * 1.8f), 22, 0xFFFFFFFF, v.colorB,
                            (int) ((1f - p / 0.55f) * 185), true);
                }
                if (flame) {
                    drawSpiralRibbon(buf.getBuffer(addRt), ps, start.lerp(tip, 0.35), tip, v.scale * 1.15f, 2.2f, p * 10f, cam, 0.42f, 0xFFFFDE6B, 0xFFFF2C14, (int) (alpha * 210));
                }
                if (light) {
                    for (int k = 0; k < 3; k++) {
                        double ang = v.seed + k * 2.1 + p * 6.0;
                        Vec3[] bas = basis(dir);
                        Vec3 pA = tip.add(bas[0].scale(Math.cos(ang) * v.scale * 1.15)).add(bas[1].scale(Math.sin(ang) * v.scale * 1.15));
                        Vec3 pB = tip.add(bas[0].scale(Math.cos(ang + 1.4) * v.scale * 1.55)).add(bas[1].scale(Math.sin(ang + 1.4) * v.scale * 1.55));
                        drawLightning(buf.getBuffer(addRt), ps, pA, pB, cam, Math.max(0.08f, v.scale * 0.04f), v.scale * 0.35f, 7, v.colorB, 0xFF1A080C, (int) (alpha * 220), v.seed + k * 97L + v.age);
                    }
                }
            }
            case GIANT_AXE_LEG -> {
                Vec3 hip = anchorFor(level, v, pt, 1, true);
                float ext = Math.min(1.0f, p * 2.4f);
                Vec3 swingStart = v.target.add(0, v.scale * 3.8, 0);
                Vec3 foot = swingStart.lerp(v.target, ext);
                Vec3 downDir = foot.subtract(hip).normalize();
                RenderType meshRt = (alpha > 0.68f) ? solidRt : transRt;
                int a = (alpha > 0.68f) ? 255 : (int) (alpha * 255);
                drawElasticTube(buf.getBuffer(meshRt), ps, hip, foot, 0.25f, v.scale * 0.42f, v.scale * 0.68f,
                        10, 12, 0xFFF0C6A6, v.colorA, v.colorB, a, true, 0f);
                drawSculptedFoot(buf.getBuffer(meshRt), ps, foot, downDir, v.scale * 0.78f, v.colorA, v.colorB, a, true);
            }
            case CULVERIN_PYTHON -> {
                List<Vec3> wps = v.waypoints;
                if (wps.size() < 2) return;
                Vec3 liveStart = anchorFor(level, v, pt, 1, false);
                float progress = (p < 0.55f) ? (p / 0.55f) : (1.0f - (p - 0.55f) / 0.45f);
                progress = Mth.clamp(progress, 0.02f, 1.0f);
                int segs = wps.size() - 1;
                float exactSeg = progress * segs;
                RenderType meshRt = (alpha > 0.72f) ? solidRt : transRt;
                int a = (alpha > 0.72f) ? 255 : (int) (alpha * 255);
                Vec3 tip = liveStart;
                Vec3 lastDir = new Vec3(0, 0, 1);

                for (int i = 0; i < segs; i++) {
                    if (exactSeg <= i) break;
                    float segFrac = Mth.clamp(exactSeg - i, 0f, 1f);
                    Vec3 aPt = (i == 0) ? liveStart : wps.get(i);
                    Vec3 bPt = wps.get(i + 1);
                    Vec3 curEnd = aPt.lerp(bPt, segFrac);
                    lastDir = bPt.subtract(aPt).normalize();
                    drawElasticTube(buf.getBuffer(meshRt), ps, aPt, curEnd,
                            v.scale * 0.26f, v.scale * 0.20f, v.scale * 0.30f,
                            4, 8, (i == 0) ? 0xFFF0C6A6 : v.colorA, v.colorA, v.colorB, a, true, 0f);
                    // Crisp circular air-kick bounce ring at every sharp Python elbow redirect!
                    if (i > 0) {
                        drawEllipsoid(buf.getBuffer(meshRt), ps, aPt, new Vec3(1, 0, 0), new Vec3(0, 1, 0), new Vec3(0, 0, 1),
                                v.scale * 0.34f, v.scale * 0.34f, v.scale * 0.34f, 5, 6, v.colorA, v.colorB, a, true);
                        drawShockRing(buf.getBuffer(addRt), ps, aPt, lastDir, v.scale * 0.5f, v.scale * 1.55f, 16, 0xFFFFFFFF, v.colorB, (int) (alpha * 210), true);
                    }
                    tip = curEnd;
                }
                drawSculptedFist(buf.getBuffer(meshRt), ps, tip, lastDir, v.scale * 0.92f, v.colorA, v.colorB, a, true, true);
                if (light) {
                    drawLightning(buf.getBuffer(addRt), ps, wps.get(Math.max(0, wps.size() - 2)), tip, cam, 0.08f, 0.5f, 6, v.colorB, 0xFFFFFFFF, (int) (alpha * 200), v.seed + v.age);
                }
            }
            case RHINO_DROPKICK -> {
                Vec3 dir = v.target.subtract(v.origin).normalize();
                Vec3[] bas = basis(dir);
                for (int s : new int[]{-1, 1}) {
                    Vec3 hip = anchorFor(level, v, pt, s, true);
                    Vec3 foot = hip.add(dir.scale(2.8)).add(bas[0].scale(s * 0.65));
                    drawElasticTube(buf.getBuffer(solidRt), ps, hip, foot, 0.24f, 0.38f, 0.55f, 5, 8, 0xFFF0C6A6, v.colorA, v.colorB, 255, true, 0f);
                    drawSculptedFoot(buf.getBuffer(solidRt), ps, foot, dir, v.scale * 0.72f, v.colorA, v.colorB, 255, true);
                }
                Vec3 front = anchorFor(level, v, pt, 0, true).add(dir.scale(3.6));
                drawMachCone(buf.getBuffer(addRt), ps, front, dir, 5.2f, 2.2f, 14, v.colorB, (int) (alpha * 210));
            }
            case JET_ORGAN_FAN -> {
                Vec3 center = anchorFor(level, v, pt, 0, false);
                Vec3 dir = v.target.subtract(v.origin).normalize();
                double dist = v.target.distanceTo(v.origin);
                Vec3[] bas = basis(dir);
                int arms = 8;
                for (int i = 0; i < arms; i++) {
                    float t = (i / (float) (arms - 1)) - 0.5f; // -0.5 .. +0.5 iconic pipe-organ fan!
                    float phase = ((i * 0.19f) + p * 3.8f) % 1.0f;
                    float arcX = t * 7.5f;
                    float arcY = (float) Math.sin(t * Math.PI + p * 8f) * 1.1f;
                    Vec3 elbow = center.add(bas[0].scale(arcX * 0.55)).add(bas[1].scale(arcY * 0.4)).add(dir.scale(3.0));
                    Vec3 tip = center.add(bas[0].scale(arcX * (1.0 - phase * 0.55)))
                            .add(bas[1].scale(arcY))
                            .add(dir.scale(dist * (0.35 + 0.65 * phase)));
                    int a = (int) (Mth.sin(phase * Mth.PI) * alpha * 185);
                    if (a < 20) continue;
                    drawElasticTube(buf.getBuffer(transRt), ps, center, elbow, 0.16f, 0.14f, 0.22f, 3, 6, v.colorA, v.colorB, v.colorB, a, true, 0f);
                    drawElasticTube(buf.getBuffer(transRt), ps, elbow, tip, 0.22f, 0.16f, 0.30f, 4, 6, v.colorA, v.colorA, v.colorB, a, true, 0f);
                    drawSculptedFist(buf.getBuffer(transRt), ps, tip, tip.subtract(elbow).normalize(), v.scale * 0.68f, v.colorA, v.colorB, a, true, i >= 4);
                }
            }
            case DAWN_WHIP_ARC -> {
                Vec3 hip = anchorFor(level, v, pt, 1, true);
                float sweepAngle = p * Mth.TWO_PI * 1.15f;
                Vec3 dir = new Vec3(Mth.sin(sweepAngle), 0.08, Mth.cos(sweepAngle)).normalize();
                Vec3 foot = hip.add(dir.scale(v.scale));
                drawElasticTube(buf.getBuffer(solidRt), ps, hip, foot, 0.22f, 0.18f, 0.85f, 8, 10, 0xFFFAFBFD, 0xFFFAFBFD, 0xFFF7D166, 255, false, 0f);
                drawSculptedFoot(buf.getBuffer(solidRt), ps, foot, dir, 1.35f, 0xFFFAFBFD, 0xFFF7D166, 255, false);
                // Crisp trailing white comic sweep ribbon (120-deg arc behind the foot)
                List<Vec3> arc = new ArrayList<>(14);
                for (int i = 0; i <= 12; i++) {
                    float aRad = sweepAngle - (i / 12.0f) * 2.3f;
                    arc.add(hip.add(Mth.sin(aRad) * v.scale * 0.92, 0.1, Mth.cos(aRad) * v.scale * 0.92));
                }
                drawRibbon(buf.getBuffer(addRt), ps, arc, cam, 1.45f, 0xFFFFFFFF, 0xFFF7D166, (int) (alpha * 220), true);
            }
            case DAWN_ROCKET_COMET -> {
                Vec3 pos = anchorFor(level, v, pt, 0, false);
                Vec3 dir = v.origin.subtract(v.target).normalize();
                if (p < 0.35f) {
                    for (int s : new int[]{-1, 1}) {
                        drawElasticTube(buf.getBuffer(solidRt), ps, anchorFor(level, v, pt, s, false), v.target,
                                0.16f, 0.09f, 0.16f, 6, 8, 0xFFFAFBFD, 0xFFFAFBFD, 0xFFF7D166, 255, false, 0f);
                    }
                }
                drawCloudRing(buf.getBuffer(transRt), ps, pos.subtract(dir.scale(0.8)), dir, 1.65f, 0.55f, 10, p * 8f, 0xFFFFFFFF, 0xFFF7E29C, (int) (alpha * 210));
                drawMachCone(buf.getBuffer(addRt), ps, pos.add(dir.scale(2.8)), dir, 5.2f, 2.2f, 14, 0xFFFFFFFF, (int) (alpha * 210));
            }
            case STAR_GUN_BURST -> {
                Vec3 start = anchorFor(level, v, pt, 1, false);
                float ext = elasticReach(p);
                Vec3 tip = start.lerp(v.target, ext);
                Vec3 dir = v.target.subtract(start).normalize();
                if (p < 0.72f) {
                    drawElasticTube(buf.getBuffer(solidRt), ps, start, tip, 0.22f, 0.36f, v.scale * 0.58f, 8, 10, 0xFFFAFBFD, 0xFFFAFBFD, 0xFFE6193C, 255, false, 14f * p);
                    drawSculptedFist(buf.getBuffer(solidRt), ps, tip, dir, v.scale * 0.95f, 0xFFFAFBFD, 0xFFF7D166, 255, false, true);
                }
                // Crisp orbiting multi-pointed 3D golden-white comic stars!
                Random rng = new Random(v.seed);
                for (int i = 0; i < 6; i++) {
                    float ang = (i / 6f) * Mth.TWO_PI + p * 4.2f;
                    float distR = v.scale * (0.65f + p * 1.95f) * (0.75f + rng.nextFloat() * 0.45f);
                    Vec3 sp = v.target.add(Mth.cos(ang) * distR, (rng.nextFloat() - 0.3f) * v.scale * 1.4f, Mth.sin(ang) * distR);
                    float sr = (0.48f + (i % 2) * 0.26f) * (1f - p * 0.45f);
                    drawComicStar(buf.getBuffer(addRt), ps, sp, cam, sr, sr * 0.38f, (i % 2 == 0) ? 5 : 4, p * 7f + i, (i % 2 == 0) ? 0xFFFFE566 : 0xFFFFFFFF, (int) (alpha * 245));
                }
                drawShockRing(buf.getBuffer(addRt), ps, v.target, dir, v.scale * (0.4f + p * 2.5f), v.scale * (1.5f + p * 3.8f), 20, 0xFFFFFFFF, 0xFFE6193C, (int) (alpha * 210), true);
            }
            case LIGHTNING_SPEAR -> {
                Vec3 start = anchorFor(level, v, pt, 1, false);
                Vec3 curA = start.lerp(v.target, Math.max(0f, p - 0.25f));
                Vec3 curB = start.lerp(v.target, Math.min(1f, p * 2.8f));
                drawLightning(buf.getBuffer(addRt), ps, curA, curB, cam, 0.36f * v.scale, 0.85f, 12, 0xFFFFD83B, 0xFFFFFFFF, (int) (alpha * 245), v.seed + (v.age / 2));
                drawLightning(buf.getBuffer(addRt), ps, curA, curB, cam, 0.22f * v.scale, 1.35f, 10, 0xFFFFF4A8, 0xFFFFFFFF, (int) (alpha * 190), v.seed + 77L + v.age);
            }
            case LIGHTNING_STRIKE -> {
                drawLightning(buf.getBuffer(addRt), ps, v.origin, v.target, cam, 0.42f * v.scale, 1.25f, 14, v.colorA, v.colorB, (int) ((1f - p) * 245), v.seed + (v.age / 2));
            }
            case BAJRANG_COLOSSUS -> {
                // Iconic monumental island-sized fist hovering overhead (0..0.52) then slamming down (0.52..1.0)!
                Vec3 shoulder = anchorFor(level, v, pt, 1, false);
                Vec3 highPos = v.target.add(0, 22.0, 0);
                Vec3 fistCenter;
                float r;
                if (p < 0.52f) {
                    float u = p / 0.52f;
                    r = v.scale * (0.35f + 0.65f * (1f - (1f - u) * (1f - u)));
                    fistCenter = highPos.add(0, Mth.sin(u * Mth.PI) * 1.4, 0);
                } else {
                    float u = (p - 0.52f) / 0.14f;
                    r = v.scale;
                    fistCenter = highPos.lerp(v.target, Mth.clamp(u * u, 0f, 1f));
                }
                Vec3 down = new Vec3(0, -1, 0);
                RenderType meshRt = (p < 0.82f) ? solidRt : transRt;
                int a = (p < 0.82f) ? 255 : (int) ((1f - (p - 0.82f) / 0.18f) * 255);
                drawElasticTube(buf.getBuffer(meshRt), ps, shoulder, fistCenter.add(0, r * 0.85, 0),
                        0.45f, 1.4f, r * 0.72f, 10, 12, 0xFFFAFBFD, 0xFF1A141A, 0xFFE6193C, a, true, 0f);
                drawSculptedFist(buf.getBuffer(meshRt), ps, fistCenter, down, r, 0xFF1A141A, 0xFFE6193C, a, true, true);
                // Glowing crimson Ryou/Conqueror halo rings orbiting the colossal fist
                drawShockRing(buf.getBuffer(addRt), ps, fistCenter.add(0, -r * 0.65, 0), down, r * 0.92f, r * 1.45f, 28, 0xFFE6193C, 0xFFFFB066, (int) (alpha * 220), true);
                // Scalloped ivory Nika cloud crown circling the wrist in the sky!
                drawCloudRing(buf.getBuffer(transRt), ps, fistCenter.add(0, r * 0.85, 0), down, r * 1.25f, r * 0.34f, 14, p * 2.4f, 0xFFFFFFFF, 0xFFFFF0C2, (int) (alpha * 220));
                // Clean crisp black-crimson lightning arcs crackling around knuckles
                for (int k = 0; k < 4; k++) {
                    double ang = k * 1.57 + p * 5.0;
                    Vec3 pA = fistCenter.add(Math.cos(ang) * r * 1.05, -r * 0.2, Math.sin(ang) * r * 1.05);
                    Vec3 pB = fistCenter.add(Math.cos(ang + 1.1) * r * 1.55, -r * 0.95, Math.sin(ang + 1.1) * r * 1.55);
                    drawLightning(buf.getBuffer(addRt), ps, pA, pB, cam, 0.22f, 1.8f, 8, 0xFFE6193C, 0xFF14060A, (int) (alpha * 225), v.seed + k * 53L + v.age);
                }
            }
            case SHOCK_RING -> {
                float curR = v.scale * (0.22f + 0.88f * (1f - (1f - p) * (1f - p)));
                float thick = Math.max(0.18f, v.scale * 0.24f * (1f - p * 0.65f));
                int a = (int) ((1f - p) * 215);
                drawShockRing(buf.getBuffer(addRt), ps, v.origin, v.target, Math.max(0.05f, curR - thick), curR, 24, v.colorA, v.colorB, a, true);
            }
            case STEAM_PUFF -> {
                // Only 3 sleek rising curved anime steam ribbons (ultra-clean, zero clutter!)
                Vec3 base = anchorFor(level, v, pt, 0, false);
                for (int i = 0; i < 3; i++) {
                    float ang = (float) ((v.seed & 0xFF) * 0.1 + i * 2.09);
                    List<Vec3> pts = new ArrayList<>(8);
                    for (int s = 0; s < 8; s++) {
                        float u = s / 7.0f;
                        double rise = (p * 1.35 + u * 1.15) * v.scale;
                        double sway = Math.sin(u * 3.8 + p * 5.0 + i) * 0.22 * v.scale;
                        pts.add(base.add(Math.cos(ang) * 0.35 + sway, rise, Math.sin(ang) * 0.35 + sway * 0.6));
                    }
                    drawRibbon(buf.getBuffer(transRt), ps, pts, cam, 0.14f * v.scale, v.colorA, v.colorB, (int) (alpha * 115), false);
                }
            }
            case CLOUD_BURST -> {
                float curR = v.scale * (0.35f + 0.72f * (1f - (1f - p) * (1f - p)));
                float puffR = v.scale * 0.22f * (1f - p * 0.45f);
                drawCloudRing(buf.getBuffer(transRt), ps, v.origin, new Vec3(0, 1, 0), curR, puffR, 12, p * 3.0f, v.colorA, v.colorB, (int) (alpha * 195));
            }
        }
    }

    private static void drawSpiralRibbon(VertexConsumer add, PoseStack ps, Vec3 a, Vec3 b,
                                         float radius, float turns, float phase, Vec3 cam,
                                         float width, int colA, int colB, int alpha) {
        Vec3 span = b.subtract(a);
        if (span.lengthSqr() < 0.01) return;
        Vec3[] bas = basis(span);
        int steps = 18;
        List<Vec3> pts = new ArrayList<>(steps);
        for (int i = 0; i < steps; i++) {
            float t = i / (float) (steps - 1);
            float env = Mth.sin(t * Mth.PI);
            float ang = t * Mth.TWO_PI * turns + phase;
            Vec3 pt = a.lerp(b, t)
                    .add(bas[0].scale(Mth.cos(ang) * radius * env))
                    .add(bas[1].scale(Mth.sin(ang) * radius * env));
            pts.add(pt);
        }
        drawRibbon(add, ps, pts, cam, width, colA, colB, alpha, true);
    }

    private NikaMeshVfxRenderer() {}
}
