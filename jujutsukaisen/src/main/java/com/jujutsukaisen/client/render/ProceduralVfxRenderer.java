package com.jujutsukaisen.client.render;

import com.jujutsukaisen.capability.CursedTechnique;
import com.jujutsukaisen.capability.JujutsuDataClient;
import com.jujutsukaisen.capability.PlayerJujutsuData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.List;
import java.util.Random;

/**
 * Pure PoseStack / VertexConsumer procedural 3D VFX renderer.
 * Renders jagged lightning arcs with dark cores and glowing blooms, Black Flash spatial cracks,
 * tapered ribbon slash smears, expanding shockwave rings, Simple Domain geometric ground rings,
 * and layered flickering Cursed Energy player auras. Zero vanilla ParticleTypes used.
 */
public final class ProceduralVfxRenderer {

    public static void renderAll(PoseStack poseStack, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        Vec3 camPos = mc.gameRenderer.getMainCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        poseStack.pushPose();
        poseStack.translate(-camPos.x, -camPos.y, -camPos.z);
        Matrix4f pose = poseStack.last().pose();

        VertexConsumer addBuf = buffers.getBuffer(JujutsuRenderTypes.spatialGeometryAdditive());
        VertexConsumer coreBuf = buffers.getBuffer(JujutsuRenderTypes.spatialGeometryCore());

        // 1. Render active procedural VFX bursts
        List<VfxBurstManager.VfxBurst> bursts = VfxBurstManager.getActive();
        for (VfxBurstManager.VfxBurst burst : bursts) {
            float p = burst.progress(partialTick);
            switch (burst.type) {
                case LIGHTNING_ARC -> renderLightningArc(
                        addBuf, coreBuf, pose, camPos,
                        burst.origin, burst.vector,
                        12, 0.42F * burst.scale, 0.14F * burst.scale,
                        burst.primaryColor, burst.coreColor,
                        1.0F - p, burst.seed + (burst.ageTicks / 2)
                );
                case BLACK_FLASH_CRACK -> renderBlackFlashCrack(
                        addBuf, coreBuf, pose, camPos, burst, p
                );
                case SHOCKWAVE_RING -> renderShockwaveRing(
                        addBuf, pose, burst.origin,
                        burst.scale * (0.35F + 1.45F * easeOutCubic(p)),
                        0.28F * burst.scale * (1.0F - p * 0.65F),
                        36, burst.primaryColor, 1.0F - p
                );
                case SLASH_RIBBON -> renderSlashRibbon(
                        addBuf, coreBuf, pose, burst, p
                );
            }
        }

        // 2. Render layered flickering Cursed Energy auras & Simple Domain rings on players
        int localId = mc.player.getId();
        float time = (mc.level.getGameTime() + partialTick);
        for (AbstractClientPlayer player : mc.level.players()) {
            PlayerJujutsuData data = JujutsuDataClient.getForEntityId(player.getId(), localId);
            if (data == null || !data.hasActiveAura()) {
                continue;
            }
            Vec3 playerPos = new Vec3(
                    Mth.lerp(partialTick, player.xo, player.getX()),
                    Mth.lerp(partialTick, player.yo, player.getY()),
                    Mth.lerp(partialTick, player.zo, player.getZ())
            );
            renderPlayerAura(addBuf, coreBuf, pose, camPos, playerPos, player.getId(), data, time);
        }

        poseStack.popPose();
        buffers.endBatch(JujutsuRenderTypes.spatialGeometryCore());
        buffers.endBatch(JujutsuRenderTypes.spatialGeometryAdditive());
    }

    // -------------------------------------------------------------------------
    // Jagged 3D Lightning Arc (outer additive bloom + crisp dark/white core)
    // -------------------------------------------------------------------------

    private static void renderLightningArc(VertexConsumer addBuf, VertexConsumer coreBuf, Matrix4f pose,
                                           Vec3 camPos, Vec3 start, Vec3 end,
                                           int segments, float jitter, float baseWidth,
                                           int bloomColor, int coreColor, float alpha, long seed) {
        if (alpha <= 0.01F || segments < 2) {
            return;
        }
        Random rng = new Random(seed);
        Vec3 diff = end.subtract(start);
        double len = diff.length();
        if (len < 0.05) {
            return;
        }
        Vec3 dir = diff.scale(1.0 / len);
        Vec3 up = Math.abs(dir.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 sideA = dir.cross(up).normalize();
        Vec3 sideB = dir.cross(sideA).normalize();

        Vec3[] pts = new Vec3[segments + 1];
        pts[0] = start;
        pts[segments] = end;
        for (int i = 1; i < segments; i++) {
            float t = (float) i / segments;
            float envelope = Mth.sin(t * Mth.PI);
            double jA = (rng.nextDouble() * 2.0 - 1.0) * jitter * envelope;
            double jB = (rng.nextDouble() * 2.0 - 1.0) * jitter * envelope;
            pts[i] = start.lerp(end, t).add(sideA.scale(jA)).add(sideB.scale(jB));
        }

        for (int i = 0; i < segments; i++) {
            Vec3 p0 = pts[i];
            Vec3 p1 = pts[i + 1];
            float taper = 0.65F + 0.35F * Mth.sin(((float) (i + 0.5F) / segments) * Mth.PI);
            emitBillboardSegment(addBuf, pose, camPos, p0, p1, baseWidth * 2.2F * taper, bloomColor, alpha * 0.55F);
            emitBillboardSegment(addBuf, pose, camPos, p0, p1, baseWidth * 1.15F * taper, bloomColor, alpha * 0.92F);
            emitBillboardSegment(coreBuf, pose, camPos, p0, p1, baseWidth * 0.45F * taper, coreColor, alpha);
        }
    }

    private static void renderBlackFlashCrack(VertexConsumer addBuf, VertexConsumer coreBuf, Matrix4f pose,
                                              Vec3 camPos, VfxBurstManager.VfxBurst burst, float progress) {
        float fade = 1.0F - progress * progress;
        float radius = burst.scale * (0.45F + 1.35F * easeOutCubic(progress));
        Random branchRng = new Random(burst.seed);

        int branches = 9;
        for (int i = 0; i < branches; i++) {
            double theta = (Math.PI * 2.0 * i) / branches + (branchRng.nextDouble() - 0.5) * 0.45;
            double phi = (branchRng.nextDouble() - 0.5) * Math.PI * 0.85;
            Vec3 end = burst.origin.add(
                    Math.cos(theta) * Math.cos(phi) * radius,
                    Math.sin(phi) * radius,
                    Math.sin(theta) * Math.cos(phi) * radius
            );
            renderLightningArc(
                    addBuf, coreBuf, pose, camPos,
                    burst.origin, end,
                    7, 0.38F * burst.scale, 0.13F * burst.scale,
                    burst.primaryColor, burst.coreColor,
                    fade, burst.seed + i * 97L + (burst.ageTicks / 2)
            );
        }

        // Sharp expanding spatial distortion ring
        renderShockwaveRing(addBuf, pose, burst.origin, radius * 0.95F, 0.20F * burst.scale * fade, 32, burst.primaryColor, fade * 0.9F);
    }

    // -------------------------------------------------------------------------
    // Tapered Curved Slash / Fist Smear Ribbon
    // -------------------------------------------------------------------------

    private static void renderSlashRibbon(VertexConsumer addBuf, VertexConsumer coreBuf, Matrix4f pose,
                                          VfxBurstManager.VfxBurst burst, float progress) {
        float fade = 1.0F - progress * progress;
        if (fade <= 0.01F) {
            return;
        }
        Vec3 forward = burst.vector.lengthSqr() > 1.0E-4 ? burst.vector.normalize() : new Vec3(0, 0, 1);
        Vec3 upRef = Math.abs(forward.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = forward.cross(upRef).normalize();
        Vec3 up = right.cross(forward).normalize();

        // Tilt slash plane deterministically by burst seed
        float tilt = ((burst.seed & 255) / 255.0F - 0.5F) * 1.4F;
        float cosT = Mth.cos(tilt);
        float sinT = Mth.sin(tilt);
        Vec3 axisU = right.scale(cosT).add(up.scale(sinT));
        Vec3 axisV = forward;

        int segments = 20;
        float arcSpan = 2.35F;
        float radius = burst.scale * (0.85F + 0.35F * easeOutCubic(progress));
        float maxThick = burst.scale * 0.32F * fade;
        float sweepHead = -arcSpan * 0.5F + arcSpan * Math.min(1.0F, progress * 1.65F);
        float sweepTail = sweepHead - arcSpan * 0.85F;

        for (int i = 0; i < segments; i++) {
            float t0 = (float) i / segments;
            float t1 = (float) (i + 1) / segments;
            float a0 = Mth.lerp(t0, sweepTail, sweepHead);
            float a1 = Mth.lerp(t1, sweepTail, sweepHead);

            float w0 = maxThick * Mth.sin(t0 * Mth.PI);
            float w1 = maxThick * Mth.sin(t1 * Mth.PI);

            Vec3 dir0 = axisU.scale(Mth.sin(a0)).add(axisV.scale(Mth.cos(a0)));
            Vec3 dir1 = axisU.scale(Mth.sin(a1)).add(axisV.scale(Mth.cos(a1)));

            Vec3 outer0 = burst.origin.add(dir0.scale(radius + w0));
            Vec3 inner0 = burst.origin.add(dir0.scale(Math.max(0.05, radius - w0)));
            Vec3 outer1 = burst.origin.add(dir1.scale(radius + w1));
            Vec3 inner1 = burst.origin.add(dir1.scale(Math.max(0.05, radius - w1)));

            float segAlpha = fade * (0.25F + 0.75F * t1);
            emitQuad(addBuf, pose, outer0, outer1, inner1, inner0, burst.primaryColor, segAlpha * 0.85F);

            Vec3 cOuter0 = burst.origin.add(dir0.scale(radius + w0 * 0.35F));
            Vec3 cInner0 = burst.origin.add(dir0.scale(Math.max(0.05, radius - w0 * 0.35F)));
            Vec3 cOuter1 = burst.origin.add(dir1.scale(radius + w1 * 0.35F));
            Vec3 cInner1 = burst.origin.add(dir1.scale(Math.max(0.05, radius - w1 * 0.35F)));
            emitQuad(coreBuf, pose, cOuter0, cOuter1, cInner1, cInner0, burst.coreColor, segAlpha);
        }
    }

    // -------------------------------------------------------------------------
    // Expanding 3D Shockwave Ring & Simple Domain Geometric Ring
    // -------------------------------------------------------------------------

    private static void renderShockwaveRing(VertexConsumer buf, Matrix4f pose, Vec3 center,
                                            float radius, float thickness, int segments,
                                            int color, float alpha) {
        if (alpha <= 0.01F || radius <= 0.05F) {
            return;
        }
        float innerR = Math.max(0.02F, radius - thickness);
        float outerR = radius + thickness * 0.5F;
        for (int i = 0; i < segments; i++) {
            float a0 = (Mth.TWO_PI * i) / segments;
            float a1 = (Mth.TWO_PI * (i + 1)) / segments;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);

            Vec3 pIn0 = center.add(c0 * innerR, 0.0, s0 * innerR);
            Vec3 pOut0 = center.add(c0 * outerR, 0.0, s0 * outerR);
            Vec3 pOut1 = center.add(c1 * outerR, 0.0, s1 * outerR);
            Vec3 pIn1 = center.add(c1 * innerR, 0.0, s1 * innerR);
            emitQuad(buf, pose, pIn0, pOut0, pOut1, pIn1, color, alpha);
        }
    }

    // -------------------------------------------------------------------------
    // Layered Cursed Energy Player Aura (Zero vanilla potion swirls)
    // -------------------------------------------------------------------------

    private static void renderPlayerAura(VertexConsumer addBuf, VertexConsumer coreBuf, Matrix4f pose,
                                         Vec3 camPos, Vec3 playerPos, int entityId,
                                         PlayerJujutsuData data, float time) {
        CursedTechnique tech = data.getCursedTechnique();
        int primary = data.isRctActive() ? 0xFFEFFFFA
                : (data.isSimpleDomainActive() ? 0xFF33E8FF : tech.getPrimaryColor());
        int secondary = data.isRctActive() ? 0xFF91FFD8
                : (data.isSimpleDomainActive() ? 0xFF0088FF : tech.getSecondaryColor());

        // Flickering rising Cursed Energy wisps around torso/limbs
        int wisps = data.isDomainActive() ? 14 : 8;
        for (int i = 0; i < wisps; i++) {
            float phase = time * 0.14F + i * (Mth.TWO_PI / wisps) + entityId * 0.7F;
            float radius = 0.52F + 0.14F * Mth.sin(phase * 1.9F + i);
            float x = Mth.cos(phase) * radius;
            float z = Mth.sin(phase) * radius;
            float baseH = 0.15F + ((i * 37 + (int) (time * 2)) % 100) / 100.0F * 0.9F;
            float height = 0.75F + 0.35F * Mth.sin(phase * 2.7F);

            Vec3 p0 = playerPos.add(x, baseH, z);
            Vec3 p1 = playerPos.add(x * 0.78F + Mth.sin(phase * 3.0F) * 0.12F, baseH + height, z * 0.78F);
            emitBillboardSegment(addBuf, pose, camPos, p0, p1, 0.16F, primary, 0.42F);
            emitBillboardSegment(coreBuf, pose, camPos, p0, p1, 0.06F, secondary, 0.55F);
        }

        // Ground geometric ring for Simple Domain or active Domain Expansion
        if (data.isSimpleDomainActive()) {
            Vec3 ground = playerPos.add(0.0, 0.06, 0.0);
            float pulse = 2.8F + 0.08F * Mth.sin(time * 0.25F);
            renderShockwaveRing(addBuf, pose, ground, pulse, 0.09F, 48, 0xFF33E8FF, 0.9F);
            renderShockwaveRing(addBuf, pose, ground.add(0, 0.01, 0), pulse - 0.32F, 0.04F, 48, 0xFFFFFFFF, 0.75F);
        } else if (data.isCeReinforcementActive() || data.isRctActive()) {
            Vec3 ground = playerPos.add(0.0, 0.05, 0.0);
            float pulse = 0.85F + 0.12F * Mth.sin(time * 0.3F);
            renderShockwaveRing(addBuf, pose, ground, pulse, 0.07F, 28, primary, 0.45F);
        }
    }

    // -------------------------------------------------------------------------
    // Quad helpers
    // -------------------------------------------------------------------------

    private static void emitBillboardSegment(VertexConsumer buf, Matrix4f pose, Vec3 camPos,
                                             Vec3 p0, Vec3 p1, float halfWidth, int argb, float alphaMult) {
        Vec3 segDir = p1.subtract(p0);
        if (segDir.lengthSqr() < 1.0E-6) {
            return;
        }
        Vec3 mid = p0.add(p1).scale(0.5);
        Vec3 toCam = camPos.subtract(mid);
        Vec3 side = segDir.cross(toCam);
        if (side.lengthSqr() < 1.0E-6) {
            side = new Vec3(1, 0, 0);
        } else {
            side = side.normalize().scale(halfWidth);
        }
        emitQuad(buf, pose, p0.subtract(side), p0.add(side), p1.add(side), p1.subtract(side), argb, alphaMult);
    }

    private static void emitQuad(VertexConsumer buf, Matrix4f pose,
                                 Vec3 v0, Vec3 v1, Vec3 v2, Vec3 v3, int argb, float alphaMult) {
        float a = (((argb >> 24) & 0xFF) / 255.0F) * Mth.clamp(alphaMult, 0.0F, 1.0F);
        float r = ((argb >> 16) & 0xFF) / 255.0F;
        float g = ((argb >> 8) & 0xFF) / 255.0F;
        float b = (argb & 0xFF) / 255.0F;

        buf.vertex(pose, (float) v0.x, (float) v0.y, (float) v0.z).color(r, g, b, a).endVertex();
        buf.vertex(pose, (float) v1.x, (float) v1.y, (float) v1.z).color(r, g, b, a).endVertex();
        buf.vertex(pose, (float) v2.x, (float) v2.y, (float) v2.z).color(r, g, b, a).endVertex();
        buf.vertex(pose, (float) v3.x, (float) v3.y, (float) v3.z).color(r, g, b, a).endVertex();
    }

    private static float easeOutCubic(float t) {
        float inv = 1.0F - Mth.clamp(t, 0.0F, 1.0F);
        return 1.0F - inv * inv * inv;
    }

    private ProceduralVfxRenderer() {}
}
