package com.tacticalarmory.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tacticalarmory.destruction.CollapsedStructureEntity;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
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
                       PoseStack ps, MultiBufferSource buf, int packedLight) {
        var parts = entity.getBlockParts();
        if (parts.isEmpty()) return;

        float tx = Mth.lerp(partialTick, entity.prevTiltX, entity.getTiltX());
        float tz = Mth.lerp(partialTick, entity.prevTiltZ, entity.getTiltZ());
        int light = LevelRenderer.getLightColor(entity.level(), BlockPos.containing(entity.getX(), entity.getY() + 0.5, entity.getZ()));

        ps.pushPose();
        ps.mulPose(Axis.XP.rotationDegrees(tx));
        ps.mulPose(Axis.ZP.rotationDegrees(tz));

        for (CollapsedStructureEntity.BlockPart part : parts) {
            ps.pushPose();
            ps.translate(part.relPos().getX() - 0.5D, part.relPos().getY(), part.relPos().getZ() - 0.5D);
            blockRenderer.renderSingleBlock(part.state(), ps, buf, Math.max(packedLight, light), OverlayTexture.NO_OVERLAY);
            ps.popPose();
        }
        ps.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(CollapsedStructureEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
