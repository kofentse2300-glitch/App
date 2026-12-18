package com.shangrilafrontier.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.shangrilafrontier.item.SLFArmorItem;
import com.shangrilafrontier.item.SLFWeaponItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

public final class SLFWeaponItemRenderer extends BlockEntityWithoutLevelRenderer {
    private static SLFWeaponItemRenderer INSTANCE;

    public static SLFWeaponItemRenderer getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new SLFWeaponItemRenderer();
        }
        return INSTANCE;
    }

    private SLFWeaponItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        VertexConsumer vc = buf.getBuffer(RenderType.entitySolid(SLFWorldPropRenderer.SMOOTH_TEX));
        ps.pushPose();
        ps.translate(0.5, 0.5, 0.5);

        if (stack.getItem() instanceof SLFArmorItem armor && armor.isVorpalMask) {
            SLFMeshLib.ellipsoid(vc, ps, 0, 0.0f, 0, 0.30f, 0.28f, 0.30f, 8, 10, 0xFF2E8FE2, light, overlay);
            SLFMeshLib.taperedTube(vc, ps, new Vector3f(0, -0.02f, -0.22f), new Vector3f(0, -0.08f, -0.58f), 0.12f, 0.02f, 8, 0xFFF2C54C, light, overlay);
            SLFMeshLib.ellipsoid(vc, ps, -0.14f, 0.07f, -0.22f, 0.06f, 0.06f, 0.04f, 5, 6, 0xFFECF8FF, light, overlay);
            SLFMeshLib.ellipsoid(vc, ps, 0.14f, 0.07f, -0.22f, 0.06f, 0.06f, 0.04f, 5, 6, 0xFFECF8FF, light, overlay);
            SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(0, 0.22f, 0.05f), new Vector3f(0, 0.40f, 0.18f), new Vector3f(0, 0.28f, 0.38f), 0.07f, 0.02f, 5, 6, 0xFF1F66B8, light, overlay);
            ps.popPose();
            return;
        }

        if (stack.getItem() instanceof SLFWeaponItem w) {
            ps.mulPose(Axis.ZP.rotationDegrees(-25f));
            switch (w.kind) {
                case VORPAL_CHOPPERS -> {
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(0, -0.35f, 0), new Vector3f(0, 0.0f, 0), 0.045f, 0.045f, 6, 0xFF423228, light, overlay);
                    SLFMeshLib.crescentBlade(vc, ps, 0.16f, 0.20f, 0.028f, -0.3f, 1.9f, 12, 0xFFD0DEEE, light, overlay);
                }
                case TOGETSU -> {
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(-0.08f, -0.35f, 0), new Vector3f(-0.08f, 0.05f, 0), 0.04f, 0.04f, 6, 0xFF282A36, light, overlay);
                    SLFMeshLib.crescentBlade(vc, ps, 0.18f, 0.20f, 0.028f, -0.2f, 2.3f, 14, 0xFFF4F7FF, light, overlay);
                    ps.pushPose();
                    ps.translate(0.16, 0.0, 0.06);
                    ps.mulPose(Axis.YP.rotationDegrees(180f));
                    SLFMeshLib.crescentBlade(vc, ps, 0.18f, 0.20f, 0.028f, -0.2f, 2.3f, 14, 0xFF272D44, light, overlay);
                    ps.popPose();
                }
                case ARADVAL -> {
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(0, -0.45f, 0), new Vector3f(0, 0.05f, 0), 0.055f, 0.06f, 6, 0xFF5A2525, light, overlay);
                    SLFMeshLib.ellipsoid(vc, ps, 0, 0.06f, 0, 0.22f, 0.06f, 0.09f, 5, 8, 0xFFE8BA5D, light, overlay);
                    SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(0, 0.06f, 0), new Vector3f(0.05f, 0.6f, 0), new Vector3f(-0.04f, 1.25f, 0), 0.12f, 0.02f, 8, 6, 0xFFC7333A, light, overlay);
                }
                case KOGETSU -> {
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(0, -0.38f, 0), new Vector3f(0, 0.02f, 0), 0.04f, 0.04f, 6, 0xFF2F3F62, light, overlay);
                    SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(0, 0.02f, 0), new Vector3f(0.08f, 0.55f, 0), new Vector3f(0.24f, 1.15f, 0), 0.055f, 0.015f, 10, 6, 0xFFD2ECFF, light, overlay);
                }
                case LYCAGON_FANG -> {
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(0, -0.35f, 0), new Vector3f(0, 0.02f, 0), 0.05f, 0.05f, 6, 0xFF1F1C2C, light, overlay);
                    SLFMeshLib.crescentBlade(vc, ps, 0.22f, 0.16f, 0.032f, -0.1f, 1.7f, 12, 0xFF2B3258, light, overlay);
                    SLFMeshLib.crescentBlade(vc, ps, 0.34f, 0.05f, 0.018f, 0.1f, 1.6f, 10, 0xFF5AE8FF, light, overlay);
                }
                case WEZAEMON_ODACHI -> {
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(0, -0.42f, 0), new Vector3f(0, 0.05f, 0), 0.045f, 0.045f, 6, 0xFFD4AC4A, light, overlay);
                    SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(0, 0.05f, 0), new Vector3f(0.10f, 0.75f, 0), new Vector3f(0.32f, 1.48f, 0), 0.06f, 0.015f, 12, 6, 0xFF9ED5FF, light, overlay);
                }
                case CTARNIDD_STAFF -> {
                    SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(0, -0.55f, 0), new Vector3f(0.08f, 0.2f, 0), new Vector3f(0, 0.95f, 0), 0.045f, 0.04f, 10, 6, 0xFF3E6C84, light, overlay);
                    SLFMeshLib.ellipsoid(vc, ps, 0, 1.05f, 0, 0.16f, 0.16f, 0.16f, 7, 10, 0xFFAC6BFF, light, overlay);
                    SLFMeshLib.arch(vc, ps, 0.28f, 0.28f, 0.025f, 12, 6, 0xFF6AE8FF, light, overlay);
                }
            }
        }
        ps.popPose();
    }
}
