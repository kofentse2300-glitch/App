package com.toonphysics.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.toonphysics.core.CartoonMath;
import com.toonphysics.core.ShapeRecognizer;
import com.toonphysics.entity.DoodleCreatureEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Renders a living DoodleCreatureEntity as a chunky cel-shaded 3D vinyl cartoon buddy:
 * extruded 16x16 drawing with automatic crisp black ink silhouette rim, blinking 1930s
 * pie-cut cartoon eyes, smooth cylindrical Bezier rubber-hose noodle limbs, puffy white
 * cartoon gloves, and bulbous red cartoon shoes!
 */
public class DoodleCreatureRenderer extends EntityRenderer<DoodleCreatureEntity> {
    public DoodleCreatureRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.46F;
    }

    @Override
    public void render(DoodleCreatureEntity entity, float yaw, float partialTicks, PoseStack ps,
                       MultiBufferSource buffer, int packedLight) {
        float t = entity.tickCount + partialTicks;
        float bodyYaw = Mth.lerp(partialTicks, entity.yBodyRotO, entity.yBodyRot);
        float walk = entity.walkAnimation.speed(partialTicks);
        float walkPos = entity.walkAnimation.position(partialTicks);
        int peel = entity.getPeelTicks();

        float hop = (float) Math.abs(Math.sin(t * 0.34F)) * (0.12F + walk * 0.22F);
        float tilt = (float) Math.sin(t * 0.34F) * (8.5F + walk * 14.0F);
        float peelZ = peel > 0 ? CartoonMath.ease(1.0F - (peel - partialTicks) / 12.0F, CartoonMath.Easing.ELASTIC) : 1.0F;
        float squashY = 0.90F + hop * 1.15F;
        float squashX = 1.0F / (float) Math.sqrt(squashY);

        ps.pushPose();
        ps.translate(0.0, hop, 0.0);
        ps.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
        ps.mulPose(Axis.ZP.rotationDegrees(tilt));
        ps.scale(squashX * (0.92F + (1.0F - peelZ) * 0.28F), squashY, 0.14F + 0.86F * peelZ);

        // 1. Extruded 3D voxel body with crisp automatic ink-outline silhouette backing
        byte[] px = entity.getPixels();
        float cell = 0.060F;
        float halfW = (ShapeRecognizer.SIZE * cell) * 0.5F;
        float baseY = 0.34F;
        float depth = 0.135F;
        float rim = 0.022F;
        VertexConsumer solid = RenderHelper3D.solid(buffer);
        for (int y = 0; y < ShapeRecognizer.SIZE; y++) {
            for (int x = 0; x < ShapeRecognizer.SIZE; x++) {
                byte c = px[y * ShapeRecognizer.SIZE + x];
                if (c == 0) continue;
                int argb = ShapeRecognizer.argbFor(c);
                float x0 = -halfW + x * cell;
                float y0 = baseY + (ShapeRecognizer.SIZE - 1 - y) * cell;
                RenderHelper3D.coloredBox(ps, solid, x0, y0, -depth, x0 + cell + 0.001F, y0 + cell + 0.001F, depth, argb, packedLight);
                // Crisp outline sleeve on silhouette border pixels
                if (isEdge(px, x, y)) {
                    RenderHelper3D.coloredBox(ps, solid,
                            x0 - rim, y0 - rim, -depth - rim * 0.65F,
                            x0 + cell + rim, y0 + cell + rim, -depth + 0.005F,
                            RenderHelper3D.INK, LightTexture.FULL_BRIGHT);
                    RenderHelper3D.coloredBox(ps, solid,
                            x0 - rim, y0 - rim, depth - 0.015F,
                            x0 + cell + rim, y0 + cell + rim, depth - 0.005F,
                            RenderHelper3D.INK, LightTexture.FULL_BRIGHT);
                }
            }
        }

        // 2. Expressive blinking 1930s pie-cut cartoon eyes on the front face!
        int blinkMod = entity.tickCount % 70;
        float blink = (blinkMod >= 66) ? 0.12F : 1.0F;
        RenderHelper3D.cartoonEye(ps, buffer, -0.145F, 0.90F, depth + 0.022F, 0.095F, blink, packedLight);
        RenderHelper3D.cartoonEye(ps, buffer, 0.145F, 0.90F, depth + 0.022F, 0.095F, blink, packedLight);

        // 3. Smooth cylindrical Bezier rubber-hose arms + puffy white 3D cartoon gloves!
        float attackBoost = entity.swingTime > 0 ? 0.55F : 0.0F;
        float armSwing = (float) Math.sin(walkPos * 0.95F + t * 0.24F) * (0.24F + walk * 0.42F + attackBoost);
        for (int side : new int[]{-1, 1}) {
            float sx = side * 0.40F;
            float sy = 0.80F;
            float ex = side * 0.72F;
            float ey = 0.52F + (side == 1 ? armSwing : -armSwing) * 0.65F;
            float ez = 0.08F + (side == 1 ? armSwing : -armSwing) * 0.85F;
            float cx = side * 0.68F;
            float cy = (sy + ey) * 0.5F + 0.24F * (float) Math.cos(t * 0.38F + side);
            float cz = ez * 0.35F - 0.14F;
            RenderHelper3D.tubeBezier(ps, buffer, sx, sy, 0, cx, cy, cz, ex, ey, ez,
                    0.048F, 0.044F, 8, 7, 0xFF1A1820, packedLight, 0.015F);
            RenderHelper3D.cartoonGlove(ps, buffer, ex, ey - 0.02F, ez, 1.08F, side, packedLight);
        }

        // 4. Smooth rubber-hose legs + chunky glossy red cartoon shoes!
        float legSwing = (float) Math.sin(walkPos * 1.15F) * (0.34F * Math.max(0.18F, walk));
        for (int side : new int[]{-1, 1}) {
            float hx = side * 0.18F;
            float hy = 0.38F;
            float fx = side * 0.23F;
            float lift = Math.max(0.0F, side == 1 ? legSwing : -legSwing) * 0.48F;
            float fz = (side == 1 ? legSwing : -legSwing);
            RenderHelper3D.tubeBezier(ps, buffer, hx, hy, 0,
                    hx + side * 0.04F, (hy + lift) * 0.52F, fz * 0.35F - 0.08F,
                    fx, 0.07F + lift, fz,
                    0.050F, 0.046F, 6, 7, 0xFF1A1820, packedLight, 0.015F);
            RenderHelper3D.cartoonShoe(ps, buffer, fx, lift, fz, 1.05F, 0xFFE52B2B, packedLight);
        }

        ps.popPose();
        super.render(entity, yaw, partialTicks, ps, buffer, packedLight);
    }

    private static boolean isEdge(byte[] px, int x, int y) {
        if (x == 0 || y == 0 || x == ShapeRecognizer.SIZE - 1 || y == ShapeRecognizer.SIZE - 1) return true;
        return px[y * 16 + (x - 1)] == 0 || px[y * 16 + (x + 1)] == 0
                || px[(y - 1) * 16 + x] == 0 || px[(y + 1) * 16 + x] == 0;
    }

    @Override
    public ResourceLocation getTextureLocation(DoodleCreatureEntity entity) {
        return RenderHelper3D.WHITE;
    }
}
