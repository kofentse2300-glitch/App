package com.shangrilafrontier.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.shangrilafrontier.ShangriLaFrontierMod;
import com.shangrilafrontier.block.CurvedTreeBlock;
import com.shangrilafrontier.block.CurvedTreeBlockEntity;
import com.shangrilafrontier.block.LandmarkBlock;
import com.shangrilafrontier.block.LandmarkBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;

public final class SLFWorldPropRenderer {
    public static final ResourceLocation SMOOTH_TEX = new ResourceLocation(ShangriLaFrontierMod.MOD_ID, "textures/entity/smooth_clay.png");

    public static class TreeRenderer implements BlockEntityRenderer<CurvedTreeBlockEntity> {
        public TreeRenderer(BlockEntityRendererProvider.Context ctx) {}

        @Override
        public void render(CurvedTreeBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
            if (!(be.getBlockState().getBlock() instanceof CurvedTreeBlock tb)) return;
            VertexConsumer vc = buf.getBuffer(RenderType.entitySolid(SMOOTH_TEX));
            float t = (be.getLevel() != null ? be.getLevel().getGameTime() + pt : 0f) * 0.04f;
            float sway = (float) Math.sin(t + be.getBlockPos().getX() * 0.3) * 0.14f;
            ps.pushPose();
            ps.translate(0.5, 0.0, 0.5);

            int bark = tb.style == CurvedTreeBlock.TreeStyle.VORPAL_GREAT ? 0xFF6B5241 : 0xFF7B5B4A;
            int leafA = tb.style == CurvedTreeBlock.TreeStyle.SAKURA ? 0xFFF2B6C8
                : (tb.style == CurvedTreeBlock.TreeStyle.VORPAL_GREAT ? 0xFF4F8E62 : 0xFF3E6F4E);
            int leafB = tb.style == CurvedTreeBlock.TreeStyle.SAKURA ? 0xFFFFD6E4
                : (tb.style == CurvedTreeBlock.TreeStyle.VORPAL_GREAT ? 0xFF7BB87D : 0xFF619465);

            float h = tb.style == CurvedTreeBlock.TreeStyle.VORPAL_GREAT ? 9.0f : 6.4f;
            float rBase = tb.style == CurvedTreeBlock.TreeStyle.VORPAL_GREAT ? 0.95f : 0.62f;

            SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(0, 0, 0), new Vector3f(0.45f, h * 0.45f, -0.25f),
                new Vector3f(sway * 0.4f, h * 0.85f, sway * 0.2f), rBase, rBase * 0.35f, 8, 8, bark, light, OverlayTexture.NO_OVERLAY);

            for (int i = 0; i < 4; i++) {
                float ang = i * 1.57f + 0.4f;
                float bx = (float) Math.cos(ang) * (h * 0.45f);
                float bz = (float) Math.sin(ang) * (h * 0.45f);
                Vector3f bStart = new Vector3f(0, h * 0.62f, 0);
                Vector3f bMid = new Vector3f(bx * 0.55f, h * 0.86f, bz * 0.55f);
                Vector3f bEnd = new Vector3f(bx + sway, h * 0.78f + (i % 2) * 0.8f, bz + sway * 0.5f);
                SLFMeshLib.bezierCurveTube(vc, ps, bStart, bMid, bEnd, rBase * 0.3f, 0.12f, 5, 6, bark, light, OverlayTexture.NO_OVERLAY);
                SLFMeshLib.ellipsoid(vc, ps, bEnd.x, bEnd.y + 0.4f, bEnd.z, h * 0.30f, h * 0.18f, h * 0.28f, 6, 8, i % 2 == 0 ? leafA : leafB, light, OverlayTexture.NO_OVERLAY);
            }
            SLFMeshLib.ellipsoid(vc, ps, sway, h + 0.3f, sway * 0.3f, h * 0.40f, h * 0.22f, h * 0.38f, 7, 10, leafB, light, OverlayTexture.NO_OVERLAY);
            ps.popPose();
        }

        @Override public int getViewDistance() { return 128; }
    }

    public static class LandmarkRenderer implements BlockEntityRenderer<LandmarkBlockEntity> {
        public LandmarkRenderer(BlockEntityRendererProvider.Context ctx) {}

        @Override
        public void render(LandmarkBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
            if (!(be.getBlockState().getBlock() instanceof LandmarkBlock lb)) return;
            VertexConsumer vc = buf.getBuffer(RenderType.entitySolid(SMOOTH_TEX));
            float t = (be.getLevel() != null ? be.getLevel().getGameTime() + pt : 0f) * 0.05f;
            ps.pushPose();
            ps.translate(0.5, 0.0, 0.5);

            switch (lb.style) {
                case FIRSTIA_ARCH -> {
                    SLFMeshLib.arch(vc, ps, 5.2f, 7.6f, 0.65f, 16, 8, 0xFFE6DED2, light, overlay);
                    SLFMeshLib.arch(vc, ps, 4.1f, 6.4f, 0.28f, 14, 6, 0xFF77B6E8, light, overlay);
                    SLFMeshLib.ellipsoid(vc, ps, 0, 0.35f, 0, 3.2f, 0.35f, 3.2f, 5, 12, 0xFFCFC7BC, light, overlay);
                    SLFMeshLib.ellipsoid(vc, ps, 0, 0.6f, 0, 2.3f, 0.16f, 2.3f, 4, 12, 0xFF5DCBFF, light, overlay);
                    SLFMeshLib.ellipsoid(vc, ps, 0, 2.8f + (float) Math.sin(t) * 0.25f, 0, 0.45f, 0.85f, 0.45f, 6, 8, 0xFF8BE8FF, light, overlay);
                }
                case SECONDIL_GATE -> {
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(-3.8f, 0, 0), new Vector3f(-3.5f, 6.5f, 0), 0.55f, 0.42f, 8, 0xFF7D583F, light, overlay);
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(3.8f, 0, 0), new Vector3f(3.5f, 6.5f, 0), 0.55f, 0.42f, 8, 0xFF7D583F, light, overlay);
                    SLFMeshLib.arch(vc, ps, 4.6f, 2.2f, 0.55f, 14, 8, 0xFF5E4332, light, overlay);
                    ps.pushPose();
                    ps.translate(0, 6.2, 0);
                    SLFMeshLib.ellipsoid(vc, ps, 0, 0.8f, 0, 5.2f, 1.0f, 1.8f, 6, 12, 0xFF3E5A68, light, overlay);
                    ps.popPose();
                }
                case THIRDREMA_SPIRE -> {
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(0, 0, 0), new Vector3f(0, 12.5f, 0), 1.8f, 0.35f, 12, 0xFFD9C9B3, light, overlay);
                    SLFMeshLib.ellipsoid(vc, ps, 0, 8.8f, 0, 1.8f, 1.8f, 0.45f, 8, 12, 0xFFF2D28B, light, overlay);
                    SLFMeshLib.ellipsoid(vc, ps, 0, 12.8f, 0, 0.65f, 1.4f, 0.65f, 6, 8, 0xFF5CD8FF, light, overlay);
                }
                case RABITUZA_TORII -> {
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(-3.6f, 0, 0), new Vector3f(-3.3f, 7.2f, 0), 0.48f, 0.38f, 8, 0xFFC93E3E, light, overlay);
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(3.6f, 0, 0), new Vector3f(3.3f, 7.2f, 0), 0.48f, 0.38f, 8, 0xFFC93E3E, light, overlay);
                    SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(-5.4f, 7.9f, 0), new Vector3f(0, 7.0f, 0), new Vector3f(5.4f, 7.9f, 0), 0.42f, 0.42f, 10, 8, 0xFFD94B4B, light, overlay);
                    SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(-4.3f, 5.9f, 0), new Vector3f(0, 5.6f, 0), new Vector3f(4.3f, 5.9f, 0), 0.28f, 0.28f, 8, 8, 0xFF2B2429, light, overlay);
                    SLFMeshLib.ellipsoid(vc, ps, 0, 6.7f, 0, 0.55f, 0.72f, 0.22f, 5, 8, 0xFFE8C15D, light, overlay);
                }
                case GRAVEYARD_MEMORIAL -> {
                    SLFMeshLib.ellipsoid(vc, ps, 0, 0.5f, 0, 4.0f, 0.5f, 4.0f, 5, 12, 0xFF5D606D, light, overlay);
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(0, 0.5f, 0), new Vector3f(0, 4.8f, 0), 0.9f, 0.45f, 10, 0xFF7B7F8E, light, overlay);
                    SLFMeshLib.crescentBlade(vc, ps, 2.6f, 0.28f, 0.1f, 0.2f, 2.9f, 14, 0xFF7CCBFF, light, overlay);
                }
            }
            ps.popPose();
        }

        @Override public int getViewDistance() { return 160; }
    }

    private SLFWorldPropRenderer() {}
}
