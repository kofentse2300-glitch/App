package com.godshand.client.model;

import com.godshand.client.ClientState;
import com.godshand.client.fx.MeshPrimitives;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * High-detail articulated 3D celestial gauntlet built from sculpted beveled obsidian armor,
 * gilded trim plates, serrated forearm fins, orbiting astrolabe halos, a pulsing singularity
 * core gem, and 5 articulated 3-joint talon fingers with smooth combat pose animations.
 */
public final class GodsHandModel {
    private GodsHandModel() {}

    public static void render(PoseStack poseStack, float timeSec, boolean leftHand, boolean isInHand) {
        poseStack.pushPose();
        if (leftHand) {
            poseStack.scale(-1.0f, 1.0f, 1.0f);
        }

        // Resolve animation channels from ClientState
        float asteroidAmt = isInHand ? ClientState.getAsteroidAnimWeight() : 0.0f;
        float bloodAmt = isInHand ? ClientState.getBloodAnimWeight() : 0.0f;
        float fingerCurl = 0.22f + Mth.sin(timeSec * 2.1f) * 0.07f;
        float thumbCurl = 0.20f + Mth.sin(timeSec * 2.1f + 0.5f) * 0.06f;
        float fingerSpread = 0.05f;
        float pulse = 0.65f + 0.35f * Mth.sin(timeSec * 3.8f);

        // Energy color blends seamlessly from celestial gold -> molten amber (R) or crimson (G)
        float er = 1.0f;
        float eg = 0.78f;
        float eb = 0.26f;

        if (asteroidAmt > 0.01f) {
            float p = ClientState.getAsteroidAnimPhase();
            if (p < 0.35f) {
                float open = p / 0.35f;
                fingerCurl = Mth.lerp(open, fingerCurl, -0.25f);
                fingerSpread = Mth.lerp(open, fingerSpread, 0.24f);
            } else {
                float clench = Math.min(1.0f, (p - 0.35f) / 0.2f);
                fingerCurl = Mth.lerp(clench, -0.25f, 1.38f);
                thumbCurl = Mth.lerp(clench, 0.1f, 1.15f);
                fingerSpread = Mth.lerp(clench, 0.24f, 0.02f);
            }
            eg = Mth.lerp(asteroidAmt, eg, 0.42f);
            eb = Mth.lerp(asteroidAmt, eb, 0.12f);
            pulse = 1.0f;
        }

        if (bloodAmt > 0.01f) {
            float p = ClientState.getBloodAnimPhase();
            if (p < 0.85f) {
                float claw = Math.min(1.0f, p / 0.4f);
                fingerCurl = Mth.lerp(claw, fingerCurl, 0.58f + Mth.sin(timeSec * 11.0f) * 0.08f);
                fingerSpread = Mth.lerp(claw, fingerSpread, 0.22f);
            } else {
                float snap = Math.min(1.0f, (p - 0.85f) / 0.1f);
                fingerCurl = Mth.lerp(snap, 0.58f, 1.48f);
                thumbCurl = Mth.lerp(snap, 0.4f, 1.2f);
                fingerSpread = 0.0f;
            }
            er = Mth.lerp(bloodAmt, er, 1.0f);
            eg = Mth.lerp(bloodAmt, eg, 0.06f);
            eb = Mth.lerp(bloodAmt, eb, 0.14f);
            pulse = 0.85f + 0.15f * Mth.sin(timeSec * 16.0f);
        }

        // Solid armor pass
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        MeshPrimitives.useAlphaBlend();

        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f m = poseStack.last().pose();

        // Color palette: dark obsidian-titanium, aged royal gold, secondary bronze
        float or = 0.11f, og = 0.11f, ob = 0.14f;
        float dr = 0.07f, dg = 0.07f, db = 0.09f;
        float gr = 0.88f, gg = 0.68f, gb = 0.26f;
        float br = 0.54f, bg = 0.39f, bb = 0.16f;

        // 1. Sculpted Forearm Vambrace (tapered armored sleeve)
        MeshPrimitives.drawTaperedBox(buf, m,
                -0.165f, -0.155f, 0.165f, 0.155f, -0.44f,
                -0.140f, -0.125f, 0.140f, 0.125f, -0.10f,
                or, og, ob, 1.0f);
        // Side armor plates
        MeshPrimitives.drawSolidBox(buf, m, -0.185f, -0.39f, -0.09f, -0.135f, -0.13f, 0.09f, dr, dg, db, 1.0f);
        MeshPrimitives.drawSolidBox(buf, m, 0.135f, -0.39f, -0.09f, 0.185f, -0.13f, 0.09f, dr, dg, db, 1.0f);
        // Gilded trim bands around vambrace
        MeshPrimitives.drawSolidBox(buf, m, -0.178f, -0.445f, -0.168f, 0.178f, -0.41f, 0.168f, gr, gg, gb, 1.0f);
        MeshPrimitives.drawSolidBox(buf, m, -0.152f, -0.145f, -0.138f, 0.152f, -0.105f, 0.138f, gr, gg, gb, 1.0f);
        // Dorsal spine ridge + recessed energy seam
        MeshPrimitives.drawSolidBox(buf, m, -0.055f, -0.40f, 0.12f, 0.055f, -0.11f, 0.175f, gr, gg, gb, 1.0f);
        MeshPrimitives.drawSolidBox(buf, m, -0.022f, -0.39f, 0.155f, 0.022f, -0.11f, 0.188f, er, eg, eb, 0.95f * pulse);
        // Ventral armored keel
        MeshPrimitives.drawSolidBox(buf, m, -0.075f, -0.38f, -0.168f, 0.075f, -0.12f, -0.12f, br, bg, bb, 1.0f);

        // 2. Serrated Angled Forearm Fins (left, right, dorsal wing-crest)
        for (int side : new int[]{-1, 1}) {
            poseStack.pushPose();
            poseStack.translate(side * 0.17f, -0.28f, 0.0f);
            poseStack.mulPose(Axis.ZP.rotationDegrees(side * -22.0f));
            Matrix4f fm = poseStack.last().pose();
            MeshPrimitives.drawTaperedBox(buf, fm,
                    -0.018f, -0.095f, 0.018f, 0.085f, -0.22f,
                    -0.008f, -0.03f, 0.008f, 0.03f, 0.12f,
                    or, og, ob, 1.0f);
            MeshPrimitives.drawTaperedBox(buf, fm,
                    -0.022f, -0.099f, 0.022f, -0.068f, -0.21f,
                    -0.012f, -0.035f, 0.012f, -0.005f, 0.13f,
                    gr, gg, gb, 1.0f);
            poseStack.popPose();
        }
        // Dorsal flared crest
        poseStack.pushPose();
        poseStack.translate(0.0f, -0.26f, 0.165f);
        poseStack.mulPose(Axis.XP.rotationDegrees(-18.0f));
        Matrix4f cm = poseStack.last().pose();
        MeshPrimitives.drawTaperedBox(buf, cm,
                -0.045f, -0.02f, 0.045f, 0.03f, -0.17f,
                -0.015f, -0.01f, 0.015f, 0.015f, 0.14f,
                gr, gg, gb, 1.0f);
        poseStack.popPose();

        // 3. Sculpted Wrist Cuff Joint (beveled articulated collar)
        MeshPrimitives.drawTaperedBox(buf, m,
                -0.142f, -0.125f, 0.142f, 0.125f, -0.105f,
                -0.172f, -0.105f, 0.172f, 0.105f, -0.01f,
                dr, dg, db, 1.0f);
        MeshPrimitives.drawSolidBox(buf, m, -0.168f, -0.065f, -0.115f, 0.168f, -0.040f, 0.115f, er, eg, eb, 0.9f * pulse);

        // 4. Layered Palm Chassis & Dorsal Plate
        MeshPrimitives.drawTaperedBox(buf, m,
                -0.175f, -0.088f, 0.175f, 0.095f, -0.01f,
                -0.195f, -0.072f, 0.195f, 0.088f, 0.24f,
                or, og, ob, 1.0f);
        // Sculpted golden palm frame
        MeshPrimitives.drawSolidBox(buf, m, -0.20f, 0.00f, 0.070f, 0.20f, 0.038f, 0.118f, gr, gg, gb, 1.0f);
        MeshPrimitives.drawSolidBox(buf, m, -0.208f, 0.195f, -0.078f, 0.208f, 0.252f, 0.112f, gr, gg, gb, 1.0f);
        // Outer lateral palm guards
        MeshPrimitives.drawSolidBox(buf, m, -0.208f, 0.02f, -0.065f, -0.168f, 0.22f, 0.095f, br, bg, bb, 1.0f);
        MeshPrimitives.drawSolidBox(buf, m, 0.168f, 0.02f, -0.065f, 0.208f, 0.22f, 0.095f, br, bg, bb, 1.0f);
        // Inner palm dark grip ridges
        MeshPrimitives.drawSolidBox(buf, m, -0.14f, 0.05f, -0.098f, 0.14f, 0.19f, -0.065f, dr, dg, db, 1.0f);
        // glowing energy veins running to knuckles
        for (int k = -1; k <= 1; k++) {
            float vx = k * 0.092f;
            MeshPrimitives.drawSolidBox(buf, m, vx - 0.011f, 0.13f, 0.086f, vx + 0.011f, 0.225f, 0.106f,
                    er, eg, eb, 0.92f * pulse);
        }

        // 5. Knuckle Crown Spikes (4 regal armored peaks across knuckles)
        float[] fxPositions = {-0.142f, -0.048f, 0.048f, 0.142f};
        for (int i = 0; i < 4; i++) {
            float kx = fxPositions[i];
            MeshPrimitives.drawTaperedBox(buf, m,
                    kx - 0.036f, 0.065f, kx + 0.036f, 0.125f, 0.20f,
                    kx - 0.010f, 0.095f, kx + 0.010f, 0.138f, 0.285f,
                    gr, gg, gb, 1.0f);
        }

        // 6. Articulated 3-Joint Fingers (index, middle, ring, pinky)
        float[] fingerLens = {0.115f, 0.132f, 0.120f, 0.094f};
        float[] fingerWidths = {0.033f, 0.035f, 0.033f, 0.029f};
        float[] curlOffset = {0.0f, 0.05f, 0.11f, 0.18f};
        for (int i = 0; i < 4; i++) {
            float spread = (i - 1.5f) * fingerSpread * 35.0f;
            drawFinger(poseStack, buf, fxPositions[i], 0.238f, 0.012f,
                    fingerWidths[i], fingerLens[i],
                    fingerCurl + curlOffset[i], spread,
                    or, og, ob, gr, gg, gb, er, eg, eb, pulse);
        }

        // 7. Articulated Opposable Thumb
        poseStack.pushPose();
        poseStack.translate(-0.195f, 0.095f, -0.015f);
        poseStack.mulPose(Axis.ZP.rotationDegrees(46.0f));
        poseStack.mulPose(Axis.YP.rotationDegrees(-28.0f));
        drawFinger(poseStack, buf, 0.0f, 0.0f, 0.0f,
                0.038f, 0.095f, thumbCurl + 0.15f, 0.0f,
                or, og, ob, gr, gg, gb, er, eg, eb, pulse);
        poseStack.popPose();

        // 8. Dorsal Singularity Core Gem & Bezel
        poseStack.pushPose();
        poseStack.translate(0.0f, 0.118f, 0.112f);
        poseStack.mulPose(Axis.ZP.rotationDegrees(timeSec * 48.0f));
        poseStack.mulPose(Axis.YP.rotationDegrees(timeSec * 36.0f));
        MeshPrimitives.drawOctahedron(buf, poseStack.last().pose(), 0.068f * (0.94f + 0.08f * pulse),
                er, eg, eb, 1.0f);
        poseStack.popPose();

        // Inner palm energy lens
        poseStack.pushPose();
        poseStack.translate(0.0f, 0.115f, -0.105f);
        poseStack.mulPose(Axis.ZP.rotationDegrees(-timeSec * 62.0f));
        MeshPrimitives.drawOctahedron(buf, poseStack.last().pose(), 0.052f * (0.94f + 0.1f * pulse),
                er, eg, eb, 1.0f);
        poseStack.popPose();

        // 9. Orbiting Dual Celestial Astrolabe Halos around wrist/forearm
        poseStack.pushPose();
        poseStack.translate(0.0f, -0.08f, 0.0f);
        poseStack.mulPose(Axis.XP.rotationDegrees(18.0f + Mth.sin(timeSec * 1.4f) * 8.0f));
        poseStack.mulPose(Axis.YP.rotationDegrees(timeSec * 55.0f));
        MeshPrimitives.drawTorus(buf, poseStack.last().pose(), 0.285f, 0.012f, 28, 6, gr, gg, gb, 0.96f);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.translate(0.0f, -0.08f, 0.0f);
        poseStack.mulPose(Axis.ZP.rotationDegrees(-24.0f));
        poseStack.mulPose(Axis.XP.rotationDegrees(-14.0f));
        poseStack.mulPose(Axis.YP.rotationDegrees(-timeSec * 78.0f));
        MeshPrimitives.drawTorus(buf, poseStack.last().pose(), 0.345f, 0.008f, 28, 6, er, eg, eb, 0.85f * pulse);
        poseStack.popPose();

        tess.end();

        // Additive energy halo around core gem & palm
        MeshPrimitives.useAdditiveBlend();
        RenderSystem.depthMask(false);
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        poseStack.pushPose();
        poseStack.translate(0.0f, 0.118f, 0.118f);
        poseStack.mulPose(Axis.YP.rotationDegrees(timeSec * 90.0f));
        MeshPrimitives.drawOctahedron(buf, poseStack.last().pose(), 0.095f * (0.95f + 0.16f * pulse), er, eg, eb, 0.38f);
        poseStack.popPose();
        tess.end();

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        MeshPrimitives.useAlphaBlend();
        poseStack.popPose();
    }

    private static void drawFinger(PoseStack poseStack, BufferBuilder buf,
                                   float x, float y, float z,
                                   float halfW, float len,
                                   float curlRad, float spreadDeg,
                                   float or, float og, float ob,
                                   float gr, float gg, float gb,
                                   float er, float eg, float eb, float pulse) {
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.mulPose(Axis.ZP.rotationDegrees(spreadDeg));

        // Segment 1: Proximal phalanx
        poseStack.mulPose(Axis.XP.rotation(-curlRad * 0.75f));
        float l1 = len * 0.92f;
        Matrix4f m1 = poseStack.last().pose();
        MeshPrimitives.drawTaperedBox(buf, m1,
                -halfW, -halfW * 0.9f, halfW, halfW, 0.0f,
                -halfW * 0.88f, -halfW * 0.8f, halfW * 0.88f, halfW * 0.92f, l1,
                or, og, ob, 1.0f);
        // Gold knuckle ring
        MeshPrimitives.drawSolidBox(buf, m1, -halfW * 1.08f, l1 - 0.022f, -halfW * 0.96f,
                halfW * 1.08f, l1 + 0.014f, halfW * 1.08f, gr, gg, gb, 1.0f);

        // Segment 2: Intermediate phalanx
        poseStack.translate(0.0f, l1, 0.0f);
        poseStack.mulPose(Axis.XP.rotation(-curlRad * 0.95f));
        float l2 = len * 0.78f;
        float w2 = halfW * 0.84f;
        Matrix4f m2 = poseStack.last().pose();
        MeshPrimitives.drawTaperedBox(buf, m2,
                -w2, -w2 * 0.85f, w2, w2 * 0.95f, 0.0f,
                -w2 * 0.82f, -w2 * 0.72f, w2 * 0.82f, w2 * 0.85f, l2,
                or, og, ob, 1.0f);
        // Glowing seam along dorsal finger plate
        MeshPrimitives.drawSolidBox(buf, m2, -w2 * 0.3f, 0.01f, w2 * 0.75f,
                w2 * 0.3f, l2 * 0.85f, w2 * 1.05f, er, eg, eb, 0.9f * pulse);

        // Segment 3: Razor Talon Tip
        poseStack.translate(0.0f, l2, 0.0f);
        poseStack.mulPose(Axis.XP.rotation(-curlRad * 0.8f));
        float l3 = len * 0.72f;
        float w3 = halfW * 0.72f;
        Matrix4f m3 = poseStack.last().pose();
        MeshPrimitives.drawTaperedBox(buf, m3,
                -w3, -w3 * 0.75f, w3, w3 * 0.85f, 0.0f,
                -w3 * 0.16f, -w3 * 0.35f, w3 * 0.16f, w3 * 0.2f, l3,
                gr, gg, gb, 1.0f);

        poseStack.popPose();
    }
}
