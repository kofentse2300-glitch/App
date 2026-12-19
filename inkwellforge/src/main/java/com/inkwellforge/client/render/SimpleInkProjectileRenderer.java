package com.inkwellforge.client.render;

import com.inkwellforge.InkwellForgeMod;

import com.inkwellforge.entity.projectile.BossAttackProjectile;
import com.inkwellforge.entity.projectile.InkShotProjectile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Renders all player shooter abilities and boss orbs as lush 3D cel-shaded spheres
 * with cartoon ink outlines, glossy specular highlight, and pink parry ring halos.
 */
public class SimpleInkProjectileRenderer<T extends Entity> extends EntityRenderer<T> {
    private static final ResourceLocation WHITE = new ResourceLocation(InkwellForgeMod.MOD_ID, "textures/backdrop/white.png");
    private final boolean isBossProj;

    public SimpleInkProjectileRenderer(EntityRendererProvider.Context ctx, boolean isBossProj) {
        super(ctx);
        this.isBossProj = isBossProj;
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return WHITE;
    }

    @Override
    public void render(T entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight) {
        int color = 0x3FD8FF;
        float radius = 0.30f;
        boolean pink = false;
        if (entity instanceof InkShotProjectile isp) {
            color = isp.getWeaponType().getColorHex();
            radius = isp.isEx() ? 0.56f : 0.28f;
        } else if (entity instanceof BossAttackProjectile bap) {
            color = bap.getColorHex();
            pink = bap.isPinkParryable();
            radius = pink ? 0.48f : 0.38f;
        }

        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;

        pose.pushPose();
        float spin = (entity.tickCount + partialTick) * (isBossProj ? 9.0f : 16.0f);
        pose.mulPose(Axis.YP.rotationDegrees(spin));
        pose.mulPose(Axis.XP.rotationDegrees(spin * 0.6f));

        VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();

        // 1. Vibrant smooth 3D sphere core
        drawSphere(vc, m, n, radius, r, g, b, 255, 8, 12, false);

        // 2. Crisp dark cartoon ink halo shell slightly behind
        drawSphere(vc, m, n, radius * 1.18f, 20, 12, 16, 130, 6, 10, true);

        // 3. White glossy specular highlight sphere offset toward upper-left camera light
        pose.pushPose();
        pose.translate(-radius * 0.32f, radius * 0.34f, radius * 0.36f);
        drawSphere(vc, pose.last().pose(), pose.last().normal(), radius * 0.30f, 255, 252, 240, 235, 5, 8, false);
        pose.popPose();

        // 4. Orbiting hot-pink parry ring halo on pink parryable spheres
        if (pink) {
            float pulse = 1.0f + (float) Math.sin((entity.tickCount + partialTick) * 0.35f) * 0.14f;
            float ringR = radius * 1.65f * pulse;
            drawRing(vc, m, n, ringR, ringR + 0.08f, 255, 92, 225, 235, 16);
        }

        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffer, packedLight);
    }

    private void drawSphere(VertexConsumer vc, Matrix4f m, Matrix3f n, float radius,
                            int r, int g, int b, int a, int stacks, int slices, boolean invert) {
        for (int i = 0; i < stacks; i++) {
            float phi1 = (float) (Math.PI * i / stacks);
            float phi2 = (float) (Math.PI * (i + 1) / stacks);
            // Subtle vertical cel-shade ramp so spheres look unmistakably 3D!
            float shade = invert ? 1.0f : (0.72f + 0.28f * (1.0f - (float) i / stacks));
            int sr = Math.min(255, Math.round(r * shade));
            int sg = Math.min(255, Math.round(g * shade));
            int sb = Math.min(255, Math.round(b * shade));

            for (int j = 0; j < slices; j++) {
                float theta1 = (float) (2.0 * Math.PI * j / slices);
                float theta2 = (float) (2.0 * Math.PI * (j + 1) / slices);

                float x1 = (float) (Math.sin(phi1) * Math.cos(theta1));
                float y1 = (float) Math.cos(phi1);
                float z1 = (float) (Math.sin(phi1) * Math.sin(theta1));

                float x2 = (float) (Math.sin(phi1) * Math.cos(theta2));
                float y2 = (float) Math.cos(phi1);
                float z2 = (float) (Math.sin(phi1) * Math.sin(theta2));

                float x3 = (float) (Math.sin(phi2) * Math.cos(theta2));
                float y3 = (float) Math.cos(phi2);
                float z3 = (float) (Math.sin(phi2) * Math.sin(theta2));

                float x4 = (float) (Math.sin(phi2) * Math.cos(theta1));
                float y4 = (float) Math.cos(phi2);
                float z4 = (float) (Math.sin(phi2) * Math.sin(theta1));

                if (!invert) {
                    emit(vc, m, n, x1 * radius, y1 * radius, z1 * radius, x1, y1, z1, sr, sg, sb, a);
                    emit(vc, m, n, x2 * radius, y2 * radius, z2 * radius, x2, y2, z2, sr, sg, sb, a);
                    emit(vc, m, n, x3 * radius, y3 * radius, z3 * radius, x3, y3, z3, sr, sg, sb, a);
                    emit(vc, m, n, x4 * radius, y4 * radius, z4 * radius, x4, y4, z4, sr, sg, sb, a);
                } else {
                    emit(vc, m, n, x4 * radius, y4 * radius, z4 * radius, -x4, -y4, -z4, sr, sg, sb, a);
                    emit(vc, m, n, x3 * radius, y3 * radius, z3 * radius, -x3, -y3, -z3, sr, sg, sb, a);
                    emit(vc, m, n, x2 * radius, y2 * radius, z2 * radius, -x2, -y2, -z2, sr, sg, sb, a);
                    emit(vc, m, n, x1 * radius, y1 * radius, z1 * radius, -x1, -y1, -z1, sr, sg, sb, a);
                }
            }
        }
    }

    private void drawRing(VertexConsumer vc, Matrix4f m, Matrix3f n, float rIn, float rOut,
                          int r, int g, int b, int a, int segs) {
        for (int i = 0; i < segs; i++) {
            float a1 = (float) (2.0 * Math.PI * i / segs);
            float a2 = (float) (2.0 * Math.PI * (i + 1) / segs);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float c2 = (float) Math.cos(a2), s2 = (float) Math.sin(a2);
            emit(vc, m, n, c1 * rIn, s1 * rIn, 0, 0, 0, 1, r, g, b, a);
            emit(vc, m, n, c1 * rOut, s1 * rOut, 0, 0, 0, 1, r, g, b, a);
            emit(vc, m, n, c2 * rOut, s2 * rOut, 0, 0, 0, 1, r, g, b, a);
            emit(vc, m, n, c2 * rIn, s2 * rIn, 0, 0, 0, 1, r, g, b, a);
        }
    }

    private void emit(VertexConsumer vc, Matrix4f m, Matrix3f n, float x, float y, float z,
                      float nx, float ny, float nz, int r, int g, int b, int a) {
        vc.vertex(m, x, y, z)
                .color(r, g, b, a)
                .uv(0.5f, 0.5f)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(0xF000F0)
                .normal(n, nx, ny, nz)
                .endVertex();
    }
}
