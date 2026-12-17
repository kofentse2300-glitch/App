package com.toonphysics.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.toonphysics.client.ClientCartoonState;
import com.toonphysics.core.CartoonMath;
import com.toonphysics.core.EntityCartoonState;
import com.toonphysics.item.GiantMalletItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * High-detail sculpted 3D cel-shaded Hammerspace Giant Mallet with inverted-hull ink outlines:
 *  - 16-sided bulged crimson-and-cream striped circus/ACME barrel
 *  - Double beveled golden brass hoops studded with 16 gleaming spherical rivets
 *  - Recessed circular impact faceplates with chunky extruded 3D 5-point golden stars
 *  - Tapered hardwood shaft, ribbed stitched leather grip, brass collar, crown finial & pommel orb
 *  - Live dynamic pop-in spin, hold-to-charge GIGA inflation (up to 2.35x!), and overhead slam smear
 */
public class GiantMalletRenderer extends BlockEntityWithoutLevelRenderer {
    private static GiantMalletRenderer INSTANCE;

    private static final int RED = 0xFFE52B2B;
    private static final int CREAM = 0xFFFFF2D1;
    private static final int GOLD = 0xFFFFC11E;
    private static final int GOLD_DARK = 0xFFD98A0C;
    private static final int WOOD = 0xFFC27D38;
    private static final int WOOD_FACE = 0xFFE3B174;
    private static final int LEATHER = 0xFF3E261B;
    private static final int LEATHER_RIB = 0xFF5A3726;
    private static final int STEEL = 0xFF2B303A;

    public static GiantMalletRenderer getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new GiantMalletRenderer(Minecraft.getInstance());
        }
        return INSTANCE;
    }

    private GiantMalletRenderer(Minecraft mc) {
        super(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack ps,
                             MultiBufferSource buffer, int packedLight, int packedOverlay) {
        boolean isFirst = ctx == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                || ctx == ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
        boolean isThird = ctx == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                || ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
        boolean isGui = ctx == ItemDisplayContext.GUI;

        float popScale = 1.0F;
        float popSpin = 0.0F;
        float headScale = 1.0F;
        float headStretch = 1.0F;
        float slamAngle = 0.0F;
        float whackYaw = 0.0F;
        float charge = 0.0F;
        float jitterX = 0.0F, jitterY = 0.0F;

        Minecraft mc = Minecraft.getInstance();
        float pt = mc.getFrameTime();
        if ((isFirst || isThird) && mc.player != null) {
            EntityCartoonState st = ClientCartoonState.peek(mc.player.getId());
            if (mc.player.isUsingItem() && mc.player.getUseItem().getItem() instanceof GiantMalletItem) {
                int used = mc.player.getTicksUsingItem();
                charge = CartoonMath.clamp((used + pt) / (float) GiantMalletItem.MAX_CHARGE_TICKS, 0.0F, 1.0F);
                headScale = 1.0F + charge * (isFirst ? 0.92F : 1.45F);
                float t = mc.player.tickCount + pt;
                float shake = charge * charge * 0.055F;
                jitterX = (float) Math.sin(t * 2.9F) * shake;
                jitterY = (float) Math.cos(t * 3.5F) * shake;
                slamAngle = -68.0F * CartoonMath.ease(charge, CartoonMath.Easing.EASE_IN_OUT);
            }
            if (st != null) {
                if (st.malletPopTicks > 0) {
                    float u = 1.0F - ((st.malletPopTicks - pt) / 12.0F);
                    popScale = 0.08F + 0.92F * CartoonMath.ease(u, CartoonMath.Easing.ELASTIC);
                    popSpin = (1.0F - CartoonMath.clamp(u, 0.0F, 1.0F)) * 360.0F;
                }
                if (st.malletSlamTicks > 0) {
                    float u = CartoonMath.clamp(1.0F - ((st.malletSlamTicks - pt) / 12.0F), 0.0F, 1.0F);
                    float pwr = Math.max(1.0F, st.malletSlamPower);
                    headScale = Math.max(headScale, 1.0F + (pwr - 1.0F) * (isFirst ? 0.85F : 1.35F));
                    if (u < 0.38F) {
                        float w = u / 0.38F;
                        slamAngle = CartoonMath.lerp(slamAngle, -102.0F, CartoonMath.ease(w, CartoonMath.Easing.EASE_IN_OUT));
                        headStretch = 1.0F + 0.42F * w;
                    } else if (u < 0.68F) {
                        float s = (u - 0.38F) / 0.30F;
                        slamAngle = CartoonMath.lerp(-102.0F, 108.0F, CartoonMath.ease(s, CartoonMath.Easing.OVERSHOOT));
                        headStretch = 1.0F + 0.62F * (1.0F - s);
                    } else {
                        float r = (u - 0.68F) / 0.32F;
                        slamAngle = CartoonMath.lerp(108.0F, 0.0F, CartoonMath.ease(r, CartoonMath.Easing.ELASTIC));
                        headStretch = 1.0F - 0.22F * (float) Math.sin(r * Math.PI * 2.0F) * (1.0F - r);
                    }
                }
                if (st.malletWhackTicks > 0) {
                    float u = CartoonMath.clamp(1.0F - ((st.malletWhackTicks - pt) / 8.0F), 0.0F, 1.0F);
                    if (u < 0.35F) {
                        whackYaw = CartoonMath.lerp(0.0F, 125.0F, u / 0.35F);
                        headStretch = Math.max(headStretch, 1.48F);
                    } else {
                        whackYaw = CartoonMath.lerp(125.0F, 0.0F, CartoonMath.ease((u - 0.35F) / 0.65F, CartoonMath.Easing.ELASTIC));
                    }
                }
            }
        }

        // Slightly thinner ink outline in GUI so it never swallows detail
        float ol = isGui ? 0.022F : 0.028F;
        int light = isGui ? LightTexture.FULL_BRIGHT : packedLight;

        ps.pushPose();
        ps.translate(0.5 + jitterX, 0.14 + jitterY, 0.5);
        ps.scale(popScale, popScale, popScale);
        if (popSpin > 0.5F) {
            ps.mulPose(Axis.XP.rotationDegrees(popSpin));
        }
        if (slamAngle != 0.0F) {
            ps.mulPose(Axis.XP.rotationDegrees(slamAngle));
        }
        if (whackYaw != 0.0F) {
            ps.mulPose(Axis.ZP.rotationDegrees(-62.0F * Math.min(1.0F, Math.abs(whackYaw) / 60.0F)));
            ps.mulPose(Axis.YP.rotationDegrees(whackYaw));
        }

        // === HANDLE ===
        // Golden spherical pommel orb
        RenderHelper3D.sphere(ps, buffer, 0, -0.22F, 0, 0.105F, 0.095F, 0.105F, 10, 7, GOLD, light, ol * 0.9F);
        // Pommel brass ring
        RenderHelper3D.frustumY(ps, buffer, 0, -0.15F, 0, 0.092F, -0.10F, 0.082F, 10, GOLD_DARK, true, true, light, ol * 0.8F);
        // Ribbed leather grip
        RenderHelper3D.frustumY(ps, buffer, 0, -0.10F, 0, 0.068F, 0.34F, 0.064F, 10, LEATHER, true, true, light, ol * 0.85F);
        for (int i = 0; i < 4; i++) {
            float gy = -0.03F + i * 0.095F;
            RenderHelper3D.frustumY(ps, buffer, 0, gy, 0, 0.077F, gy + 0.032F, 0.077F, 10, LEATHER_RIB, true, true, light, ol * 0.55F);
        }
        // Tapered polished hardwood shaft
        RenderHelper3D.frustumY(ps, buffer, 0, 0.34F, 0, 0.056F, 1.18F, 0.078F, 10, WOOD, true, true, light, ol * 0.85F);
        // Flared triple brass collar under the barrel
        RenderHelper3D.frustumY(ps, buffer, 0, 0.84F, 0, 0.092F, 0.94F, 0.118F, 12, GOLD, true, true, light, ol * 0.85F);
        RenderHelper3D.frustumY(ps, buffer, 0, 0.78F, 0, 0.104F, 0.84F, 0.092F, 12, GOLD_DARK, true, true, light, ol * 0.8F);

        // === COLOSSAL BARREL HEAD ===
        ps.pushPose();
        ps.translate(0.0, 1.32, 0.0);
        float invS = 1.0F / (float) Math.sqrt(Math.max(0.45F, headStretch));
        ps.scale(headScale * invS, headScale * headStretch, headScale * (0.65F + 0.35F * headStretch));

        // 16-sided bulged circus/ACME striped barrel (3 smooth lathe bands!)
        int stripeA = (charge > 0.92F && mc.player != null && (mc.player.tickCount % 4 < 2)) ? 0xFFFFD84D : RED;
        int stripeB = (charge > 0.92F && mc.player != null && (mc.player.tickCount % 4 >= 2)) ? 0xFFFF6B35 : CREAM;
        RenderHelper3D.frustumZ(ps, buffer, 0, 0, -0.74F, 0.42F, -0.44F, 0.52F, 16, stripeA, stripeB, false, false, light, ol);
        RenderHelper3D.frustumZ(ps, buffer, 0, 0, -0.44F, 0.52F, 0.44F, 0.52F, 16, stripeA, stripeB, false, false, light, ol);
        RenderHelper3D.frustumZ(ps, buffer, 0, 0, 0.44F, 0.52F, 0.74F, 0.42F, 16, stripeA, stripeB, false, false, light, ol);

        // Center dark-steel belly band
        RenderHelper3D.frustumZ(ps, buffer, 0, 0, -0.10F, 0.545F, 0.10F, 0.545F, 16, STEEL, STEEL, true, true, light, ol * 0.85F);

        // Top brass crown finial poking out of the barrel
        RenderHelper3D.frustumY(ps, buffer, 0, 0.49F, 0, 0.115F, 0.59F, 0.088F, 10, GOLD, false, true, light, ol * 0.8F);
        RenderHelper3D.sphere(ps, buffer, 0, 0.62F, 0, 0.072F, 0.062F, 0.072F, 8, 6, GOLD, light, ol * 0.75F);

        // Twin raised golden reinforcement hoops + 8 gleaming rivets each!
        for (int end : new int[]{-1, 1}) {
            float zInner = end * 0.50F;
            float zOuter = end * 0.68F;
            float z0 = Math.min(zInner, zOuter);
            float z1 = Math.max(zInner, zOuter);
            float r0 = end > 0 ? 0.545F : 0.495F;
            float r1 = end > 0 ? 0.495F : 0.545F;
            RenderHelper3D.frustumZ(ps, buffer, 0, 0, z0, r0, z1, r1, 16, GOLD, GOLD, true, true, light, ol * 0.9F);

            float rz = end * 0.59F;
            for (int rv = 0; rv < 8; rv++) {
                double ang = (Math.PI * 2.0 * rv) / 8.0 + Math.PI / 8.0;
                float rx = (float) Math.cos(ang) * 0.535F;
                float ry = (float) Math.sin(ang) * 0.535F;
                RenderHelper3D.sphere(ps, buffer, rx, ry, rz, 0.042F, 0.042F, 0.042F, 6, 4, GOLD_DARK, light, ol * 0.45F);
            }

            // Thick dark iron rim lip & recessed warm wood impact faceplate
            float fz0 = end > 0 ? 0.68F : -0.80F;
            float fz1 = end > 0 ? 0.80F : -0.68F;
            RenderHelper3D.frustumZ(ps, buffer, 0, 0, fz0, 0.445F, fz1, 0.445F, 16, STEEL, STEEL, true, true, light, ol);

            float pz0 = end > 0 ? 0.78F : -0.835F;
            float pz1 = end > 0 ? 0.835F : -0.78F;
            RenderHelper3D.frustumZ(ps, buffer, 0, 0, pz0, 0.365F, pz1, 0.365F, 16, WOOD_FACE, WOOD_FACE, true, true, light, 0.0F);

            // Chunky embossed 3D 5-point golden star right on each striking face!
            float sz = end * 0.865F;
            RenderHelper3D.star3D(ps, buffer, 0, 0, sz, 0.255F, 0.112F, 0.036F, GOLD, LightTexture.FULL_BRIGHT, ol * 0.75F);
        }

        // Charge glow ring around the barrel when charging up!
        if (charge > 0.2F && mc.player != null) {
            float t = mc.player.tickCount + pt;
            ps.pushPose();
            ps.mulPose(Axis.XP.rotationDegrees(90.0F));
            ps.mulPose(Axis.YP.rotationDegrees(t * 24.0F));
            VertexConsumer tvc = buffer.getBuffer(RenderType.entityTranslucent(RenderHelper3D.WHITE));
            float rr = 0.62F + 0.12F * (float) Math.sin(t * 0.9F);
            float rCol = charge > 0.85F ? 1.0F : 1.0F;
            float gCol = charge > 0.85F ? 0.32F : 0.86F;
            float bCol = 0.12F;
            RenderHelper3D.ring3D(ps, tvc, rr - 0.07F, rr, 18, rCol, gCol, bCol, charge * 0.72F, LightTexture.FULL_BRIGHT);
            ps.popPose();
        }

        ps.popPose(); // end head
        ps.popPose(); // end mallet
    }
}
