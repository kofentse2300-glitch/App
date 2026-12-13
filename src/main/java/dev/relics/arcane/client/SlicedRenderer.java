package dev.relics.arcane.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.relics.arcane.block.SlicedBlock;
import dev.relics.arcane.block.SlicedBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;

public class SlicedRenderer implements BlockEntityRenderer<SlicedBlockEntity> {
    public SlicedRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(SlicedBlockEntity be, float partial, PoseStack s, MultiBufferSource buf, int light, int overlay) {
        if (be.getLevel() == null) return;
        AABB b = be.getBlockState().getShape(be.getLevel(), be.getBlockPos()).bounds();
        BlockPiece.draw(s, buf, be.original(), be.getBlockPos(),
                (float) b.minX, (float) b.minY, (float) b.minZ, (float) b.maxX, (float) b.maxY, (float) b.maxZ, light);
    }
}
