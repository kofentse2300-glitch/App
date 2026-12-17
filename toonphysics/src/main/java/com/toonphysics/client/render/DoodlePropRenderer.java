package com.toonphysics.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.toonphysics.core.CartoonMath;
import com.toonphysics.core.DoodleKind;
import com.toonphysics.entity.DoodlePropEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Sculpted 3D cartoon renderers for ACME Anvil, Bouncy Spring, and Cartoon Bomb. */
public class DoodlePropRenderer extends EntityRenderer<DoodlePropEntity> {
    public DoodlePropRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.5F;
    }

    @Override
    public void render(DoodlePropEntity entity, float yaw, float partialTicks, PoseStack ps,
                       MultiBufferSource buffer, int packedLight) {
        DoodleKind kind = entity.getPropKind();
        float t = entity.getPropAge() + partialTicks;
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(RenderHelper3D.WHITE));

        ps.pushPose();
        float pop = t < 8.0F ? CartoonMath.ease(t / 8.0F, CartoonMath.Easing.OVERSHOOT) : 1.0F;
        ps.scale(pop, pop, pop);

        if (kind == DoodleKind.ANVIL) {
            // Classic heavy ACME Anvil
            int dark = 0xFF282F3C;
            int steel = 0xFF4B5563;
            int hi = 0xFFCBD5E1;
            RenderHelper3D.coloredBox(ps, vc, -0.44F, 0.0F, -0.32F, 0.44F, 0.22F, 0.32F, dark, packedLight);
            RenderHelper3D.coloredBox(ps, vc, -0.24F, 0.22F, -0.20F, 0.24F, 0.56F, 0.20F, steel, packedLight);
            RenderHelper3D.coloredBox(ps, vc, -0.52F, 0.56F, -0.36F, 0.52F, 0.90F, 0.36F, steel, packedLight);
            RenderHelper3D.coloredBox(ps, vc, 0.52F, 0.64F, -0.20F, 0.78F, 0.88F, 0.20F, dark, packedLight); // horn
            RenderHelper3D.coloredBox(ps, vc, -0.48F, 0.90F, -0.32F, 0.48F, 0.95F, 0.32F, hi, packedLight);   // glint top
        } else if (kind == DoodleKind.BOMB) {
            ps.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
            float fuseU = CartoonMath.clamp(t / 42.0F, 0.0F, 1.0F);
            float pulse = 1.0F + fuseU * 0.45F + (float) Math.sin(t * (0.6F + fuseU * 1.8F)) * 0.12F * fuseU;
            ps.scale(pulse, pulse, pulse);
            int bodyCol = (fuseU > 0.68F && ((int) (t * 0.8F) % 2 == 0)) ? 0xFFE03131 : 0xFF18161C;
            RenderHelper3D.coloredBox(ps, vc, -0.36F, 0.16F, -0.36F, 0.36F, 0.88F, 0.36F, bodyCol, packedLight);
            RenderHelper3D.coloredBox(ps, vc, -0.26F, 0.08F, -0.26F, 0.26F, 0.96F, 0.26F, bodyCol, packedLight);
            RenderHelper3D.coloredBox(ps, vc, -0.42F, 0.28F, -0.26F, 0.42F, 0.76F, 0.26F, bodyCol, packedLight);
            RenderHelper3D.coloredBox(ps, vc, -0.26F, 0.28F, -0.42F, 0.26F, 0.76F, 0.42F, bodyCol, packedLight);
            // Glossy cartoon highlight
            RenderHelper3D.coloredBox(ps, vc, -0.22F, 0.66F, 0.36F, -0.06F, 0.80F, 0.39F, 0xFFF7F1E1, packedLight);
            // Steel cap & curved sparking fuse
            RenderHelper3D.coloredBox(ps, vc, -0.14F, 0.95F, -0.14F, 0.14F, 1.08F, 0.14F, 0xFF64748B, packedLight);
            RenderHelper3D.rubberHoseLimb(ps, vc, 0, 1.08F, 0, 0.12F, 1.32F, 0, 0.28F, 1.26F, 0.06F, 0.03F, 4, 0xFF9C6644, packedLight);
            // Scuttling little feet
            float step = (float) Math.sin(t * 1.2F) * 0.12F;
            RenderHelper3D.coloredBox(ps, vc, -0.22F, 0.0F, step - 0.1F, -0.06F, 0.14F, step + 0.14F, 0xFFFFBC12, packedLight);
            RenderHelper3D.coloredBox(ps, vc, 0.06F, 0.0F, -step - 0.1F, 0.22F, 0.14F, -step + 0.14F, 0xFFFFBC12, packedLight);
        } else {
            // Bouncy coiled spring trampoline
            int ba = entity.getBounceAnim();
            float stretch = ba > 0 ? (1.0F + 0.95F * (float) Math.sin((ba / 10.0F) * Math.PI)) : 1.0F;
            // Gold base
            RenderHelper3D.coloredBox(ps, vc, -0.46F, 0.0F, -0.46F, 0.46F, 0.14F, 0.46F, 0xFFFFBC12, packedLight);
            // Zigzag steel coils
            for (int i = 0; i < 4; i++) {
                float y = 0.16F + i * 0.11F * stretch;
                float off = (i % 2 == 0) ? 0.06F : -0.06F;
                RenderHelper3D.coloredBox(ps, vc, -0.30F + off, y, -0.30F, 0.30F + off, y + 0.055F, 0.30F, 0xFF94A3B8, packedLight);
            }
            // Red bouncy top pad + cream star band
            float topY = 0.18F + 4 * 0.11F * stretch;
            RenderHelper3D.coloredBox(ps, vc, -0.52F, topY, -0.52F, 0.52F, topY + 0.18F, 0.52F, 0xFFE03131, packedLight);
            RenderHelper3D.coloredBox(ps, vc, -0.24F, topY + 0.18F, -0.24F, 0.24F, topY + 0.21F, 0.24F, 0xFFF7F1E1, packedLight);
        }

        ps.popPose();
        super.render(entity, yaw, partialTicks, ps, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(DoodlePropEntity entity) {
        return RenderHelper3D.WHITE;
    }
}
