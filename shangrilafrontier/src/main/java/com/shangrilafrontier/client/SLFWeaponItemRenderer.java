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

/**
 * Handcrafted UV-textured 3D weapon and Vorpal Bird Mask renderer using proper display
 * context transforms (first-person grip, third-person wield, GUI inventory framing, ground drop).
 */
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
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack ps,
                             MultiBufferSource buf, int light, int ov) {
        VertexConsumer vc = buf.getBuffer(RenderType.entitySolid(SLFMeshLib.ATLAS_TEX));
        float time = (Minecraft.getInstance().level != null
            ? Minecraft.getInstance().level.getGameTime() : 0L) * 0.08f;

        ps.pushPose();
        ps.translate(0.5, 0.5, 0.5);

        // Apply crisp orientation tailored to hand, inventory, or world display
        switch (ctx) {
            case GUI -> {
                ps.scale(0.66f, 0.66f, 0.66f);
                ps.translate(0.0, -0.18, 0.0);
                ps.mulPose(Axis.ZP.rotationDegrees(-38f));
                ps.mulPose(Axis.YP.rotationDegrees(18f));
            }
            case FIRST_PERSON_RIGHT_HAND, FIRST_PERSON_LEFT_HAND -> {
                float swing = SLFClientState.animSwingProgress;
                ps.translate(0.0, -0.05 + swing * 0.14, -0.08);
                ps.mulPose(Axis.XP.rotationDegrees(-22f - swing * 68f));
                ps.mulPose(Axis.ZP.rotationDegrees(-12f + swing * (SLFClientState.animComboHand == 0 ? 46f : -46f)));
                ps.scale(0.88f, 0.88f, 0.88f);
            }
            case THIRD_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND -> {
                ps.translate(0.0, 0.08, 0.04);
                ps.mulPose(Axis.XP.rotationDegrees(-78f));
                ps.scale(0.95f, 0.95f, 0.95f);
            }
            case GROUND -> {
                ps.scale(0.55f, 0.55f, 0.55f);
                ps.mulPose(Axis.YP.rotationDegrees(time * 22f));
            }
            default -> {
                ps.scale(0.75f, 0.75f, 0.75f);
            }
        }

        // Sunraku's iconic Vorpal Bird Mask (curved cobalt shoebill mask!)
        if (stack.getItem() instanceof SLFArmorItem armor && armor.isVorpalMask) {
            // Feathered cobalt head dome
            SLFMeshLib.ellipsoid(vc, ps, 0, 0.02f, 0, 0.34f, 0.30f, 0.34f, 8, 12, 0xFF3A98EE, SLFMeshLib.Mat.WOLF_FUR, light, ov);
            // Lighter sky-blue cheek ruff
            SLFMeshLib.ellipsoid(vc, ps, -0.20f, -0.10f, -0.08f, 0.16f, 0.14f, 0.18f, 6, 8, 0xFF72C2FF, SLFMeshLib.Mat.WOLF_FUR, light, ov);
            SLFMeshLib.ellipsoid(vc, ps, 0.20f, -0.10f, -0.08f, 0.16f, 0.14f, 0.18f, 6, 8, 0xFF72C2FF, SLFMeshLib.Mat.WOLF_FUR, light, ov);
            // Sculpted curved golden shoebill beak
            SLFMeshLib.bezierCurveTube(vc, ps,
                new Vector3f(0, -0.02f, -0.22f),
                new Vector3f(0, -0.06f, -0.48f),
                new Vector3f(0, -0.19f, -0.66f),
                0.15f, 0.028f, 7, 8, 0xFFFFCA46, SLFMeshLib.Mat.GOLD, light, ov);
            // Lower jaw
            SLFMeshLib.taperedTube(vc, ps, new Vector3f(0, -0.09f, -0.22f), new Vector3f(0, -0.14f, -0.50f), 0.10f, 0.025f, 6, 0xFFD99824, SLFMeshLib.Mat.GOLD, light, ov);
            // Expressive slanted anime slit eyes
            SLFMeshLib.animeEye(vc, ps, -0.15f, 0.09f, -0.26f, 0.075f, 0xFF1A2230, light, ov);
            SLFMeshLib.animeEye(vc, ps, 0.15f, 0.09f, -0.26f, 0.075f, 0xFF1A2230, light, ov);
            // Swept-back crest feather plumes
            SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(0, 0.24f, 0.04f), new Vector3f(0, 0.48f, 0.18f), new Vector3f(0, 0.34f, 0.46f), 0.08f, 0.02f, 6, 6, 0xFF2874C8, SLFMeshLib.Mat.WOLF_FUR, light, ov);
            SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(-0.08f, 0.22f, 0.08f), new Vector3f(-0.16f, 0.40f, 0.22f), new Vector3f(-0.14f, 0.26f, 0.42f), 0.055f, 0.015f, 5, 6, 0xFF60B2F8, SLFMeshLib.Mat.WOLF_FUR, light, ov);
            SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(0.08f, 0.22f, 0.08f), new Vector3f(0.16f, 0.40f, 0.22f), new Vector3f(0.14f, 0.26f, 0.42f), 0.055f, 0.015f, 5, 6, 0xFF60B2F8, SLFMeshLib.Mat.WOLF_FUR, light, ov);
            ps.popPose();
            return;
        }

        if (stack.getItem() instanceof SLFWeaponItem w) {
            switch (w.kind) {
                case VORPAL_CHOPPERS -> {
                    // Braided leather handle + brass pommel ring + bolster
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(0, -0.44f, 0), new Vector3f(0, 0.0f, 0), 0.046f, 0.050f, 8, 0xFF6A4834, SLFMeshLib.Mat.CLOTH, light, ov);
                    SLFMeshLib.ring(vc, ps, 0.055f, 0.055f, 0.016f, 10, 5, 0xFFEBC058, SLFMeshLib.Mat.GOLD, light, ov);
                    SLFMeshLib.box(vc, ps, 0, 0.02f, 0, 0.08f, 0.04f, 0.055f, 0xFFFFD468, SLFMeshLib.Mat.GOLD, light, ov);
                    // Wide beveled butcher-cleaver blade with bright keen edge + dark spine
                    SLFMeshLib.beveledBlade(vc, ps,
                        new Vector3f(0, 0.04f, 0),
                        new Vector3f(0.06f, 0.56f, 0),
                        new Vector3f(-0.08f, 1.04f, 0),
                        0.18f, 0.28f, 0.036f, 10,
                        0xFF3E4A5E, 0xFFEDF6FF, SLFMeshLib.Mat.STEEL, light, ov);
                    // Subtle glowing Vorpal rune edge strip
                    SLFMeshLib.beveledBlade(vc, ps,
                        new Vector3f(0.11f, 0.12f, 0),
                        new Vector3f(0.20f, 0.58f, 0),
                        new Vector3f(0.03f, 0.98f, 0),
                        0.03f, 0.05f, 0.012f, 8,
                        0xFF7CEEFF, 0xFFFFFFFF, SLFMeshLib.Mat.CRYSTAL, 0xF000F0, ov);
                }
                case TOGETSU -> {
                    // Paired Waxing (ivory silver) & Waning (obsidian indigo) curved moon blades
                    // Waxing blade (main)
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(-0.10f, -0.44f, 0), new Vector3f(-0.10f, 0.04f, 0), 0.04f, 0.042f, 8, 0xFFE6ECF6, SLFMeshLib.Mat.CLOTH, light, ov);
                    SLFMeshLib.ring(vc, ps, 0.09f, 0.09f, 0.018f, 12, 6, 0xFFFFDA74, SLFMeshLib.Mat.GOLD, light, ov);
                    SLFMeshLib.beveledBlade(vc, ps,
                        new Vector3f(-0.10f, 0.05f, 0),
                        new Vector3f(0.04f, 0.62f, 0),
                        new Vector3f(0.28f, 1.18f, 0),
                        0.10f, 0.14f, 0.028f, 12,
                        0xFFDDE8FF, 0xFFFFFFFF, SLFMeshLib.Mat.STEEL, 0xF000F0, ov);
                    // Waning blade (offset companion)
                    ps.pushPose();
                    ps.translate(0.18, 0.06, 0.09);
                    ps.mulPose(Axis.YP.rotationDegrees(180f));
                    ps.mulPose(Axis.ZP.rotationDegrees(10f));
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(0, -0.44f, 0), new Vector3f(0, 0.04f, 0), 0.04f, 0.042f, 8, 0xFF28283A, SLFMeshLib.Mat.CLOTH, light, ov);
                    SLFMeshLib.beveledBlade(vc, ps,
                        new Vector3f(0, 0.05f, 0),
                        new Vector3f(0.14f, 0.62f, 0),
                        new Vector3f(0.36f, 1.18f, 0),
                        0.10f, 0.14f, 0.028f, 12,
                        0xFF282C4C, 0xFF8CD8FF, SLFMeshLib.Mat.ABYSS, 0xF000F0, ov);
                    ps.popPose();
                }
                case ARADVAL -> {
                    // Cursed heavy crimson dragon-guard greatblade
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(0, -0.58f, 0), new Vector3f(0, 0.06f, 0), 0.056f, 0.062f, 8, 0xFF5A2428, SLFMeshLib.Mat.CLOTH, light, ov);
                    SLFMeshLib.ellipsoid(vc, ps, 0, -0.60f, 0, 0.09f, 0.09f, 0.09f, 6, 8, 0xFFFFC854, SLFMeshLib.Mat.GOLD, light, ov);
                    // Winged gold crossguard
                    SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(-0.34f, 0.14f, 0), new Vector3f(0, 0.02f, 0), new Vector3f(0.34f, 0.14f, 0), 0.065f, 0.065f, 10, 6, 0xFFFFC854, SLFMeshLib.Mat.GOLD, light, ov);
                    SLFMeshLib.ellipsoid(vc, ps, 0, 0.06f, 0, 0.10f, 0.10f, 0.08f, 5, 8, 0xFFFF6E48, SLFMeshLib.Mat.CRIMSON_METAL, 0xF000F0, ov);
                    // Massive runic crimson blade
                    SLFMeshLib.beveledBlade(vc, ps,
                        new Vector3f(0, 0.08f, 0),
                        new Vector3f(0.03f, 0.78f, 0),
                        new Vector3f(0.0f, 1.56f, 0f),
                        0.22f, 0.28f, 0.055f, 12,
                        0xFF9C222E, 0xFFFF8866, SLFMeshLib.Mat.CRIMSON_METAL, light, ov);
                }
                case KOGETSU -> {
                    // Sleek ice-moon katana with silk tassel
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(0, -0.44f, 0), new Vector3f(0, 0.04f, 0), 0.038f, 0.040f, 8, 0xFF3A5284, SLFMeshLib.Mat.CLOTH, light, ov);
                    SLFMeshLib.ellipsoid(vc, ps, 0, 0.05f, 0, 0.12f, 0.025f, 0.12f, 4, 12, 0xFFEBC86C, SLFMeshLib.Mat.GOLD, light, ov);
                    SLFMeshLib.beveledBlade(vc, ps,
                        new Vector3f(0, 0.06f, 0),
                        new Vector3f(0.08f, 0.68f, 0),
                        new Vector3f(0.28f, 1.32f, 0),
                        0.085f, 0.11f, 0.024f, 12,
                        0xFF88B4DC, 0xFFF2FBFF, SLFMeshLib.Mat.STEEL, light, ov);
                    // Blue tassel swinging at pommel
                    float sw = (float) Math.sin(time) * 0.06f;
                    SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(0, -0.44f, 0), new Vector3f(sw, -0.58f, 0.04f), new Vector3f(sw * 1.6f, -0.72f, 0.06f), 0.025f, 0.01f, 5, 5, 0xFF5CE1FF, SLFMeshLib.Mat.CLOTH, light, ov);
                }
                case LYCAGON_FANG -> {
                    // Wicked serrated shadow-wolf fang blade + cyan spirit core
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(0, -0.42f, 0), new Vector3f(0, 0.04f, 0), 0.048f, 0.052f, 8, 0xFF28223C, SLFMeshLib.Mat.WOLF_FUR, light, ov);
                    SLFMeshLib.ellipsoid(vc, ps, 0, 0.05f, 0, 0.14f, 0.06f, 0.09f, 5, 8, 0xFF5AE8FF, SLFMeshLib.Mat.RUNE_CYAN, 0xF000F0, ov);
                    SLFMeshLib.beveledBlade(vc, ps,
                        new Vector3f(0, 0.06f, 0),
                        new Vector3f(0.18f, 0.54f, 0),
                        new Vector3f(-0.04f, 1.16f, 0),
                        0.15f, 0.22f, 0.038f, 12,
                        0xFF262E52, 0xFF66EEFF, SLFMeshLib.Mat.WOLF_FUR, 0xF000F0, ov);
                }
                case WEZAEMON_ODACHI -> {
                    // Towering samurai Clear Sky odachi (1.85m!) with chrysanthemum guard
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(0, -0.52f, 0), new Vector3f(0, 0.06f, 0), 0.042f, 0.045f, 8, 0xFFE8ECF4, SLFMeshLib.Mat.CLOTH, light, ov);
                    SLFMeshLib.ellipsoid(vc, ps, 0, 0.07f, 0, 0.15f, 0.032f, 0.15f, 4, 14, 0xFFFFD45E, SLFMeshLib.Mat.GOLD, light, ov);
                    SLFMeshLib.beveledBlade(vc, ps,
                        new Vector3f(0, 0.08f, 0),
                        new Vector3f(0.10f, 0.88f, 0),
                        new Vector3f(0.36f, 1.72f, 0),
                        0.095f, 0.125f, 0.028f, 14,
                        0xFF6AB8FF, 0xFFF4FDFF, SLFMeshLib.Mat.CRYSTAL, 0xF000F0, ov);
                }
                case CTARNIDD_STAFF -> {
                    // Helical abyssal coral staff + rotating dual astrolabe rings + floating void core
                    SLFMeshLib.bezierCurveTube(vc, ps,
                        new Vector3f(0, -0.62f, 0),
                        new Vector3f(0.10f, 0.22f, 0.05f),
                        new Vector3f(0, 1.02f, 0),
                        0.048f, 0.044f, 12, 8, 0xFF4C7292, SLFMeshLib.Mat.ABYSS, light, ov);
                    ps.pushPose();
                    ps.translate(0, 1.24, 0);
                    ps.mulPose(Axis.YP.rotationDegrees(time * 32f));
                    SLFMeshLib.ring(vc, ps, 0.32f, 0.32f, 0.026f, 16, 6, 0xFF7CEEFF, SLFMeshLib.Mat.RUNE_CYAN, 0xF000F0, ov);
                    ps.mulPose(Axis.XP.rotationDegrees(68f));
                    SLFMeshLib.ring(vc, ps, 0.25f, 0.25f, 0.022f, 16, 6, 0xFFFFD874, SLFMeshLib.Mat.GOLD, 0xF000F0, ov);
                    SLFMeshLib.ellipsoid(vc, ps, 0, 0, 0, 0.13f, 0.13f, 0.13f, 7, 10, 0xFFC274FF, SLFMeshLib.Mat.RUNE_VIOLET, 0xF000F0, ov);
                    ps.popPose();
                }
            }
        }
        ps.popPose();
    }
}
