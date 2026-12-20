package com.abyssalvoyage.client.render;

import com.abyssalvoyage.entity.TranqDartProjectile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class TranqDartRenderer extends EntityRenderer<TranqDartProjectile> {
    private static final ResourceLocation TEX = new ResourceLocation("minecraft", "textures/block/white_concrete.png");

    public TranqDartRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(TranqDartProjectile entity, float yaw, float partialTick, PoseStack ps, MultiBufferSource buf, int light) {
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-Mth.lerp(partialTick, entity.yRotO, entity.getYRot())));
        ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTick, entity.xRotO, entity.getXRot())));
        VertexConsumer vc = buf.getBuffer(RenderType.entitySolid(TEX));
        Matrix4f p = ps.last().pose();
        Matrix3f n = ps.last().normal();
        // Glowing cyan syringe vial + brass collar + steel needle + tail fin
        DeepseaBobberRenderer.drawBox(vc, p, n, 0xF000F0, -0.045f, -0.045f, -0.22f, 0.045f, 0.045f, 0.16f, 56, 222, 255);
        DeepseaBobberRenderer.drawBox(vc, p, n, light, -0.055f, -0.055f, 0.16f, 0.055f, 0.055f, 0.22f, 217, 165, 65);
        DeepseaBobberRenderer.drawBox(vc, p, n, light, -0.018f, -0.018f, 0.22f, 0.018f, 0.018f, 0.44f, 225, 232, 240);
        DeepseaBobberRenderer.drawBox(vc, p, n, light, -0.09f, -0.015f, -0.34f, 0.09f, 0.015f, -0.20f, 239, 68, 68);
        DeepseaBobberRenderer.drawBox(vc, p, n, light, -0.015f, -0.09f, -0.34f, 0.015f, 0.09f, -0.20f, 239, 68, 68);
        ps.popPose();
        super.render(entity, yaw, partialTick, ps, buf, light);
    }

    @Override public ResourceLocation getTextureLocation(TranqDartProjectile entity) { return TEX; }
}
