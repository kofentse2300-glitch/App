package com.toonphysics.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.toonphysics.core.CartoonMath;
import com.toonphysics.core.DoodleKind;
import com.toonphysics.entity.DoodlePropEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** High-detail cel-shaded 3D renderers for ACME Anvil, Helical Bouncy Spring, and Cartoon Bomb. */
public class DoodlePropRenderer extends EntityRenderer<DoodlePropEntity> {
    public DoodlePropRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.48F;
    }

    @Override
    public void render(DoodlePropEntity entity, float yaw, float partialTicks, PoseStack ps,
                       MultiBufferSource buffer, int packedLight) {
        DoodleKind kind = entity.getPropKind();
        float t = entity.getPropAge() + partialTicks;
        float pop = t < 9.0F ? CartoonMath.ease(t / 9.0F, CartoonMath.Easing.ELASTIC) : 1.0F;

        ps.pushPose();
        ps.scale(pop, pop, pop);

        if (kind == DoodleKind.ANVIL) {
            renderAnvil(entity, t, ps, buffer, packedLight);
        } else if (kind == DoodleKind.BOMB) {
            renderBomb(entity, t, ps, buffer, packedLight);
        } else {
            renderSpring(entity, t, partialTicks, ps, buffer, packedLight);
        }

        ps.popPose();
        super.render(entity, yaw, partialTicks, ps, buffer, packedLight);
    }

    private void renderAnvil(DoodlePropEntity entity, float t, PoseStack ps, MultiBufferSource buf, int light) {
        float ol = 0.026F;
        int dark = 0xFF232833;
        int mid = 0xFF3E4759;
        int top = 0xFF6B778D;
        int shine = 0xFFE2E8F0;

        // Nervous quiver while hovering before plummeting!
        Vec3 v = entity.getDeltaMovement();
        if (t < 15.0F) {
            float vib = 0.038F * (t / 15.0F);
            ps.translate(Math.sin(t * 3.8F) * vib, Math.cos(t * 4.4F) * vib * 0.5F, Math.sin(t * 2.9F) * vib);
        } else if (v.y < -0.35) {
            // Vertical speed stretch as it plummets!
            float st = CartoonMath.clamp((float) (-v.y) * 0.35F, 0.0F, 0.45F);
            ps.scale(1.0F - st * 0.32F, 1.0F + st, 1.0F - st * 0.32F);
        }

        // Broad beveled feet
        RenderHelper3D.box(ps, buf, -0.56F, 0.0F, -0.34F, 0.56F, 0.14F, 0.34F, dark, light, ol);
        RenderHelper3D.box(ps, buf, -0.44F, 0.14F, -0.27F, 0.44F, 0.25F, 0.27F, mid, light, ol * 0.9F);
        // Sculpted concave waist (2 tapered layers)
        RenderHelper3D.box(ps, buf, -0.28F, 0.25F, -0.20F, 0.28F, 0.40F, 0.20F, dark, light, ol * 0.85F);
        RenderHelper3D.box(ps, buf, -0.34F, 0.40F, -0.24F, 0.34F, 0.56F, 0.24F, mid, light, ol * 0.85F);
        // Heavy upper anvil table
        RenderHelper3D.box(ps, buf, -0.60F, 0.56F, -0.38F, 0.42F, 0.96F, 0.38F, mid, light, ol);
        // Tapered hardy heel on -X
        RenderHelper3D.box(ps, buf, -0.78F, 0.72F, -0.28F, -0.58F, 0.95F, 0.28F, dark, light, ol * 0.9F);
        // Smooth curved tapered 10-sided conical horn on +X!
        RenderHelper3D.frustumX(ps, buf, 0.38F, 0.78F, 0.0F, 0.24F, 0.74F, 0.82F, 0.0F, 0.14F, 10, mid, false, false, light, ol);
        RenderHelper3D.frustumX(ps, buf, 0.74F, 0.82F, 0.0F, 0.14F, 1.06F, 0.86F, 0.0F, 0.025F, 10, top, false, true, light, ol * 0.9F);
        // Polished steel striking face & bright cartoon sheen strip
        RenderHelper3D.box(ps, buf, -0.74F, 0.96F, -0.34F, 0.40F, 1.02F, 0.34F, top, light, ol * 0.7F);
        RenderHelper3D.box(ps, buf, -0.52F, 1.025F, 0.10F, 0.22F, 1.045F, 0.24F, shine, LightTexture.FULL_BRIGHT, 0.0F);
        // Classic bold golden "ACME" emblem star plaques on both sides
        RenderHelper3D.star3D(ps, buf, -0.10F, 0.76F, 0.40F, 0.14F, 0.06F, 0.022F, 0xFFFFC11E, LightTexture.FULL_BRIGHT, 0.015F);
        RenderHelper3D.star3D(ps, buf, -0.10F, 0.76F, -0.40F, 0.14F, 0.06F, 0.022F, 0xFFFFC11E, LightTexture.FULL_BRIGHT, 0.015F);
    }

    private void renderSpring(DoodlePropEntity entity, float t, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        float ol = 0.024F;
        int ba = entity.getBounceAnim();
        float stretch;
        if (ba > 0) {
            float u = 1.0F - ((ba - pt) / 12.0F);
            stretch = 1.0F + 1.45F * (float) Math.sin(u * Math.PI * 2.5F) * (1.0F - u * 0.65F);
            stretch = CartoonMath.clamp(stretch, 0.42F, 2.45F);
        } else {
            // Subtle lively idle breathing wobble
            stretch = 1.0F + 0.06F * (float) Math.sin(t * 0.22F);
        }

        float coilH = 0.56F * stretch;
        // Heavy 12-sided riveted brass base plate
        RenderHelper3D.frustumY(ps, buf, 0, 0.0F, 0, 0.56F, 0.12F, 0.48F, 12, 0xFFFFC11E, true, true, light, ol);
        RenderHelper3D.frustumY(ps, buf, 0, 0.12F, 0, 0.42F, 0.17F, 0.36F, 12, 0xFFD98A0C, false, true, light, ol * 0.8F);
        for (int i = 0; i < 6; i++) {
            double ang = i * Math.PI / 3.0;
            RenderHelper3D.sphere(ps, buf, (float) Math.cos(ang) * 0.48F, 0.12F, (float) Math.sin(ang) * 0.48F,
                    0.036F, 0.028F, 0.036F, 6, 4, 0xFF2B303A, light, 0.0F);
        }

        // True smooth 3D helical steel wire coil!
        RenderHelper3D.helixCoil(ps, buf, 0, 0.18F, 0, 0.34F, 0.052F, coilH, 4.0F, 38, 7, 0xFFB8C7DC, light, ol * 0.72F);

        // Plump bouncy crimson cushion top pad (16-sided beveled cylinder!)
        float topY = 0.18F + coilH;
        float padScale = 1.0F + (1.0F - stretch) * 0.18F;
        padScale = CartoonMath.clamp(padScale, 0.86F, 1.24F);
        RenderHelper3D.frustumY(ps, buf, 0, topY, 0, 0.52F * padScale, topY + 0.08F, 0.60F * padScale, 16, 0xFFBA1C1C, true, false, light, ol);
        RenderHelper3D.frustumY(ps, buf, 0, topY + 0.08F, 0, 0.60F * padScale, topY + 0.22F, 0.55F * padScale, 16, 0xFFE52B2B, false, true, light, ol);
        // Cream target bullseye ring + embossed 3D golden star
        RenderHelper3D.frustumY(ps, buf, 0, topY + 0.22F, 0, 0.38F * padScale, topY + 0.245F, 0.36F * padScale, 16, 0xFFFFF2D1, false, true, light, 0.0F);
        ps.pushPose();
        ps.translate(0, topY + 0.265F, 0);
        ps.mulPose(Axis.XP.rotationDegrees(-90.0F));
        RenderHelper3D.star3D(ps, buf, 0, 0, 0, 0.22F * padScale, 0.095F * padScale, 0.025F, 0xFFFFC11E, LightTexture.FULL_BRIGHT, 0.015F);
        ps.popPose();
    }

    private void renderBomb(DoodlePropEntity entity, float t, PoseStack ps, MultiBufferSource buf, int light) {
        float ol = 0.028F;
        ps.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));

        float fuseU = CartoonMath.clamp(t / 38.0F, 0.0F, 1.0F);
        // Swells massively with frantic red pulsing right before KA-BOOM!
        float swell = 1.0F + fuseU * fuseU * 0.85F + (float) Math.sin(t * (0.9F + fuseU * 2.8F)) * (0.06F + 0.16F * fuseU);
        float waddle = (float) Math.sin(t * 1.45F) * 14.0F;

        // Scuttling cartoon yellow shoes on stubby rubber-hose legs
        float step = (float) Math.sin(t * 1.65F) * 0.18F;
        float liftL = Math.max(0.0F, (float) Math.cos(t * 1.65F)) * 0.09F;
        float liftR = Math.max(0.0F, -(float) Math.cos(t * 1.65F)) * 0.09F;
        RenderHelper3D.tubeBezier(ps, buf, -0.16F, 0.24F, 0, -0.20F, 0.14F, step * 0.5F, -0.18F, 0.05F + liftL, step,
                0.036F, 0.034F, 4, 6, 0xFF18161C, light, 0.012F);
        RenderHelper3D.tubeBezier(ps, buf, 0.16F, 0.24F, 0, 0.20F, 0.14F, -step * 0.5F, 0.18F, 0.05F + liftR, -step,
                0.036F, 0.034F, 4, 6, 0xFF18161C, light, 0.012F);
        RenderHelper3D.cartoonShoe(ps, buf, -0.18F, liftL, step, 0.88F, 0xFFFFC11E, light);
        RenderHelper3D.cartoonShoe(ps, buf, 0.18F, liftR, -step, 0.88F, 0xFFFFC11E, light);

        // Bomb body (waddles & swells!)
        ps.pushPose();
        ps.translate(0.0, 0.56 * (0.7 + 0.3 * swell), 0.0);
        ps.mulPose(Axis.ZP.rotationDegrees(waddle));
        ps.scale(swell, swell * (1.0F - 0.08F * (float) Math.sin(t * 2.2F)), swell);

        boolean flashRed = fuseU > 0.58F && ((int) (t * (0.6F + fuseU * 1.2F)) % 2 == 0);
        int bodyCol = flashRed ? 0xFFFF3322 : 0xFF201D29;
        // True smooth 14x10 cel-shaded sphere!
        RenderHelper3D.sphere(ps, buf, 0, 0, 0, 0.44F, 0.43F, 0.44F, 14, 10, bodyCol, flashRed ? LightTexture.FULL_BRIGHT : light, ol);
        // Glossy curved cream specular highlight oval
        RenderHelper3D.sphere(ps, buf, -0.16F, 0.21F, 0.31F, 0.12F, 0.08F, 0.06F, 7, 5, 0xFFFFF8E8, LightTexture.FULL_BRIGHT, 0.0F);
        RenderHelper3D.sphere(ps, buf, -0.24F, 0.11F, 0.34F, 0.045F, 0.04F, 0.03F, 5, 4, 0xFFFFF8E8, LightTexture.FULL_BRIGHT, 0.0F);
        // Angry expressive cartoon eyes on the bomb!
        RenderHelper3D.cartoonEye(ps, buf, -0.11F, 0.04F, 0.38F, 0.072F, 1.0F, light);
        RenderHelper3D.cartoonEye(ps, buf, 0.11F, 0.04F, 0.38F, 0.072F, 1.0F, light);

        // Flared brass neck collar
        RenderHelper3D.frustumY(ps, buf, 0, 0.38F, 0, 0.15F, 0.50F, 0.19F, 10, 0xFFFFC11E, false, true, light, ol * 0.85F);
        RenderHelper3D.frustumY(ps, buf, 0, 0.49F, 0, 0.14F, 0.53F, 0.14F, 10, 0xFF18161C, false, true, light, 0.0F);

        // Smooth shrinking curling rope fuse + blazing 3D spark star!
        float fLen = CartoonMath.clamp(1.0F - fuseU * 0.82F, 0.18F, 1.0F);
        float whip = (float) Math.sin(t * 1.4F) * 0.09F * fLen;
        float tipX = 0.28F * fLen + whip;
        float tipY = 0.52F + 0.32F * fLen;
        float tipZ = 0.08F * fLen - whip * 0.6F;
        RenderHelper3D.tubeBezier(ps, buf, 0, 0.50F, 0, 0.10F * fLen, 0.52F + 0.38F * fLen, 0.0F,
                tipX, tipY, tipZ, 0.036F, 0.028F, 6, 6, 0xFFB07D4F, light, 0.012F);

        ps.pushPose();
        ps.translate(tipX, tipY, tipZ);
        ps.mulPose(Axis.YP.rotationDegrees(t * 26.0F));
        ps.mulPose(Axis.ZP.rotationDegrees(t * 19.0F));
        float spSize = 0.13F + 0.05F * (float) Math.sin(t * 3.1F);
        int spCol = ((int) t % 2 == 0) ? 0xFFFFE033 : 0xFFFF5511;
        RenderHelper3D.star3D(ps, buf, 0, 0, 0, spSize, spSize * 0.42F, 0.028F, spCol, LightTexture.FULL_BRIGHT, 0.014F);
        ps.popPose();

        // Subtle warning danger ring on floor during final second
        if (fuseU > 0.55F) {
            VertexConsumer tvc = buf.getBuffer(RenderType.entityTranslucent(RenderHelper3D.WHITE));
            ps.pushPose();
            ps.translate(0, -0.48, 0);
            float rr = 0.85F + fuseU * 1.45F;
            RenderHelper3D.ring3D(ps, tvc, rr - 0.12F, rr, 20, 1.0F, 0.22F, 0.14F, 0.45F * fuseU, LightTexture.FULL_BRIGHT);
            ps.popPose();
        }
        ps.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(DoodlePropEntity entity) {
        return RenderHelper3D.WHITE;
    }
}
