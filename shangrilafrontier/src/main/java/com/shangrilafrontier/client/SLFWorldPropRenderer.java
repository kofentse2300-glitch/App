package com.shangrilafrontier.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.shangrilafrontier.block.CurvedTreeBlock;
import com.shangrilafrontier.block.CurvedTreeBlockEntity;
import com.shangrilafrontier.block.LandmarkBlock;
import com.shangrilafrontier.block.LandmarkBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;

/**
 * Richly UV-textured curved 3D trees and regional landmarks using SLFMeshLib.ATLAS_TEX.
 */
public final class SLFWorldPropRenderer {
    public static final ResourceLocation SMOOTH_TEX = SLFMeshLib.ATLAS_TEX;

    public static class TreeRenderer implements BlockEntityRenderer<CurvedTreeBlockEntity> {
        public TreeRenderer(BlockEntityRendererProvider.Context ctx) {}

        @Override
        public void render(CurvedTreeBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int ov) {
            if (!(be.getBlockState().getBlock() instanceof CurvedTreeBlock tb)) return;
            VertexConsumer vc = buf.getBuffer(RenderType.entitySolid(SLFMeshLib.ATLAS_TEX));
            float t = (be.getLevel() != null ? be.getLevel().getGameTime() + pt : 0f) * 0.045f;
            float sway = (float) Math.sin(t + be.getBlockPos().getX() * 0.31) * 0.16f;
            ps.pushPose();
            ps.translate(0.5, 0.0, 0.5);

            boolean sakura = tb.style == CurvedTreeBlock.TreeStyle.SAKURA;
            boolean great = tb.style == CurvedTreeBlock.TreeStyle.VORPAL_GREAT;
            SLFMeshLib.Mat canopyMat = sakura ? SLFMeshLib.Mat.SAKURA : SLFMeshLib.Mat.LEAVES;
            int barkTint = great ? 0xFFB08E74 : 0xFFC29B84;
            int leafA = sakura ? 0xFFFFFFFF : (great ? 0xFFCDEEC8 : 0xFF9CD4A4);
            int leafB = sakura ? 0xFFFFDCE8 : (great ? 0xFFA4DA9E : 0xFF7CB888);

            // Spreading roots anchored firmly into the clay ground
            for (int r = 0; r < 4; r++) {
                double ang = r * (Math.PI * 0.5) + 0.35;
                float rx = (float) Math.cos(ang), rz = (float) Math.sin(ang);
                SLFMeshLib.bezierCurveTube(vc, ps,
                    new Vector3f(rx * 0.2f, 0.8f, rz * 0.2f),
                    new Vector3f(rx * 0.7f, 0.25f, rz * 0.7f),
                    new Vector3f(rx * 1.45f, -0.05f, rz * 1.45f),
                    0.26f, 0.08f, 6, 7, barkTint, SLFMeshLib.Mat.BARK, light, ov);
            }

            // Sculpted S-curve trunk
            float h = great ? 6.4f : 5.1f;
            SLFMeshLib.bezierCurveTube(vc, ps,
                new Vector3f(0, 0, 0),
                new Vector3f(0.45f, h * 0.45f, 0.18f),
                new Vector3f(-0.18f + sway * 0.35f, h, -0.10f),
                great ? 0.62f : 0.46f, 0.20f, 10, 9, barkTint, SLFMeshLib.Mat.BARK, light, ov);

            // Sweeping primary branches + drooping blossom/leaf clouds
            for (int i = 0; i < 4; i++) {
                double ang = i * (Math.PI * 0.5) + (sakura ? 0.4 : 0.15);
                float bx = (float) Math.cos(ang);
                float bz = (float) Math.sin(ang);
                float tipX = bx * (great ? 2.5f : 2.0f) + sway;
                float tipY = h + (i % 2 == 0 ? 0.45f : -0.15f);
                float tipZ = bz * (great ? 2.5f : 2.0f);
                SLFMeshLib.bezierCurveTube(vc, ps,
                    new Vector3f(bx * 0.15f, h * 0.65f, bz * 0.15f),
                    new Vector3f(bx * 1.15f, h * 0.90f, bz * 1.15f),
                    new Vector3f(tipX, tipY, tipZ),
                    0.20f, 0.06f, 7, 6, barkTint, SLFMeshLib.Mat.BARK, light, ov);
                SLFMeshLib.ellipsoid(vc, ps, tipX, tipY + 0.35f, tipZ,
                    great ? 1.85f : 1.50f, 1.02f, great ? 1.80f : 1.45f, 7, 10,
                    i % 2 == 0 ? leafA : leafB, canopyMat, light, ov);
                // Secondary drooping cluster
                SLFMeshLib.ellipsoid(vc, ps, tipX * 1.18f, tipY - 0.12f, tipZ * 1.18f,
                    0.95f, 0.68f, 0.92f, 5, 8, leafB, canopyMat, light, ov);
            }
            // Lush crown cap
            SLFMeshLib.ellipsoid(vc, ps, sway * 0.65f, h + 1.35f, 0,
                great ? 2.4f : 1.95f, 1.25f, great ? 2.3f : 1.90f, 8, 12,
                leafA, canopyMat, light, ov);

            // Hanging glowing paper lantern under Sakura trees in Firstia / Rabituza
            if (sakura) {
                float lx = 1.15f + sway * 0.5f, ly = h * 0.72f, lz = 0.65f;
                SLFMeshLib.taperedTube(vc, ps, new Vector3f(lx, ly + 0.65f, lz), new Vector3f(lx, ly + 0.25f, lz), 0.025f, 0.025f, 4, 0xFF332828, SLFMeshLib.Mat.CLAY, light, ov);
                SLFMeshLib.ellipsoid(vc, ps, lx, ly, lz, 0.22f, 0.30f, 0.22f, 6, 8, 0xFFFFE4A8, SLFMeshLib.Mat.GOLD, 0xF000F0, ov);
            }
            ps.popPose();
        }

        @Override public int getViewDistance() { return 128; }
    }

    public static class LandmarkRenderer implements BlockEntityRenderer<LandmarkBlockEntity> {
        public LandmarkRenderer(BlockEntityRendererProvider.Context ctx) {}

        @Override
        public void render(LandmarkBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int ov) {
            if (!(be.getBlockState().getBlock() instanceof LandmarkBlock lb)) return;
            VertexConsumer vc = buf.getBuffer(RenderType.entitySolid(SLFMeshLib.ATLAS_TEX));
            float t = (be.getLevel() != null ? be.getLevel().getGameTime() + pt : 0f) * 0.05f;
            ps.pushPose();
            ps.translate(0.5, 0.0, 0.5);

            switch (lb.style) {
                case FIRSTIA_ARCH -> {
                    // Stepped marble plinth base
                    SLFMeshLib.ellipsoid(vc, ps, 0, 0.22f, 0, 6.2f, 0.32f, 3.2f, 5, 14, 0xFFE6DDD2, SLFMeshLib.Mat.STONE, light, ov);
                    // Twin sculpted fluted pillars
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(-4.3f, 0.2f, 0), new Vector3f(-4.0f, 6.6f, 0), 0.85f, 0.62f, 12, 0xFFF2ECE2, SLFMeshLib.Mat.STONE, light, ov);
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(4.3f, 0.2f, 0), new Vector3f(4.0f, 6.6f, 0), 0.85f, 0.62f, 12, 0xFFF2ECE2, SLFMeshLib.Mat.STONE, light, ov);
                    // Gold pillar collars
                    SLFMeshLib.ellipsoid(vc, ps, -4.0f, 6.6f, 0, 0.88f, 0.22f, 0.88f, 5, 10, 0xFFFFDF84, SLFMeshLib.Mat.GOLD, light, ov);
                    SLFMeshLib.ellipsoid(vc, ps, 4.0f, 6.6f, 0, 0.88f, 0.22f, 0.88f, 5, 10, 0xFFFFDF84, SLFMeshLib.Mat.GOLD, light, ov);
                    // Grand sweeping stone arch + inner gold crest ring
                    ps.pushPose();
                    ps.translate(0, 6.5, 0);
                    SLFMeshLib.arch(vc, ps, 4.2f, 4.2f, 0.65f, 18, 10, 0xFFF2ECE2, SLFMeshLib.Mat.STONE, light, ov);
                    SLFMeshLib.arch(vc, ps, 3.45f, 3.45f, 0.14f, 18, 6, 0xFFFFDF84, SLFMeshLib.Mat.GOLD, light, ov);
                    ps.popPose();
                    // Sculpted Fountain Basin + swirling cyan water surface
                    SLFMeshLib.ellipsoid(vc, ps, 0, 0.55f, 2.5f, 2.5f, 0.48f, 2.5f, 6, 14, 0xFFE6DED2, SLFMeshLib.Mat.STONE, light, ov);
                    SLFMeshLib.ellipsoid(vc, ps, 0, 0.92f, 2.5f, 2.0f, 0.14f, 2.0f, 5, 12, 0xFF8CEEFF, SLFMeshLib.Mat.CRYSTAL, 0xF000F0, ov);
                    // Floating rotating Firstia Crystal + orbital rune ring
                    float fy = 2.9f + (float) Math.sin(t) * 0.28f;
                    ps.pushPose();
                    ps.translate(0, fy, 2.5);
                    ps.mulPose(Axis.YP.rotationDegrees(t * 28f));
                    SLFMeshLib.ellipsoid(vc, ps, 0, 0, 0, 0.52f, 1.05f, 0.52f, 6, 8, 0xFFB8F8FF, SLFMeshLib.Mat.CRYSTAL, 0xF000F0, ov);
                    ps.mulPose(Axis.XP.rotationDegrees(62f));
                    SLFMeshLib.ring(vc, ps, 1.15f, 1.15f, 0.06f, 18, 6, 0xFFFFE696, SLFMeshLib.Mat.GOLD, 0xF000F0, ov);
                    ps.popPose();
                }
                case SECONDIL_GATE -> {
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(-3.8f, 0, 0), new Vector3f(-3.5f, 6.8f, 0), 0.65f, 0.48f, 10, 0xFFAA8468, SLFMeshLib.Mat.BARK, light, ov);
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(3.8f, 0, 0), new Vector3f(3.5f, 6.8f, 0), 0.65f, 0.48f, 10, 0xFFAA8468, SLFMeshLib.Mat.BARK, light, ov);
                    SLFMeshLib.arch(vc, ps, 4.6f, 2.4f, 0.58f, 16, 8, 0xFF8E725E, SLFMeshLib.Mat.STONE, light, ov);
                    SLFMeshLib.ellipsoid(vc, ps, 0, 7.2f, 0, 5.4f, 1.05f, 1.9f, 6, 12, 0xFF7CA692, SLFMeshLib.Mat.LEAVES, light, ov);
                    // Hanging marsh lantern
                    SLFMeshLib.ellipsoid(vc, ps, 0, 5.6f, 0, 0.35f, 0.42f, 0.35f, 6, 8, 0xFFB0FFD8, SLFMeshLib.Mat.RUNE_CYAN, 0xF000F0, ov);
                }
                case THIRDREMA_SPIRE -> {
                    SLFMeshLib.ellipsoid(vc, ps, 0, 0.4f, 0, 3.8f, 0.5f, 3.8f, 5, 12, 0xFFE6D4B8, SLFMeshLib.Mat.STONE, light, ov);
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(0, 0.5f, 0), new Vector3f(0, 12.8f, 0), 1.9f, 0.38f, 12, 0xFFEDE0CA, SLFMeshLib.Mat.STONE, light, ov);
                    ps.pushPose();
                    ps.translate(0, 9.2, 0);
                    ps.mulPose(Axis.YP.rotationDegrees(t * 20f));
                    SLFMeshLib.ring(vc, ps, 2.6f, 2.6f, 0.14f, 20, 6, 0xFFFFD878, SLFMeshLib.Mat.GOLD, 0xF000F0, ov);
                    ps.popPose();
                    SLFMeshLib.ellipsoid(vc, ps, 0, 13.4f, 0, 0.72f, 1.45f, 0.72f, 6, 8, 0xFF9AF0FF, SLFMeshLib.Mat.CRYSTAL, 0xF000F0, ov);
                }
                case RABITUZA_TORII -> {
                    // Iconic Crimson Rabituza Torii Gate
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(-3.8f, 0, 0), new Vector3f(-3.4f, 7.6f, 0), 0.56f, 0.42f, 10, 0xFFE03E42, SLFMeshLib.Mat.LACQUER, light, ov);
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(3.8f, 0, 0), new Vector3f(3.4f, 7.6f, 0), 0.56f, 0.42f, 10, 0xFFE03E42, SLFMeshLib.Mat.LACQUER, light, ov);
                    // Black stone bases
                    SLFMeshLib.ellipsoid(vc, ps, -3.8f, 0.45f, 0, 0.72f, 0.55f, 0.72f, 5, 10, 0xFF3E3844, SLFMeshLib.Mat.STONE, light, ov);
                    SLFMeshLib.ellipsoid(vc, ps, 3.8f, 0.45f, 0, 0.72f, 0.55f, 0.72f, 5, 10, 0xFF3E3844, SLFMeshLib.Mat.STONE, light, ov);
                    // Curved Kasagi upper beam + dark cap
                    SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(-5.8f, 8.3f, 0), new Vector3f(0, 7.2f, 0), new Vector3f(5.8f, 8.3f, 0), 0.48f, 0.48f, 12, 8, 0xFFEA4C4E, SLFMeshLib.Mat.LACQUER, light, ov);
                    SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(-6.0f, 8.7f, 0), new Vector3f(0, 7.6f, 0), new Vector3f(6.0f, 8.7f, 0), 0.24f, 0.24f, 12, 6, 0xFF28222C, SLFMeshLib.Mat.STONE, light, ov);
                    SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(-4.5f, 6.0f, 0), new Vector3f(0, 5.7f, 0), new Vector3f(4.5f, 6.0f, 0), 0.30f, 0.30f, 10, 8, 0xFFE03E42, SLFMeshLib.Mat.LACQUER, light, ov);
                    // Golden Rabituza crest plaque + hanging glowing lanterns
                    SLFMeshLib.box(vc, ps, 0, 6.8f, 0.1f, 0.58f, 0.78f, 0.14f, 0xFFFFDA74, SLFMeshLib.Mat.GOLD, 0xF000F0, ov);
                    SLFMeshLib.ellipsoid(vc, ps, -2.5f, 4.9f, 0.3f, 0.32f, 0.45f, 0.32f, 6, 8, 0xFFFFE6A8, SLFMeshLib.Mat.GOLD, 0xF000F0, ov);
                    SLFMeshLib.ellipsoid(vc, ps, 2.5f, 4.9f, 0.3f, 0.32f, 0.45f, 0.32f, 6, 8, 0xFFFFE6A8, SLFMeshLib.Mat.GOLD, 0xF000F0, ov);
                    // Swirling Rabituza portal disc between the pillars
                    ps.pushPose();
                    ps.translate(0, 3.3f, -0.05f);
                    ps.mulPose(Axis.ZP.rotationDegrees(t * 22f));
                    SLFMeshLib.ring(vc, ps, 2.1f, 2.4f, 0.08f, 20, 6, 0xFFFFC86A, SLFMeshLib.Mat.RUNE_CYAN, 0xF000F0, ov);
                    ps.popPose();
                }
                case GRAVEYARD_MEMORIAL -> {
                    SLFMeshLib.ellipsoid(vc, ps, 0, 0.55f, 0, 4.6f, 0.58f, 4.6f, 5, 14, 0xFF707484, SLFMeshLib.Mat.STONE, light, ov);
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(0, 0.55f, 0), new Vector3f(0, 4.6f, 0), 1.05f, 0.52f, 10, 0xFF8C92A4, SLFMeshLib.Mat.STONE, light, ov);
                    // Giant embedded Clear Sky memorial blade + glowing cyan ring
                    SLFMeshLib.beveledBlade(vc, ps,
                        new Vector3f(0, 4.4f, 0),
                        new Vector3f(0.18f, 6.8f, 0),
                        new Vector3f(0.45f, 9.2f, 0),
                        0.48f, 0.62f, 0.14f, 10, 0xFFB8E8FF, 0xFFFFFFFF, SLFMeshLib.Mat.STEEL, 0xF000F0, ov);
                    ps.pushPose();
                    ps.translate(0, 4.8f, 0);
                    ps.mulPose(Axis.XP.rotationDegrees(82f));
                    ps.mulPose(Axis.ZP.rotationDegrees(t * 16f));
                    SLFMeshLib.ring(vc, ps, 3.2f, 3.2f, 0.08f, 22, 6, 0xFF7CD4FF, SLFMeshLib.Mat.RUNE_CYAN, 0xF000F0, ov);
                    ps.popPose();
                }
            }
            ps.popPose();
        }

        @Override public int getViewDistance() { return 180; }
    }

    private SLFWorldPropRenderer() {}
}
