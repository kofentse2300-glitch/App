package com.toonphysics.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.toonphysics.entity.RugPullBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

public class RugPullBlockRenderer extends EntityRenderer<RugPullBlockEntity> {
    private final BlockRenderDispatcher blockRenderer;

    public RugPullBlockRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.blockRenderer = ctx.getBlockRenderDispatcher();
        this.shadowRadius = 0.45F;
    }

    @Override
    public void render(RugPullBlockEntity entity, float yaw, float partialTicks, PoseStack ps,
                       MultiBufferSource buffer, int packedLight) {
        float t = entity.getAge() + partialTicks;
        ps.pushPose();
        ps.translate(0.0, 0.5, 0.0);
        Direction fwd = entity.getForwardFacing();
        ps.mulPose(Axis.YP.rotationDegrees(-fwd.toYRot()));
        float curl = entity.isSurfaceLayer() ? (-t * 32.0F) : (t * 19.0F);
        ps.mulPose(Axis.XP.rotationDegrees(curl));
        ps.mulPose(Axis.ZP.rotationDegrees((float) Math.sin(t * 0.8F + entity.getId()) * 14.0F));
        float squash = entity.isSurfaceLayer() ? (0.82F + 0.34F * (float) Math.sin(t * 0.72F)) : 0.90F;
        ps.scale(1.06F, squash, 1.04F / squash);
        ps.translate(-0.5, -0.5, -0.5);
        blockRenderer.renderSingleBlock(entity.getBlockState(), ps, buffer, packedLight, OverlayTexture.NO_OVERLAY);
        ps.popPose();
        super.render(entity, yaw, partialTicks, ps, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(RugPullBlockEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
