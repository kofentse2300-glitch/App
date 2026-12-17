package com.toonphysics.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.toonphysics.ToonPhysicsMod;
import com.toonphysics.client.ClientCartoonState;
import com.toonphysics.core.CartoonMath;
import com.toonphysics.core.EntityCartoonState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Custom sculpted multi-part 3D BEWLR renderer for the Hammerspace Giant Mallet,
 * with pop-out elastic scale bounce and overhead mega-slam deformation.
 */
public class GiantMalletRenderer extends BlockEntityWithoutLevelRenderer {
    private static final ResourceLocation TEX =
            new ResourceLocation(ToonPhysicsMod.MOD_ID, "textures/entity/giant_mallet_3d.png");
    private static GiantMalletRenderer INSTANCE;

    public static GiantMalletRenderer getInstance() {
        if (INSTANCE == null) {
            Minecraft mc = Minecraft.getInstance();
            INSTANCE = new GiantMalletRenderer(mc);
        }
        return INSTANCE;
    }

    private GiantMalletRenderer(Minecraft mc) {
        super(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack ps,
                             MultiBufferSource buffer, int packedLight, int packedOverlay) {
        ps.pushPose();
        ps.translate(0.5, 0.25, 0.5);

        float popScale = 1.0F;
        float headStretch = 1.0F;
        float slamAngle = 0.0F;
        boolean inHand = ctx == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                || ctx == ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                || ctx == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                || ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;

        Minecraft mc = Minecraft.getInstance();
        if (inHand && mc.player != null) {
            EntityCartoonState st = ClientCartoonState.peek(mc.player.getId());
            if (st != null) {
                if (st.malletPopTicks > 0) {
                    float u = 1.0F - (st.malletPopTicks / 12.0F);
                    popScale = 0.08F + 0.92F * CartoonMath.ease(u, CartoonMath.Easing.ELASTIC);
                }
                if (st.malletSlamTicks > 0) {
                    float u = 1.0F - (st.malletSlamTicks / 14.0F);
                    if (u < 0.55F) {
                        float w = u / 0.55F;
                        slamAngle = -72.0F * CartoonMath.ease(w, CartoonMath.Easing.EASE_IN_OUT);
                        headStretch = 1.0F + 0.32F * w;
                    } else {
                        float s = (u - 0.55F) / 0.45F;
                        slamAngle = CartoonMath.lerp(-72.0F, 92.0F, CartoonMath.ease(s, CartoonMath.Easing.OVERSHOOT));
                        headStretch = s < 0.4F ? 1.42F : 1.0F;
                    }
                }
            }
        }

        ps.scale(popScale, popScale, popScale);
        if (slamAngle != 0.0F) {
            ps.mulPose(Axis.XP.rotationDegrees(slamAngle));
        }

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TEX));

        // Brass pommel cap (UV: 0..0.5, 60/64..1.0)
        RenderHelper3D.uvBox(ps, vc, -0.075F, -0.18F, -0.075F, 0.075F, -0.10F, 0.075F,
                0.0F, 0.9375F, 0.5F, 1.0F, packedLight);
        // Leather wrapped grip (UV: 0..0.5, 48/64..60/64)
        RenderHelper3D.uvBox(ps, vc, -0.06F, -0.10F, -0.06F, 0.06F, 0.28F, 0.06F,
                0.0F, 0.75F, 0.5F, 0.9375F, packedLight);
        // Hardwood tapered shaft (UV: 0..0.5, 32/64..48/64)
        RenderHelper3D.uvBox(ps, vc, -0.048F, 0.28F, -0.048F, 0.048F, 1.05F, 0.048F,
                0.0F, 0.5F, 0.5F, 0.75F, packedLight);
        // Twin brass collar bands below mallet barrel
        RenderHelper3D.uvBox(ps, vc, -0.085F, 0.76F, -0.085F, 0.085F, 0.84F, 0.085F,
                0.0F, 0.9375F, 0.5F, 1.0F, packedLight);

        // Oversized chamfered striped barrel head (scales dynamically on swing!)
        ps.pushPose();
        ps.translate(0.0, 1.18, 0.0);
        ps.scale(1.0F / (float) Math.sqrt(headStretch), headStretch, headStretch);

        // Central main red-and-cream barrel core (UV: 0..1, 0..0.5)
        RenderHelper3D.uvBox(ps, vc, -0.34F, -0.34F, -0.64F, 0.34F, 0.34F, 0.64F,
                0.0F, 0.0F, 1.0F, 0.5F, packedLight);
        // Octagonal-style chamfered top/bottom/side barrel ribs for bold rounded 3D silhouette
        RenderHelper3D.uvBox(ps, vc, -0.24F, 0.34F, -0.58F, 0.24F, 0.42F, 0.58F,
                0.15F, 0.02F, 0.85F, 0.16F, packedLight);
        RenderHelper3D.uvBox(ps, vc, -0.24F, -0.42F, -0.58F, 0.24F, -0.34F, 0.58F,
                0.15F, 0.32F, 0.85F, 0.48F, packedLight);
        RenderHelper3D.uvBox(ps, vc, 0.34F, -0.24F, -0.58F, 0.42F, 0.24F, 0.58F,
                0.15F, 0.18F, 0.85F, 0.31F, packedLight);
        RenderHelper3D.uvBox(ps, vc, -0.42F, -0.24F, -0.58F, -0.34F, 0.24F, 0.58F,
                0.15F, 0.18F, 0.85F, 0.31F, packedLight);

        // Brass reinforcement rim bands front & back
        RenderHelper3D.uvBox(ps, vc, -0.37F, -0.37F, -0.58F, 0.37F, 0.37F, -0.48F,
                0.09F, 0.0F, 0.14F, 0.5F, packedLight);
        RenderHelper3D.uvBox(ps, vc, -0.37F, -0.37F, 0.48F, 0.37F, 0.37F, 0.58F,
                0.86F, 0.0F, 0.91F, 0.5F, packedLight);

        // Star-emblem riveted steel/cream impact faceplates front & back (UV: 0.5..1.0, 0.5..1.0)
        RenderHelper3D.uvBox(ps, vc, -0.31F, -0.31F, -0.71F, 0.31F, 0.31F, -0.63F,
                0.5F, 0.5F, 1.0F, 1.0F, packedLight);
        RenderHelper3D.uvBox(ps, vc, -0.31F, -0.31F, 0.63F, 0.31F, 0.31F, 0.71F,
                0.5F, 0.5F, 1.0F, 1.0F, packedLight);

        ps.popPose();
        ps.popPose();
    }
}
