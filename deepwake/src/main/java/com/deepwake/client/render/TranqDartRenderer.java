package com.deepwake.client.render;

import com.deepwake.entity.TranqDartProjectile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class TranqDartRenderer extends EntityRenderer<TranqDartProjectile> {
    private static final ResourceLocation TEX = new ResourceLocation("minecraft", "textures/block/light_blue_concrete.png");

    public TranqDartRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(TranqDartProjectile entity, float yaw, float partialTick, PoseStack ps, MultiBufferSource buf, int light) {
        VertexConsumer line = buf.getBuffer(RenderType.lines());
        line.vertex(ps.last().pose(), 0, 0, -0.35f).color(56, 189, 248, 255).normal(0, 1, 0).endVertex();
        line.vertex(ps.last().pose(), 0, 0, 0.35f).color(240, 249, 255, 255).normal(0, 1, 0).endVertex();
        super.render(entity, yaw, partialTick, ps, buf, light);
    }

    @Override public ResourceLocation getTextureLocation(TranqDartProjectile entity) { return TEX; }
}
