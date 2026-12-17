package com.portalgun.client;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.portalgun.PortalGunMod;
import com.portalgun.core.PortalColor;
import com.portalgun.core.PortalData;
import com.portalgun.core.PortalManager;
import com.portalgun.core.PortalMath;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.joml.Vector4f;

import java.util.List;

/**
 * Draws each active portal as a silky-smooth 48-segment oval:
 *   - Linked & ready: 100% crystal-clear, perspective-exact live view of the other side
 *     via the custom screen-space portal_view core shader (with tessellated fallback).
 *   - Unlinked / unloaded / recursive pass: crisp swirling luminous energy membrane.
 *   - Perimeter: 3 layered additive glowing plasma rim ribbons (hot lip + vivid ring + halo)
 *     leaving the inner doorway completely unobstructed and clear.
 *   - Near-plane crossing seamlessness: disables depth clip & recesses slightly when the
 *     player's eye passes within 0.22 blocks of the plane so zero wall flash ever occurs.
 */
@Mod.EventBusSubscriber(modid = PortalGunMod.MOD_ID, value = Dist.CLIENT)
public final class PortalWorldRenderer {
    private static final int SEGMENTS = 48;

    private PortalWorldRenderer() {}

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) return;

        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || !PortalManager.hasAnyPortals(level)) return;

        List<PortalData> portals = PortalManager.getPortals(level);
        if (portals.isEmpty()) return;

        Camera camera = event.getCamera();
        Vec3 camPos = camera.getPosition();
        PoseStack poseStack = event.getPoseStack();
        Matrix4f viewMat = poseStack.last().pose();
        Matrix4f projMat = event.getProjectionMatrix();
        float partialTick = event.getPartialTick();
        long gameTime = level.getGameTime();
        float time = (gameTime + partialTick) * 0.14f;
        boolean inPortalPass = PortalRenderContext.isRenderingPortal();

        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        for (PortalData portal : portals) {
            if (inPortalPass && portal.getId().equals(PortalRenderContext.getExitPortalId())) {
                // Never draw the exit portal across its own outward camera view
                continue;
            }
            PortalMath.Frame f = portal.getFrame();
            double signedDist = f.signedDistance(camPos.x, camPos.y, camPos.z);
            if (signedDist < -0.30) continue;

            float open = portal.getOpenScale(gameTime, partialTick);
            double hw = f.halfWidth() * 0.94 * open;
            double hh = f.halfHeight() * 0.96 * open;

            PortalData partner = PortalManager.findPartner(level, portal);
            TextureTarget target = (!inPortalPass && partner != null)
                ? PortalCameraRenderer.getReadyTarget(portal.getId())
                : null;

            // Seamless near-plane threshold handling when stepping right through a linked portal
            boolean crossingThreshold = !inPortalPass && target != null
                && signedDist <= 0.24 && signedDist >= -0.28
                && f.isInsideRect(camPos.x, camPos.y, camPos.z, 0.36, 0.36);

            double normalOffset = crossingThreshold ? -0.14 : 0.016;
            double cx = f.center().x + f.normal().x * normalOffset - camPos.x;
            double cy = f.center().y + f.normal().y * normalOffset - camPos.y;
            double cz = f.center().z + f.normal().z * normalOffset - camPos.z;

            if (crossingThreshold) {
                RenderSystem.disableDepthTest();
                RenderSystem.depthMask(false);
            } else {
                RenderSystem.enableDepthTest();
                RenderSystem.depthMask(true);
            }

            if (target != null) {
                drawSeeThroughInterior(viewMat, projMat, f, cx, cy, cz, hw, hh, portal.getColor(), target.getColorTextureId());
            } else {
                drawEnergyMembrane(viewMat, f, cx, cy, cz, hw, hh, portal.getColor(), time, partner != null);
            }

            // Draw glowing plasma rim right on the doorway edge (always crisp & vivid)
            if (!crossingThreshold) {
                double rx = f.center().x + f.normal().x * 0.022 - camPos.x;
                double ry = f.center().y + f.normal().y * 0.022 - camPos.y;
                double rz = f.center().z + f.normal().z * 0.022 - camPos.z;
                RenderSystem.enableDepthTest();
                RenderSystem.depthMask(false);
                drawGlowingRim(viewMat, f, rx, ry, rz, hw, hh, portal.getColor(), time, open);
            }
        }

        // Restore clean vanilla render state
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    private static void drawSeeThroughInterior(Matrix4f viewMat, Matrix4f projMat,
                                               PortalMath.Frame f,
                                               double cx, double cy, double cz,
                                               double hw, double hh,
                                               PortalColor color, int textureId) {
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderTexture(0, textureId);
        ShaderInstance shader = PortalShaders.getPortalViewShader();
        Vector3d u = f.right();
        Vector3d v = f.up();

        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();

        if (shader != null) {
            RenderSystem.setShader(() -> shader);
            buf.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR_TEX);
            for (int i = 0; i < SEGMENTS; i++) {
                double a0 = (i / (double) SEGMENTS) * Math.PI * 2.0;
                double a1 = ((i + 1) / (double) SEGMENTS) * Math.PI * 2.0;
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);

                float x0 = (float) (cx + u.x * (c0 * hw) + v.x * (s0 * hh));
                float y0 = (float) (cy + u.y * (c0 * hw) + v.y * (s0 * hh));
                float z0 = (float) (cz + u.z * (c0 * hw) + v.z * (s0 * hh));

                float x1 = (float) (cx + u.x * (c1 * hw) + v.x * (s1 * hh));
                float y1 = (float) (cy + u.y * (c1 * hw) + v.y * (s1 * hh));
                float z1 = (float) (cz + u.z * (c1 * hw) + v.z * (s1 * hh));

                buf.vertex(viewMat, (float) cx, (float) cy, (float) cz)
                    .color(color.hotR, color.hotG, color.hotB, 1.0f).uv(0.0f, 0.0f).endVertex();
                buf.vertex(viewMat, x0, y0, z0)
                    .color(color.hotR, color.hotG, color.hotB, 1.0f).uv(c0, s0).endVertex();
                buf.vertex(viewMat, x1, y1, z1)
                    .color(color.hotR, color.hotG, color.hotB, 1.0f).uv(c1, s1).endVertex();
            }
            BufferUploader.drawWithShader(buf.end());
        } else {
            // Fallback projective UV mesh when custom core shader is unavailable
            Matrix4f vp = new Matrix4f(projMat).mul(viewMat);
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            buf.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX);
            int rings = 6;
            for (int r = 0; r < rings; r++) {
                double r0 = r / (double) rings;
                double r1 = (r + 1) / (double) rings;
                for (int i = 0; i < SEGMENTS; i++) {
                    double a0 = (i / (double) SEGMENTS) * Math.PI * 2.0;
                    double a1 = ((i + 1) / (double) SEGMENTS) * Math.PI * 2.0;
                    emitProjVertex(buf, viewMat, vp, cx, cy, cz, u, v, hw * r0 * Math.cos(a0), hh * r0 * Math.sin(a0));
                    emitProjVertex(buf, viewMat, vp, cx, cy, cz, u, v, hw * r1 * Math.cos(a0), hh * r1 * Math.sin(a0));
                    emitProjVertex(buf, viewMat, vp, cx, cy, cz, u, v, hw * r1 * Math.cos(a1), hh * r1 * Math.sin(a1));
                    if (r > 0) {
                        emitProjVertex(buf, viewMat, vp, cx, cy, cz, u, v, hw * r0 * Math.cos(a0), hh * r0 * Math.sin(a0));
                        emitProjVertex(buf, viewMat, vp, cx, cy, cz, u, v, hw * r1 * Math.cos(a1), hh * r1 * Math.sin(a1));
                        emitProjVertex(buf, viewMat, vp, cx, cy, cz, u, v, hw * r0 * Math.cos(a1), hh * r0 * Math.sin(a1));
                    }
                }
            }
            BufferUploader.drawWithShader(buf.end());
        }
    }

    private static void emitProjVertex(BufferBuilder buf, Matrix4f viewMat, Matrix4f vp,
                                       double cx, double cy, double cz,
                                       Vector3d u, Vector3d v, double du, double dv) {
        float px = (float) (cx + u.x * du + v.x * dv);
        float py = (float) (cy + u.y * du + v.y * dv);
        float pz = (float) (cz + u.z * du + v.z * dv);
        Vector4f clip = new Vector4f(px, py, pz, 1.0f);
        vp.transform(clip);
        float invW = 1.0f / Math.max(clip.w, 0.001f);
        float su = Math.max(0.001f, Math.min(0.999f, clip.x * invW * 0.5f + 0.5f));
        float sv = Math.max(0.001f, Math.min(0.999f, clip.y * invW * 0.5f + 0.5f));
        buf.vertex(viewMat, px, py, pz).uv(su, sv).endVertex();
    }

    /** Crisp swirling Aperture-style solid energy disc shown while unlinked or on recursive views. */
    private static void drawEnergyMembrane(Matrix4f viewMat, PortalMath.Frame f,
                                           double cx, double cy, double cz,
                                           double hw, double hh,
                                           PortalColor c, float time, boolean linked) {
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        Vector3d u = f.right();
        Vector3d v = f.up();

        float alpha = linked ? 0.88f : 0.96f;
        float coreBright = 0.25f + 0.10f * (float) Math.sin(time * 2.1f);
        float cr = c.r * coreBright, cg = c.g * coreBright, cb = c.b * coreBright;

        buf.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        int rings = 3;
        double[] radii = {0.0, 0.45, 0.82, 0.98};
        for (int r = 0; r < rings; r++) {
            double r0 = radii[r];
            double r1 = radii[r + 1];
            for (int i = 0; i < SEGMENTS; i++) {
                double a0 = (i / (double) SEGMENTS) * Math.PI * 2.0;
                double a1 = ((i + 1) / (double) SEGMENTS) * Math.PI * 2.0;
                float w0 = 0.5f + 0.5f * (float) Math.sin(a0 * 5.0 - time * 3.0 + r * 1.4);
                float w1 = 0.5f + 0.5f * (float) Math.sin(a1 * 5.0 - time * 3.0 + r * 1.4);
                float m0 = (float) r0;
                float m1 = (float) r1;
                float ir = lerp(cr, c.r, m0 * 0.85f + w0 * 0.15f);
                float ig = lerp(cg, c.g, m0 * 0.85f + w0 * 0.15f);
                float ib = lerp(cb, c.b, m0 * 0.85f + w0 * 0.15f);
                float or0 = lerp(cr, c.hotR, m1 * 0.72f + w0 * 0.22f);
                float og0 = lerp(cg, c.hotG, m1 * 0.72f + w0 * 0.22f);
                float ob0 = lerp(cb, c.hotB, m1 * 0.72f + w0 * 0.22f);
                float or1 = lerp(cr, c.hotR, m1 * 0.72f + w1 * 0.22f);
                float og1 = lerp(cg, c.hotG, m1 * 0.72f + w1 * 0.22f);
                float ob1 = lerp(cb, c.hotB, m1 * 0.72f + w1 * 0.22f);

                putOvalVert(buf, viewMat, cx, cy, cz, u, v, hw * r0 * Math.cos(a0), hh * r0 * Math.sin(a0), ir, ig, ib, alpha);
                putOvalVert(buf, viewMat, cx, cy, cz, u, v, hw * r1 * Math.cos(a0), hh * r1 * Math.sin(a0), or0, og0, ob0, alpha);
                putOvalVert(buf, viewMat, cx, cy, cz, u, v, hw * r1 * Math.cos(a1), hh * r1 * Math.sin(a1), or1, og1, ob1, alpha);
                if (r > 0) {
                    putOvalVert(buf, viewMat, cx, cy, cz, u, v, hw * r0 * Math.cos(a0), hh * r0 * Math.sin(a0), ir, ig, ib, alpha);
                    putOvalVert(buf, viewMat, cx, cy, cz, u, v, hw * r1 * Math.cos(a1), hh * r1 * Math.sin(a1), or1, og1, ob1, alpha);
                    putOvalVert(buf, viewMat, cx, cy, cz, u, v, hw * r0 * Math.cos(a1), hh * r0 * Math.sin(a1), ir, ig, ib, alpha);
                }
            }
        }
        BufferUploader.drawWithShader(buf.end());
    }

    /** Multi-layered animated additive plasma ring framing the portal oval cleanly. */
    private static void drawGlowingRim(Matrix4f viewMat, PortalMath.Frame f,
                                       double cx, double cy, double cz,
                                       double hw, double hh,
                                       PortalColor c, float time, float open) {
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        Vector3d u = f.right();
        Vector3d v = f.up();

        // Layer 1: Soft outer volumetric glow halo
        drawRimBand(buf, viewMat, cx, cy, cz, u, v, hw, hh, 0.96, 1.18, 0.055,
            c.r, c.g, c.b, 0.72f, c.r, c.g, c.b, 0.0f, time, 6.0);
        // Layer 2: Vivid saturated plasma edge
        drawRimBand(buf, viewMat, cx, cy, cz, u, v, hw, hh, 0.91, 1.04, 0.030,
            c.r, c.g, c.b, 0.0f, c.hotR, c.hotG, c.hotB, 0.95f, time * -1.4f, 8.0);
        // Layer 3: Crisp thin white-hot inner containment filament
        drawRimBand(buf, viewMat, cx, cy, cz, u, v, hw, hh, 0.95, 1.005, 0.014,
            1.0f, 1.0f, 1.0f, 0.85f * open, c.hotR, c.hotG, c.hotB, 0.25f * open, time * 2.1f, 5.0);
    }

    private static void drawRimBand(BufferBuilder buf, Matrix4f viewMat,
                                    double cx, double cy, double cz,
                                    Vector3d u, Vector3d v, double hw, double hh,
                                    double rIn, double rOut, double rippleAmp,
                                    float r0c, float g0c, float b0c, float a0c,
                                    float r1c, float g1c, float b1c, float a1c,
                                    float time, double freq) {
        buf.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < SEGMENTS; i++) {
            double a0 = (i / (double) SEGMENTS) * Math.PI * 2.0;
            double a1 = ((i + 1) / (double) SEGMENTS) * Math.PI * 2.0;
            double w0 = 1.0 + Math.sin(a0 * freq + time * 4.0) * rippleAmp
                            + Math.cos(a0 * (freq * 1.5) - time * 2.7) * (rippleAmp * 0.45);
            double w1 = 1.0 + Math.sin(a1 * freq + time * 4.0) * rippleAmp
                            + Math.cos(a1 * (freq * 1.5) - time * 2.7) * (rippleAmp * 0.45);
            double c0 = Math.cos(a0), s0 = Math.sin(a0);
            double c1 = Math.cos(a1), s1 = Math.sin(a1);

            putOvalVert(buf, viewMat, cx, cy, cz, u, v, hw * rIn * c0, hh * rIn * s0, r0c, g0c, b0c, a0c);
            putOvalVert(buf, viewMat, cx, cy, cz, u, v, hw * rOut * w0 * c0, hh * rOut * w0 * s0, r1c, g1c, b1c, a1c);
            putOvalVert(buf, viewMat, cx, cy, cz, u, v, hw * rOut * w1 * c1, hh * rOut * w1 * s1, r1c, g1c, b1c, a1c);

            putOvalVert(buf, viewMat, cx, cy, cz, u, v, hw * rIn * c0, hh * rIn * s0, r0c, g0c, b0c, a0c);
            putOvalVert(buf, viewMat, cx, cy, cz, u, v, hw * rOut * w1 * c1, hh * rOut * w1 * s1, r1c, g1c, b1c, a1c);
            putOvalVert(buf, viewMat, cx, cy, cz, u, v, hw * rIn * c1, hh * rIn * s1, r0c, g0c, b0c, a0c);
        }
        BufferUploader.drawWithShader(buf.end());
    }

    private static void putOvalVert(BufferBuilder buf, Matrix4f mat,
                                    double cx, double cy, double cz,
                                    Vector3d u, Vector3d v, double du, double dv,
                                    float r, float g, float b, float a) {
        buf.vertex(mat,
            (float) (cx + u.x * du + v.x * dv),
            (float) (cy + u.y * du + v.y * dv),
            (float) (cz + u.z * du + v.z * dv)
        ).color(r, g, b, a).endVertex();
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * Math.max(0.0f, Math.min(1.0f, t));
    }
}
