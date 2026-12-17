package com.grandlinefruits.client;

import com.grandlinefruits.GrandLineFruitsMod;
import com.grandlinefruits.ability.AttackStyle;
import com.grandlinefruits.entity.RubberAttackEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class RubberAttackRenderer extends GeoEntityRenderer<RubberAttackEntity> {
    public RubberAttackRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new GeoModel<>() {
            @Override
            public ResourceLocation getModelResource(RubberAttackEntity animatable) {
                return new ResourceLocation(GrandLineFruitsMod.MOD_ID, "geo/rubber_attack.geo.json");
            }

            @Override
            public ResourceLocation getTextureResource(RubberAttackEntity animatable) {
                return new ResourceLocation(GrandLineFruitsMod.MOD_ID, "textures/entity/rubber_attack.png");
            }

            @Override
            public ResourceLocation getAnimationResource(RubberAttackEntity animatable) {
                return new ResourceLocation(GrandLineFruitsMod.MOD_ID, "animations/rubber_attack.animation.json");
            }
        });
    }

    @Override
    public void render(RubberAttackEntity entity, float entityYaw, float partialTick,
                       PoseStack ps, MultiBufferSource bufferSource, int packedLight) {
        Vec3 pos = entity.getPosition(partialTick);
        Vec3 anchor = entity.getLiveOwnerAnchor(partialTick);
        Vec3 relStart = anchor.subtract(pos);
        Vec3 dir = entity.getDir();
        float scale = entity.getScale();
        AttackStyle style = entity.getStyle();

        // Color palette based on Gear / Haki / Flame / Nika
        int r = 242, g = 192, b = 158;
        if (entity.isNika()) {
            r = 250; g = 246; b = 255;
        } else if (entity.hasHaki()) {
            r = 46; g = 22; b = 58;
        }
        if (entity.hasFlame()) {
            r = 255; g = 112; b = 32;
        }

        // 1. Render smooth tapered non-blocky arm/leg stretching directly from the player's body!
        if (!entity.isDetached()) {
            int segs = style == AttackStyle.CULVERIN ? 12 : 7;
            Vec3[] chain = new Vec3[segs];
            Vec3 right = dir.cross(new Vec3(0, 1, 0));
            if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
            else right = right.normalize();

            for (int i = 0; i < segs; i++) {
                float t = (float) i / (segs - 1);
                Vec3 pt = new Vec3(
                        Mth.lerp(t, relStart.x, 0.0),
                        Mth.lerp(t, relStart.y, 0.0),
                        Mth.lerp(t, relStart.z, 0.0));
                if (style == AttackStyle.CULVERIN && i > 0 && i < segs - 1) {
                    double elbow = Math.sin(t * Math.PI * 2.5) * 1.45;
                    pt = pt.add(right.scale(elbow));
                }
                chain[i] = pt;
            }
            float baseRad = 0.14f * Math.min(1.8f, scale);
            float wristRad = 0.18f * scale;
            SmoothMeshRenderer.drawSmoothLimbChain(ps, chain, baseRad, wristRad, 12, r, g, b, 242);
        }

        // 2. Render non-blocky layered VFX meshes (shockwaves, sweeping ribbons, stars, lightning)
        if (style == AttackStyle.WHIP) {
            SmoothMeshRenderer.drawSweepingRibbon(ps, relStart, dir, 4.5f * scale, 1.35f, 20,
                    entity.isNika() ? 255 : 220, entity.isNika() ? 245 : 230, 255, 195);
        } else if (style == AttackStyle.STAR_GUN) {
            SmoothMeshRenderer.drawStarRing(ps, Vec3.ZERO, dir, 1.65f * scale, 5, 255, 224, 90, 220);
        } else if (style == AttackStyle.LIGHTNING_SPEAR) {
            Vec3[] bolt = new Vec3[8];
            for (int i = 0; i < bolt.length; i++) {
                float t = (float) i / (bolt.length - 1);
                double jx = (i == 0 || i == bolt.length - 1) ? 0 : Math.sin(i * 2.7 + entity.tickCount) * 0.45;
                double jy = (i == 0 || i == bolt.length - 1) ? 0 : Math.cos(i * 3.1 + entity.tickCount) * 0.45;
                bolt[i] = dir.scale((t - 0.5) * 5.2).add(jx, jy, 0);
            }
            SmoothMeshRenderer.drawSmoothLimbChain(ps, bolt, 0.22f, 0.04f, 8, 255, 232, 92, 235);
        } else {
            // Smooth Mach shockwave cone around fist
            int sr = entity.hasFlame() ? 255 : (entity.isNika() ? 255 : (entity.hasHaki() ? 186 : 235));
            int sg = entity.hasFlame() ? 128 : (entity.isNika() ? 242 : (entity.hasHaki() ? 72 : 244));
            int sb = entity.hasFlame() ? 36 : (entity.isNika() ? 165 : (entity.hasHaki() ? 225 : 255));
            SmoothMeshRenderer.drawShockwaveCone(ps, dir.scale(0.35 * scale), dir,
                    0.85f * scale, 2.2f * scale, 14, sr, sg, sb, 140);
        }

        // 3. Render sculpted GeckoLib fist tip (except pure lightning spear)
        if (style != AttackStyle.LIGHTNING_SPEAR) {
            ps.pushPose();
            float yaw = (float) (Mth.atan2(dir.x, dir.z) * Mth.RAD_TO_DEG);
            float pitch = (float) (Math.asin(Mth.clamp(-dir.y, -1.0, 1.0)) * Mth.RAD_TO_DEG);
            ps.mulPose(Axis.YP.rotationDegrees(yaw));
            ps.mulPose(Axis.XP.rotationDegrees(pitch));
            ps.scale(scale, scale, scale);
            super.render(entity, entityYaw, partialTick, ps, bufferSource, packedLight);
            ps.popPose();
        }
    }
}
