package com.inkwellforge.client.render;

import com.inkwellforge.core.WeaponType;
import com.inkwellforge.entity.projectile.BossAttackProjectile;
import com.inkwellforge.entity.projectile.InkShotProjectile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Renders EVERY player shooter orb and boss attack at full emissive brightness with
 * zero back-face culling, thick comic ink outline rings, bright inner cores, spinning
 * silhouettes (cogs, diamond cards, homing stars, mortar spheres), and unmistakable
 * hot-pink parry halos!
 */
public class SimpleInkProjectileRenderer<T extends Entity> extends EntityRenderer<T> {
    private final boolean isBossProj;

    public SimpleInkProjectileRenderer(EntityRendererProvider.Context ctx, boolean isBossProj) {
        super(ctx);
        this.isBossProj = isBossProj;
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return InkwellVfxRenderer.WHITE;
    }

    @Override
    public void render(T entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight) {
        int color = 0x3FD8FF;
        float radius = 0.42f;
        boolean pink = false;
        int style = 0;
        boolean isEx = false;
        WeaponType weapon = WeaponType.PEASHOOTER;

        if (entity instanceof InkShotProjectile isp) {
            weapon = isp.getWeaponType();
            color = weapon.getColorHex();
            isEx = isp.isEx();
            radius = isEx ? 0.85f : (weapon == WeaponType.LOBBER ? 0.50f : 0.36f);
        } else if (entity instanceof BossAttackProjectile bap) {
            color = bap.getColorHex();
            pink = bap.isPinkParryable();
            style = bap.getStyle();
            radius = pink ? 0.72f : 0.58f;
        }

        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        float t = entity.tickCount + partialTick;

        // RenderType.entityTranslucent has NO_CULL + full emissive lightmap 0xF000F0!
        VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucent(InkwellVfxRenderer.WHITE));

        pose.pushPose();

        // 1. Thick camera-facing dark comic ink outline ring BEHIND core (never hides the core!)
        pose.pushPose();
        pose.translate(0, 0, -0.05f);
        InkwellVfxRenderer.drawRing(vc, pose, radius * 0.86f, radius * 1.18f, 18, 10, 14, 245, 20);
        pose.popPose();

        // 2. Vibrant full-bright 3D shape core + glossy white specular highlight
        if (!isBossProj && (weapon == WeaponType.CHASER || isEx)) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(t * 20.0f));
            InkwellVfxRenderer.drawStarburst(vc, pose, radius * 1.45f, 4, r, g, b, 255);
            InkwellVfxRenderer.drawStarburst(vc, pose, radius * 0.85f, 4, 255, 255, 240, 255);
            pose.popPose();
            InkwellVfxRenderer.drawSphere(vc, pose, radius * 0.82f, r, g, b, 255, 7, 10);
        } else if (isBossProj && style == 1) {
            // Spinning brass toothed cogwheel / roulette chip!
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(t * 14.0f));
            InkwellVfxRenderer.drawStarburst(vc, pose, radius * 1.38f, 8, 22, 12, 16, 255);
            InkwellVfxRenderer.drawStarburst(vc, pose, radius * 1.24f, 8, r, g, b, 255);
            InkwellVfxRenderer.drawSphere(vc, pose, radius * 0.82f, r, g, b, 255, 7, 10);
            InkwellVfxRenderer.drawRing(vc, pose, radius * 0.36f, radius * 0.56f, 255, 248, 210, 255, 16);
            pose.popPose();
        } else if (isBossProj && style == 2) {
            // Spinning diamond playing card / plasma star!
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(t * 16.0f));
            InkwellVfxRenderer.drawStarburst(vc, pose, radius * 1.50f, 4, 22, 12, 16, 255);
            InkwellVfxRenderer.drawStarburst(vc, pose, radius * 1.34f, 4, r, g, b, 255);
            InkwellVfxRenderer.drawStarburst(vc, pose, radius * 0.72f, 4, 255, 255, 245, 255);
            pose.popPose();
        } else {
            // Crisp cel-shaded 3D sphere!
            InkwellVfxRenderer.drawSphere(vc, pose, radius, r, g, b, 255, 8, 12);
        }

        // Bright specular gleam dot on top-left
        pose.pushPose();
        pose.translate(-radius * 0.30f, radius * 0.32f, radius * 0.60f);
        InkwellVfxRenderer.drawSphere(vc, pose, radius * 0.30f, 255, 254, 245, 255, 5, 8);
        pose.popPose();

        // 3. Motion wake trail beads behind every moving shot (instant Cuphead readability!)
        Vec3 vel = entity.getDeltaMovement();
        if (vel.lengthSqr() > 0.01) {
            Vec3 back = vel.normalize().scale(-1.0);
            for (int i = 1; i <= 2; i++) {
                pose.pushPose();
                pose.translate(back.x * radius * (1.25f * i), back.y * radius * (1.25f * i), back.z * radius * (1.25f * i));
                float tr = radius * (0.58f - i * 0.16f);
                InkwellVfxRenderer.drawSphere(vc, pose, tr, r, g, b, 195 - i * 55, 5, 8);
                pose.popPose();
            }
        }

        // 4. Unmistakable hot-pink pulsing parry halo + spinning 4-point star!
        if (pink) {
            float pulse = 1.0f + (float) Math.sin(t * 0.42f) * 0.18f;
            float ringR = radius * 1.38f * pulse;
            InkwellVfxRenderer.drawRing(vc, pose, ringR, ringR + 0.14f, 255, 76, 224, 255, 20);
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(t * 10.0f));
            InkwellVfxRenderer.drawStarburst(vc, pose, radius * 1.72f * pulse, 4, 255, 190, 245, 180);
            pose.popPose();
        }

        // 5. Giant orbiting energy rings on EX shots!
        if (isEx) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(-t * 18.0f));
            InkwellVfxRenderer.drawRing(vc, pose, radius * 1.25f, radius * 1.44f, 255, 240, 140, 245, 20);
            pose.popPose();
        }

        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffer, packedLight);
    }
}
