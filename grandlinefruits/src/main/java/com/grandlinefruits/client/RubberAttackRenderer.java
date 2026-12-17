package com.grandlinefruits.client;

import com.grandlinefruits.GrandLineFruitsMod;
import com.grandlinefruits.ability.AttackStyle;
import com.grandlinefruits.entity.RubberAttackEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.ResourceLocation;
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
        float maxTicks = Math.max(2f, entity.getMaxTicks());
        float progress = Mth.clamp((entity.tickCount + partialTick) / maxTicks, 0f, 1f);
        int alpha = progress > 0.78f ? Mth.clamp((int) ((1.0f - (progress - 0.78f) / 0.22f) * 255f), 40, 255) : 255;

        // Anime cel-shaded palette: Base rubber skin / Armament Haki obsidian-crimson / Gear 5 Nika ivory-gold / Flame
        int baseRgb = 0xF2C09E;
        int rimRgb = 0xD68C68;
        if (entity.isNika()) {
            baseRgb = 0xFAF6FF;
            rimRgb = 0xFFD966;
        }
        if (entity.hasHaki()) {
            baseRgb = 0x1E1228;
            rimRgb = 0xC82864;
        }
        if (entity.hasFlame()) {
            rimRgb = 0xFF6B1E;
            if (!entity.hasHaki()) baseRgb = 0xFF8C32;
        }

        // 1. Smooth tapered non-blocky arm/leg stretching directly from the player's body!
        if (!entity.isDetached() && relStart.lengthSqr() > 0.02) {
            int segs = style == AttackStyle.CULVERIN ? 14 : 8;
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
                    double elbow = Math.sin(t * Math.PI * 2.5) * 1.35 * Math.sin(t * Math.PI);
                    pt = pt.add(right.scale(elbow));
                }
                chain[i] = pt;
            }
            float baseRad = 0.14f * Math.min(1.8f, scale);
            float wristRad = 0.19f * scale;
            SmoothMeshRenderer.drawSmoothLimbChain(bufferSource, ps, chain, baseRad, wristRad,
                    10, baseRgb, rimRgb, alpha, entity.hasHaki(), packedLight);
        }

        // 2. Sculpted non-blocky Strike Tip (Fist / Open Palm / Giant Foot / 3D Lightning Spear)
        boolean rightHand = entity.getSideOffset() >= 0f;
        if (style == AttackStyle.LIGHTNING_SPEAR) {
            Vec3 tail = dir.scale(-3.8);
            Vec3 tip = dir.scale(2.8);
            SmoothMeshRenderer.drawLightningArc(bufferSource, ps, tail, tip, 0.16f, 0.42f, 9,
                    0xFFF8D6, 0xFFCC22, 240, entity.getId() * 31L + entity.tickCount);
            SmoothMeshRenderer.drawLightningArc(bufferSource, ps, tail.scale(0.8), tip.scale(0.9), 0.09f, 0.65f, 8,
                    0xFFFFFF, 0xFFE866, 200, entity.getId() * 97L + entity.tickCount * 3L);
            SmoothMeshRenderer.drawShockRing(bufferSource, ps, Vec3.ZERO, dir, 0.35f, 1.35f, 16,
                    0xFFFFFF, 0xFFD93B, 195);
        } else if (style == AttackStyle.BAZOOKA) {
            SmoothMeshRenderer.drawSculptedPalm(bufferSource, ps, Vec3.ZERO, dir, scale * 0.95f,
                    baseRgb, rimRgb, alpha, entity.hasHaki(), rightHand, packedLight);
        } else if (style == AttackStyle.WHIP || style == AttackStyle.OVERHEAD_SLAM) {
            SmoothMeshRenderer.drawSculptedFoot(bufferSource, ps, Vec3.ZERO, dir, scale * 0.95f,
                    baseRgb, rimRgb, alpha, entity.hasHaki(), packedLight);
        } else {
            SmoothMeshRenderer.drawSculptedFist(bufferSource, ps, Vec3.ZERO, dir, scale * 0.95f,
                    baseRgb, rimRgb, alpha, entity.hasHaki(), rightHand, packedLight);
        }

        // 3. Multi-layered anime VFXs (Shockwave cones, helical flames, Conqueror's Haki lightning, Nika stars!)
        int vfxRgb = entity.hasFlame() ? 0xFF7024 : (entity.isNika() ? 0xFFE88A : (entity.hasHaki() ? 0xCC3388 : 0xDCEEFF));
        if (style == AttackStyle.WHIP) {
            SmoothMeshRenderer.drawSweepingRibbon(bufferSource, ps, relStart, dir, 4.4f * scale, 1.3f, 20,
                    entity.isNika() ? 0xFFF3B8 : 0xDDF0FF, 195);
        } else if (style == AttackStyle.STAR_GUN) {
            SmoothMeshRenderer.drawStarRing(bufferSource, ps, Vec3.ZERO, dir, 1.85f * scale, 5, 0xFFD93B, 225);
            SmoothMeshRenderer.drawShockRing(bufferSource, ps, Vec3.ZERO, dir, 0.6f * scale, 1.7f * scale, 18,
                    0xFFFFFF, 0xFFD93B, 185);
        } else if (style != AttackStyle.LIGHTNING_SPEAR) {
            SmoothMeshRenderer.drawShockwaveCone(bufferSource, ps, dir.scale(0.35 * scale), dir,
                    0.92f * scale, 2.35f * scale, 14, vfxRgb, 150);
            if (style == AttackStyle.BAJRANG || style == AttackStyle.GIGANT) {
                SmoothMeshRenderer.drawShockRing(bufferSource, ps, Vec3.ZERO, dir,
                        0.75f * scale, 1.45f * scale, 20, 0xFFFFFF, vfxRgb, 195);
            }
        }

        if (entity.hasFlame() && relStart.lengthSqr() > 0.05) {
            float phase = (entity.tickCount + partialTick) * 0.85f;
            SmoothMeshRenderer.drawSpiralRibbon(bufferSource, ps, relStart, Vec3.ZERO,
                    0.55f * scale, 2.2f, phase, 0.34f * scale, 14, 0xFFE66D, 0xFF3314, 210);
            SmoothMeshRenderer.drawSpiralRibbon(bufferSource, ps, relStart, Vec3.ZERO,
                    0.42f * scale, 2.2f, phase + Mth.PI, 0.24f * scale, 14, 0xFF6B22, 0xBB1100, 175);
        }

        if ((entity.hasHaki() && scale >= 1.5f) || entity.hasLightning()) {
            Vec3 arcStart = relStart.lengthSqr() > 0.05 ? relStart.lerp(Vec3.ZERO, 0.35) : dir.scale(-1.5 * scale);
            int core = entity.hasLightning() ? 0xFFF4B8 : 0xFF3377;
            int glow = entity.hasLightning() ? 0xFFCC22 : 0x2A0A1E;
            SmoothMeshRenderer.drawLightningArc(bufferSource, ps, arcStart, dir.scale(0.4 * scale),
                    0.08f * Math.min(2.0f, scale), 0.55f * Math.min(2.2f, scale), 7,
                    core, glow, 210, entity.getId() * 17L + entity.tickCount);
        }
    }
}
