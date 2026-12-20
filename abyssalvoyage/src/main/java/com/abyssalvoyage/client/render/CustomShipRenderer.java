package com.abyssalvoyage.client.render;

import com.abyssalvoyage.core.ShipBlueprint;
import com.abyssalvoyage.entity.CustomShipEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

public class CustomShipRenderer extends EntityRenderer<CustomShipEntity> {
    private final BlockRenderDispatcher blockRenderer;

    public CustomShipRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.blockRenderer = ctx.getBlockRenderDispatcher();
    }

    @Override
    public void render(CustomShipEntity entity, float entityYaw, float partialTick, PoseStack ps, MultiBufferSource buffer, int packedLight) {
        ShipBlueprint bp = entity.getBlueprint();
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        ps.mulPose(Axis.XP.rotationDegrees(entity.getPitchDeg()));
        ps.mulPose(Axis.ZP.rotationDegrees(entity.getRollDeg()));

        for (ShipBlueprint.Voxel v : bp.getVoxels()) {
            ps.pushPose();
            ps.translate(v.lx() - 0.5, v.ly(), v.lz() - 0.5);
            blockRenderer.renderSingleBlock(v.state(), ps, buffer, packedLight, OverlayTexture.NO_OVERLAY);
            ps.popPose();
        }
        ps.popPose();
        super.render(entity, entityYaw, partialTick, ps, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(CustomShipEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
