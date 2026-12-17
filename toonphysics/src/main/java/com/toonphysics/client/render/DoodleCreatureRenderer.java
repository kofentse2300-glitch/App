package com.toonphysics.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.toonphysics.core.CartoonMath;
import com.toonphysics.core.ShapeRecognizer;
import com.toonphysics.entity.DoodleCreatureEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Renders a living DoodleCreatureEntity by extruding the player's actual 16x16 pixel
 * drawing into a thick shaded 3D voxel silhouette, complete with curved rubber-hose arms,
 * white 3D cartoon gloves, bouncing cartoon shoes, and a peel-off-the-wall spawn bounce!
 */
public class DoodleCreatureRenderer extends EntityRenderer<DoodleCreatureEntity> {
    public DoodleCreatureRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.42F;
    }

    @Override
    public void render(DoodleCreatureEntity entity, float yaw, float partialTicks, PoseStack ps,
                       MultiBufferSource buffer, int packedLight) {
        float t = entity.tickCount + partialTicks;
        float bodyYaw = Mth.lerp(partialTicks, entity.yBodyRotO, entity.yBodyRot);
        float walk = entity.walkAnimation.speed(partialTicks);
        float walkPos = entity.walkAnimation.position(partialTicks);
        int peel = entity.getPeelTicks();

        float hop = (float) Math.abs(Math.sin(t * 0.28F)) * (0.08F + walk * 0.14F);
        float tilt = (float) Math.sin(t * 0.28F) * (5.0F + walk * 10.0F);
        float peelZ = peel > 0 ? CartoonMath.ease(1.0F - peel / 12.0F, CartoonMath.Easing.OVERSHOOT) : 1.0F;

        ps.pushPose();
        ps.translate(0.0, hop, 0.0);
        ps.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
        ps.mulPose(Axis.ZP.rotationDegrees(tilt));
        ps.scale(0.95F + (1.0F - peelZ) * 0.2F, 1.0F + hop * 0.45F, 0.12F + 0.88F * peelZ);

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(RenderHelper3D.WHITE));

        // 1. Extruded 3D voxel mesh of the 16x16 drawing
        byte[] px = entity.getPixels();
        float cell = 0.056F;
        float halfW = (ShapeRecognizer.SIZE * cell) * 0.5F;
        float baseY = 0.28F;
        float depth = 0.11F;
        for (int y = 0; y < ShapeRecognizer.SIZE; y++) {
            for (int x = 0; x < ShapeRecognizer.SIZE; x++) {
                byte c = px[y * ShapeRecognizer.SIZE + x];
                if (c == 0) continue;
                int argb = ShapeRecognizer.argbFor(c);
                float x0 = -halfW + x * cell;
                float y0 = baseY + (ShapeRecognizer.SIZE - 1 - y) * cell;
                RenderHelper3D.coloredBox(ps, vc, x0, y0, -depth, x0 + cell + 0.001F, y0 + cell + 0.001F, depth,
                        argb, packedLight, 0.82F);
            }
        }

        // 2. Curved 6-segment 1930s rubber-hose arms + white cartoon gloves!
        float armSwing = (float) Math.sin(walkPos * 0.9F + t * 0.15F) * (0.18F + walk * 0.35F);
        for (int side : new int[]{-1, 1}) {
            float sx = side * 0.36F;
            float sy = 0.72F;
            float ex = side * 0.62F;
            float ey = 0.46F + (side == 1 ? armSwing : -armSwing) * 0.6F;
            float ez = (side == 1 ? armSwing : -armSwing) * 0.75F;
            float cx = side * 0.56F;
            float cy = (sy + ey) * 0.5F + 0.16F * (float) Math.cos(t * 0.32F + side);
            float cz = ez * 0.4F - 0.08F;
            RenderHelper3D.rubberHoseLimb(ps, vc, sx, sy, 0, cx, cy, cz, ex, ey, ez, 0.042F, 6, 0xFF18161C, packedLight);
            // White cartoon glove cuff + puffy hand
            RenderHelper3D.coloredBox(ps, vc, ex - 0.085F, ey - 0.085F, ez - 0.085F,
                    ex + 0.085F, ey + 0.085F, ez + 0.085F, 0xFFF7F1E1, packedLight);
        }

        // 3. Bouncing curved rubber-hose legs + chunky red/cream cartoon shoes!
        float legSwing = (float) Math.sin(walkPos * 1.1F) * (0.28F * Math.max(0.1F, walk));
        for (int side : new int[]{-1, 1}) {
            float hx = side * 0.16F;
            float hy = 0.32F;
            float fx = side * 0.20F;
            float fy = 0.08F + Math.max(0.0F, side == 1 ? legSwing : -legSwing) * 0.45F;
            float fz = (side == 1 ? legSwing : -legSwing);
            RenderHelper3D.rubberHoseLimb(ps, vc, hx, hy, 0, hx, (hy + fy) * 0.5F, fz * 0.3F - 0.06F,
                    fx, fy, fz, 0.045F, 4, 0xFF18161C, packedLight);
            RenderHelper3D.coloredBox(ps, vc, fx - 0.095F, fy - 0.08F, fz - 0.10F,
                    fx + 0.095F, fy + 0.06F, fz + 0.16F, 0xFFE03131, packedLight);
        }

        ps.popPose();
        super.render(entity, yaw, partialTicks, ps, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(DoodleCreatureEntity entity) {
        return RenderHelper3D.WHITE;
    }
}
