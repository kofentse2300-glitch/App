package com.deepwake.client.render;

import com.deepwake.entity.HarpoonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public class HarpoonRenderer extends EntityRenderer<HarpoonEntity> {
    private static final ResourceLocation TEX = new ResourceLocation("minecraft", "textures/block/iron_block.png");

    public HarpoonRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(HarpoonEntity entity, float yaw, float partialTick, PoseStack ps, MultiBufferSource buf, int light) {
        VertexConsumer line = buf.getBuffer(RenderType.lines());
        Entity owner = entity.getOwner();
        if (owner != null) {
            Vec3 end = owner.getEyePosition(partialTick).add(0, -0.35, 0).subtract(entity.position());
            line.vertex(ps.last().pose(), 0, 0, 0).color(210, 180, 120, 255).normal(0, 1, 0).endVertex();
            line.vertex(ps.last().pose(), (float) end.x, (float) end.y, (float) end.z).color(210, 180, 120, 255).normal(0, 1, 0).endVertex();
        }
        line.vertex(ps.last().pose(), -0.25f, 0, -0.25f).color(200, 235, 255, 255).normal(0, 1, 0).endVertex();
        line.vertex(ps.last().pose(), 0.25f, 0, 0.25f).color(200, 235, 255, 255).normal(0, 1, 0).endVertex();
        super.render(entity, yaw, partialTick, ps, buf, light);
    }

    @Override public ResourceLocation getTextureLocation(HarpoonEntity entity) { return TEX; }
}
