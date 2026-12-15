package dev.saint.block;

import dev.saint.story.Story;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The altar at the bottom of the meteor crater where the Star Steel lies. */
public class AltarBlock extends Block {
    public AltarBlock(Properties p) {
        super(p);
    }

    @Override
    public InteractionResult use(BlockState s, Level level, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && p instanceof net.minecraft.server.level.ServerPlayer sp) Story.touchAltar(sp);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
