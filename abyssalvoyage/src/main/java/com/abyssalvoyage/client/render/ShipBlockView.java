package com.abyssalvoyage.client.render;

import com.abyssalvoyage.core.ShipBlueprint;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/** Presents a ship's cell grid as a tiny world so the vanilla block renderer can bake it. */
final class ShipBlockView implements BlockAndTintGetter {
    private final ShipBlueprint bp;
    private final ClientLevel level;
    private final BlockPos tintPos;

    ShipBlockView(ShipBlueprint bp, ClientLevel level, BlockPos tintPos) {
        this.bp = bp;
        this.level = level;
        this.tintPos = tintPos;
    }

    @Override
    public BlockState getBlockState(BlockPos p) {
        int x = p.getX(), y = p.getY(), z = p.getZ();
        if (x < 0 || y < 0 || z < 0 || x >= bp.sx() || y >= bp.sy() || z >= bp.sz()) return Blocks.AIR.defaultBlockState();
        BlockState s = bp.stateAt(bp.idx(x, y, z));
        return s == null ? Blocks.AIR.defaultBlockState() : s;
    }

    @Override public BlockEntity getBlockEntity(BlockPos pos) { return null; }
    @Override public FluidState getFluidState(BlockPos pos) { return Fluids.EMPTY.defaultFluidState(); }
    @Override public int getHeight() { return bp.sy(); }
    @Override public int getMinBuildHeight() { return 0; }
    @Override public float getShade(Direction dir, boolean shaded) { return level.getShade(dir, shaded); }
    @Override public LevelLightEngine getLightEngine() { return level.getLightEngine(); }
    @Override public int getBlockTint(BlockPos pos, ColorResolver resolver) { return level.getBlockTint(tintPos, resolver); }

    @Override
    public int getBrightness(LightLayer layer, BlockPos pos) {
        if (layer == LightLayer.SKY) return 15;
        return 0;
    }

    @Override
    public int getRawBrightness(BlockPos pos, int amount) {
        return 15 - amount;
    }
}
