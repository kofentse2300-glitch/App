package com.shangrilafrontier.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class LandmarkBlock extends BaseEntityBlock {
    public enum LandmarkStyle {
        FIRSTIA_ARCH,
        SECONDIL_GATE,
        THIRDREMA_SPIRE,
        RABITUZA_TORII,
        GRAVEYARD_MEMORIAL
    }

    private static final VoxelShape PEDESTAL = box(1.0, 0.0, 1.0, 15.0, 12.0, 15.0);
    public final LandmarkStyle style;

    public LandmarkBlock(LandmarkStyle style) {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(6.0f, 100.0f).sound(SoundType.STONE).noOcclusion());
        this.style = style;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return PEDESTAL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LandmarkBlockEntity(pos, state);
    }
}
