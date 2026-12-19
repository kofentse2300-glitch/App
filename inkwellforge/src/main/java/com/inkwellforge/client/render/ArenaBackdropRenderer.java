package com.inkwellforge.client.render;

import com.inkwellforge.InkwellForgeMod;
import com.inkwellforge.client.hud.InkwellClientState;
import com.inkwellforge.core.BossType;
import com.inkwellforge.core.ParallaxMath;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Draws a grand, lush 3D multi-layered parallax theater backdrop directly behind
 * the boss inside the inkwellforge:inkwell_arena dimension so the arena feels alive!
 */
public final class ArenaBackdropRenderer {
    private static final ResourceLocation WHITE = new ResourceLocation(InkwellForgeMod.MOD_ID, "textures/backdrop/white.png");

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        if (!InkwellClientState.inArena) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        BossType boss = InkwellClientState.activeBoss;
        int cx = boss.getArenaOffsetX();
        float playerOffset = (float) (mc.player.getX() - cx);
        float t = InkwellClientState.stageTime;

        Vec3 camPos = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        pose.pushPose();
        pose.translate(-camPos.x, -camPos.y, -camPos.z);

        // Layer 0: Vintage sky backdrop wall behind stage (z = -18)
        int skyHex = boss.getSkyTint();
        int sr = (skyHex >> 16) & 0xFF, sg = (skyHex >> 8) & 0xFF, sb = skyHex & 0xFF;
        drawSolidQuad(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE)),
                cx - 42, 68, -18.0f, cx + 42, 118, sr, sg, sb, 255);

        // Rotating warm sunburst rays behind center of stage (z = -16.5)
        pose.pushPose();
        pose.translate(cx, 90.0, -16.5);
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(t * 7.5f));
        VertexConsumer rayVc = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
        int acc = boss.getTrimColor();
        int rr = (acc >> 16) & 0xFF, rg = (acc >> 8) & 0xFF, rb = acc & 0xFF;
        for (int i = 0; i < 12; i++) {
            float a1 = (float) (Math.PI * 2.0 * i / 12.0);
            float a2 = a1 + 0.16f;
            float rad = 36.0f;
            Matrix4f m = pose.last().pose();
            Matrix3f n = pose.last().normal();
            rayVc.vertex(m, 0, 0, 0).color(rr, rg, rb, 52).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(n, 0, 0, 1).endVertex();
            rayVc.vertex(m, (float) Math.cos(a1) * rad, (float) Math.sin(a1) * rad, 0).color(rr, rg, rb, 10).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(n, 0, 0, 1).endVertex();
            rayVc.vertex(m, (float) Math.cos(a2) * rad, (float) Math.sin(a2) * rad, 0).color(rr, rg, rb, 10).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(n, 0, 0, 1).endVertex();
            rayVc.vertex(m, 0, 0, 0).color(rr, rg, rb, 52).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(n, 0, 0, 1).endVertex();
        }
        pose.popPose();

        // Layer 1: Painted Far Horizon Parallax Wall (z = -12, scrolls 0.16x)
        ResourceLocation farTex = new ResourceLocation(InkwellForgeMod.MOD_ID,
                "textures/backdrop/" + boss.getId() + "_far.png");
        float farU = ParallaxMath.computeScrollOffset(playerOffset * 0.6f + t * 0.4f, 1, 16.0f) / 16.0f;
        drawTexturedQuad(pose, buffers.getBuffer(RenderType.entityTranslucent(farTex)),
                cx - 38, 72, -12.0f, cx + 38, 106, farU, farU + 2.0f, 255);

        // Layer 2: Painted Midground Architecture Parallax Wall (z = -6.5, scrolls 0.36x)
        ResourceLocation midTex = new ResourceLocation(InkwellForgeMod.MOD_ID,
                "textures/backdrop/" + boss.getId() + "_mid.png");
        float midU = ParallaxMath.computeScrollOffset(playerOffset * 1.1f + t * 0.2f, 2, 16.0f) / 16.0f;
        drawTexturedQuad(pose, buffers.getBuffer(RenderType.entityTranslucent(midTex)),
                cx - 36, 75, -6.5f, cx + 36, 102, midU, midU + 2.0f, 245);

        // Layer 3: Theatrical deep-crimson velvet side curtains framing stage edges (z = -2.2)
        drawSolidQuad(pose, buffers.getBuffer(RenderType.entityTranslucent(WHITE)),
                cx - 21.5f, 76, -2.2f, cx - 16.2f, 104, 118, 22, 34, 245);
        drawSolidQuad(pose, buffers.getBuffer(RenderType.entityTranslucent(WHITE)),
                cx + 16.2f, 76, -2.2f, cx + 21.5f, 104, 118, 22, 34, 245);
        // Overhead velvet proscenium valance
        drawSolidQuad(pose, buffers.getBuffer(RenderType.entityTranslucent(WHITE)),
                cx - 21.5f, 97.5f, -2.1f, cx + 21.5f, 104.5f, 104, 18, 30, 245);

        buffers.endBatch();
        pose.popPose();
    }

    private static void drawSolidQuad(PoseStack pose, VertexConsumer vc,
                                      float x1, float y1, float z, float x2, float y2,
                                      int r, int g, int b, int a) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        vc.vertex(m, x1, y1, z).color(r, g, b, a).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(n, 0, 0, 1).endVertex();
        vc.vertex(m, x2, y1, z).color(r, g, b, a).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(n, 0, 0, 1).endVertex();
        vc.vertex(m, x2, y2, z).color(r, g, b, a).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(n, 0, 0, 1).endVertex();
        vc.vertex(m, x1, y2, z).color(r, g, b, a).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(n, 0, 0, 1).endVertex();
    }

    private static void drawTexturedQuad(PoseStack pose, VertexConsumer vc,
                                         float x1, float y1, float z, float x2, float y2,
                                         float u1, float u2, int a) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        vc.vertex(m, x1, y1, z).color(255, 255, 255, a).uv(u1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(n, 0, 0, 1).endVertex();
        vc.vertex(m, x2, y1, z).color(255, 255, 255, a).uv(u2, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(n, 0, 0, 1).endVertex();
        vc.vertex(m, x2, y2, z).color(255, 255, 255, a).uv(u2, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(n, 0, 0, 1).endVertex();
        vc.vertex(m, x1, y2, z).color(255, 255, 255, a).uv(u1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(n, 0, 0, 1).endVertex();
    }

    private ArenaBackdropRenderer() {}
}
