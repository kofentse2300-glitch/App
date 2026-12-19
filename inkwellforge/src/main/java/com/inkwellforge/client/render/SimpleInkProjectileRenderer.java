package com.inkwellforge.client.render;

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

public class SimpleInkProjectileRenderer<T extends Entity> extends EntityRenderer<T> {
    private static final ResourceLocation WHITE = new ResourceLocation("minecraft", "textures/misc/white.png");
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
        float size = 0.28f;
        boolean pink = false;
        if (entity instanceof InkShotProjectile isp) {
            color = isp.getWeaponType().getColorHex();
            size = isp.isEx() ? 0.52f : 0.26f;
        } else if (entity instanceof BossAttackProjectile bap) {
            color = bap.getColorHex();
            pink = bap.isPinkParryable();
            size = pink ? 0.42f : 0.34f;
        }
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;

        pose.pushPose();
        pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
        pose.mulPose(Axis.YP.rotationDegrees(180.0f));
        pose.mulPose(Axis.ZP.rotationDegrees((entity.tickCount + partialTick) * (isBossProj ? 14.0f : 22.0f)));

        VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();

        // Dark cartoon ink outline quad
        float out = size * 1.28f;
        quad(vc, m, n, out, 20, 14, 18, 255, 0.0f);
        // Vibrant cel core quad
        quad(vc, m, n, size, r, g, b, 255, 0.01f);
        // White vintage gleam
        quad(vc, m, n, size * 0.42f, 255, 252, 240, pink ? 255 : 220, 0.02f);

        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffer, packedLight);
    }

    private void quad(VertexConsumer vc, Matrix4f m, Matrix3f n, float s, int r, int g, int b, int a, float z) {
        vc.vertex(m, -s, -s, z).color(r, g, b, a).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(n, 0, 0, 1).endVertex();
        vc.vertex(m, s, -s, z).color(r, g, b, a).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(n, 0, 0, 1).endVertex();
        vc.vertex(m, s, s, z).color(r, g, b, a).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(n, 0, 0, 1).endVertex();
        vc.vertex(m, -s, s, z).color(r, g, b, a).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(n, 0, 0, 1).endVertex();
    }
}
