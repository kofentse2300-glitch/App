package dev.relics.arcane.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Half of any block, left behind by a cut. FACING is the side of the cell that is still there. */
public class SlicedBlock extends BaseEntityBlock {
    public static final DirectionProperty KEPT = BlockStateProperties.FACING;

    public SlicedBlock() {
        super(Properties.of().strength(1.2f).noOcclusion().noLootTable());
        registerDefaultState(stateDefinition.any().setValue(KEPT, Direction.DOWN));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(KEPT);
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (s.getValue(KEPT)) {
            case DOWN -> Block.box(0, 0, 0, 16, 8, 16);
            case UP -> Block.box(0, 8, 0, 16, 16, 16);
            case NORTH -> Block.box(0, 0, 0, 16, 16, 8);
            case SOUTH -> Block.box(0, 0, 8, 16, 16, 16);
            case WEST -> Block.box(0, 0, 0, 8, 16, 16);
            case EAST -> Block.box(8, 0, 0, 16, 16, 16);
        };
    }

    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new SlicedBlockEntity(pos, state); }
}
