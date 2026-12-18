package com.shangrilafrontier.block;

import com.shangrilafrontier.core.SLFBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class LandmarkBlockEntity extends BlockEntity {
    public LandmarkBlockEntity(BlockPos pos, BlockState state) {
        super(SLFBlockEntities.LANDMARK.get(), pos, state);
    }

    @Override
    public AABB getRenderBoundingBox() {
        BlockPos p = getBlockPos();
        return new AABB(p.getX() - 16, p.getY() - 2, p.getZ() - 16, p.getX() + 17, p.getY() + 26, p.getZ() + 17);
    }
}
