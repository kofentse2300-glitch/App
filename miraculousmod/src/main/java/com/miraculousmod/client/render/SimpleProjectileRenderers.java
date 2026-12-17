package com.miraculousmod.client.render;

import com.miraculousmod.client.vfx.MiraculousVfxRenderer;
import com.miraculousmod.entity.AkumaEntity;
import com.miraculousmod.entity.FeatherProjectileEntity;
import com.miraculousmod.entity.MirageDecoyEntity;
import com.miraculousmod.entity.ThrownShieldEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * Custom smooth luminous 3D geometry renderers for projectiles & holographic decoys.
 */
public final class SimpleProjectileRenderers {
    private static final ResourceLocation DUMMY = new ResourceLocation("minecraft", "textures/misc/white.png");

    public static class ShieldRenderer extends EntityRenderer<ThrownShieldEntity> {
        public ShieldRenderer(EntityRendererProvider.Context ctx) { super(ctx); }
        @Override public ResourceLocation getTextureLocation(ThrownShieldEntity e) { return DUMMY; }

        @Override
        public void render(ThrownShieldEntity entity, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
            ps.pushPose();
            ps.translate(0, 0.18, 0);
            ps.mulPose(Axis.YP.rotationDegrees((entity.tickCount + pt) * 38f));
            VertexConsumer vc = buf.getBuffer(RenderType.lightning());
            Matrix4f m = ps.last().pose();
            MiraculousVfxRenderer.drawRing(vc, m, 6, 0.1f, 0.68f, 0x4CFFA0, 0.9f);
            MiraculousVfxRenderer.drawRing(vc, m, 6, 0.0f, 0.34f, 0xA6E26B, 0.75f);
            MiraculousVfxRenderer.drawRing(vc, m, 6, 0.66f, 0.82f, 0xFFFFFF, 0.85f);
            ps.popPose();
        }
    }

    public static class AkumaRenderer extends EntityRenderer<AkumaEntity> {
        public AkumaRenderer(EntityRendererProvider.Context ctx) { super(ctx); }
        @Override public ResourceLocation getTextureLocation(AkumaEntity e) { return DUMMY; }

        @Override
        public void render(AkumaEntity entity, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
            ps.pushPose();
            ps.translate(0, 0.22, 0);
            float flap = Mth.sin((entity.tickCount + pt) * 1.15f) * 0.85f;
            VertexConsumer vc = buf.getBuffer(RenderType.lightning());
            MiraculousVfxRenderer.drawButterfly(vc, ps.last().pose(), 0, 0, 0, 0.55f, flap, 0xC96BFF, 0x2B1040, 0.95f);
            ps.popPose();
        }
    }

    public static class FeatherRenderer extends EntityRenderer<FeatherProjectileEntity> {
        public FeatherRenderer(EntityRendererProvider.Context ctx) { super(ctx); }
        @Override public ResourceLocation getTextureLocation(FeatherProjectileEntity e) { return DUMMY; }

        @Override
        public void render(FeatherProjectileEntity entity, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
            ps.pushPose();
            ps.translate(0, 0.15, 0);
            ps.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
            ps.mulPose(Axis.ZP.rotationDegrees((entity.tickCount + pt) * 24f));
            VertexConsumer vc = buf.getBuffer(RenderType.lightning());
            MiraculousVfxRenderer.drawFeather(vc, ps.last().pose(), 0, 0, 0, 0.72f, 0x1CCAD8, 0xFF4FD8, 0.95f);
            ps.popPose();
        }
    }

    public static class DecoyRenderer extends EntityRenderer<MirageDecoyEntity> {
        public DecoyRenderer(EntityRendererProvider.Context ctx) { super(ctx); }
        @Override public ResourceLocation getTextureLocation(MirageDecoyEntity e) { return DUMMY; }

        @Override
        public void render(MirageDecoyEntity entity, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
            ps.pushPose();
            float bob = Mth.sin((entity.tickCount + pt) * 0.2f) * 0.12f;
            ps.translate(0, 0.08 + bob, 0);
            ps.mulPose(Axis.YP.rotationDegrees(-Mth.lerp(pt, entity.yRotO, entity.getYRot())));
            VertexConsumer vc = buf.getBuffer(RenderType.lightning());
            MiraculousVfxRenderer.drawSilhouette(vc, ps.last().pose(), 1.0f, 0xFFB84D, 0xFFF2D6, 0.62f);
            ps.popPose();
        }
    }
}
