package com.portalgun.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.portalgun.core.PortalColor;
import com.portalgun.entity.PortalBoltEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/** Renders the flying PortalBoltEntity as a luminous billboarded energy plasma orb. */
public class PortalBoltRenderer extends EntityRenderer<PortalBoltEntity> {
    private static final ResourceLocation WHITE = new ResourceLocation("minecraft", "textures/misc/white.png");

    public PortalBoltRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(PortalBoltEntity entity, float yaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        PortalColor c = entity.getPortalColor();
        poseStack.pushPose();
        poseStack.translate(0.0, 0.14, 0.0);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());

        VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
        Matrix4f mat = poseStack.last().pose();
        drawDisc(vc, mat, 0.24f, c.r, c.g, c.b, 0.65f, 0.0f);
        drawDisc(vc, mat, 0.13f, c.hotR, c.hotG, c.hotB, 0.98f, 0.01f);
        poseStack.popPose();
    }

    private static void drawDisc(VertexConsumer vc, Matrix4f mat, float radius,
                                 float r, float g, float b, float a, float z) {
        int segs = 12;
        for (int i = 0; i < segs; i += 2) {
            float a0 = (float) ((i / (double) segs) * Math.PI * 2.0);
            float a1 = (float) (((i + 1) / (double) segs) * Math.PI * 2.0);
            float a2 = (float) (((i + 2) / (double) segs) * Math.PI * 2.0);
            vc.vertex(mat, 0, 0, z).color(r, g, b, a).uv(0.5f, 0.5f).overlayCoords(0).uv2(0xF000F0).normal(0, 0, 1).endVertex();
            vc.vertex(mat, (float) Math.cos(a0) * radius, (float) Math.sin(a0) * radius, z).color(r, g, b, 0.0f).uv(0, 0).overlayCoords(0).uv2(0xF000F0).normal(0, 0, 1).endVertex();
            vc.vertex(mat, (float) Math.cos(a1) * radius, (float) Math.sin(a1) * radius, z).color(r, g, b, 0.0f).uv(1, 0).overlayCoords(0).uv2(0xF000F0).normal(0, 0, 1).endVertex();
            vc.vertex(mat, (float) Math.cos(a2) * radius, (float) Math.sin(a2) * radius, z).color(r, g, b, 0.0f).uv(1, 1).overlayCoords(0).uv2(0xF000F0).normal(0, 0, 1).endVertex();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(PortalBoltEntity entity) {
        return WHITE;
    }
}
