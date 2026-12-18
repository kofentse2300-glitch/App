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

public class CurvedTreeBlock extends BaseEntityBlock {
    public enum TreeStyle {
        VORPAL_GREAT,
        SAKURA,
        RAMPANT_CANOPY
    }

    private static final VoxelShape TRUNK_SHAPE = box(4.0, 0.0, 4.0, 12.0, 16.0, 12.0);
    public final TreeStyle style;

    public CurvedTreeBlock(TreeStyle style) {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.2f).sound(SoundType.WOOD).noOcclusion());
        this.style = style;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return TRUNK_SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CurvedTreeBlockEntity(pos, state);
    }
}
