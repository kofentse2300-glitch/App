package com.deepwake.client.render;

import com.deepwake.entity.DeepseaBobberEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class DeepseaBobberRenderer extends EntityRenderer<DeepseaBobberEntity> {
    private static final ResourceLocation TEX = new ResourceLocation("minecraft", "textures/block/red_wool.png");

    public DeepseaBobberRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(DeepseaBobberEntity entity, float yaw, float partialTick, PoseStack ps, MultiBufferSource buf, int light) {
        // Draw floating red-and-white bobber cube + fishing line to owner
        VertexConsumer line = buf.getBuffer(RenderType.lines());
        Player owner = entity.getOwnerId() == null ? null : entity.level().getPlayerByUUID(entity.getOwnerId());
        if (owner != null) {
            Vec3 end = owner.getEyePosition(partialTick).add(0, -0.35, 0).subtract(entity.position());
            line.vertex(ps.last().pose(), 0, 0.1f, 0).color(225, 245, 255, 255).normal(0, 1, 0).endVertex();
            line.vertex(ps.last().pose(), (float) end.x, (float) end.y, (float) end.z).color(225, 245, 255, 255).normal(0, 1, 0).endVertex();
        }
        ps.pushPose();
        line.vertex(ps.last().pose(), -0.12f, 0.0f, 0).color(255, 60, 60, 255).normal(0, 1, 0).endVertex();
        line.vertex(ps.last().pose(), 0.12f, 0.25f, 0).color(255, 255, 255, 255).normal(0, 1, 0).endVertex();
        ps.popPose();
        super.render(entity, yaw, partialTick, ps, buf, light);
    }

    @Override public ResourceLocation getTextureLocation(DeepseaBobberEntity entity) { return TEX; }
}
