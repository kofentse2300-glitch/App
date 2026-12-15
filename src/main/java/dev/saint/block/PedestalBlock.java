package dev.saint.block;

import dev.saint.story.Puzzles;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Rune pedestal for the sequence puzzles. */
public class PedestalBlock extends Block {
    public PedestalBlock(Properties p) {
        super(p);
    }

    @Override
    public InteractionResult use(BlockState s, Level level, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && p instanceof net.minecraft.server.level.ServerPlayer sp) Puzzles.touch(sp, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
