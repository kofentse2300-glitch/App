package com.tacticalarmory.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tacticalarmory.destruction.CollapsedStructureEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class CollapsedStructureRenderer extends EntityRenderer<CollapsedStructureEntity> {
    private final BlockRenderDispatcher blockRenderer;

    public CollapsedStructureRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.blockRenderer = ctx.getBlockRenderDispatcher();
    }

    @Override
    public void render(CollapsedStructureEntity entity, float entityYaw, float partialTick,
                       PoseStack ps, MultiBufferSource bufferSource, int packedLight) {
        var parts = entity.getBlockParts();
        if (parts.isEmpty()) return;

        float tx = Mth.lerp(partialTick, entity.prevTiltX, entity.getTiltX());
        float tz = Mth.lerp(partialTick, entity.prevTiltZ, entity.getTiltZ());

        ps.pushPose();
        // Pivot around base center so the entire structure tips & stays tilted cleanly!
        ps.mulPose(Axis.XP.rotationDegrees(tx));
        ps.mulPose(Axis.ZP.rotationDegrees(tz));

        for (CollapsedStructureEntity.BlockPart part : parts) {
            ps.pushPose();
            ps.translate(part.relPos().getX() - 0.5D, part.relPos().getY(), part.relPos().getZ() - 0.5D);
            blockRenderer.renderSingleBlock(part.state(), ps, bufferSource, packedLight, OverlayTexture.NO_OVERLAY);
            ps.popPose();
        }
        ps.popPose();
        super.render(entity, entityYaw, partialTick, ps, bufferSource, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(CollapsedStructureEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
