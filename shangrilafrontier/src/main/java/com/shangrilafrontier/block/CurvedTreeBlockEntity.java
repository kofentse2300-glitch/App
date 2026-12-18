package com.shangrilafrontier.block;

import com.shangrilafrontier.core.SLFBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class CurvedTreeBlockEntity extends BlockEntity {
    public CurvedTreeBlockEntity(BlockPos pos, BlockState state) {
        super(SLFBlockEntities.CURVED_TREE.get(), pos, state);
    }

    @Override
    public AABB getRenderBoundingBox() {
        BlockPos p = getBlockPos();
        return new AABB(p.getX() - 10, p.getY() - 1, p.getZ() - 10, p.getX() + 11, p.getY() + 20, p.getZ() + 11);
    }
}
