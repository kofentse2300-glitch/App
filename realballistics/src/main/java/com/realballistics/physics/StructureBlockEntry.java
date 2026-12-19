package com.realballistics.physics;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public record StructureBlockEntry(BlockPos relPos, BlockState state) {
    public CompoundTag writeNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("x", relPos.getX());
        tag.putInt("y", relPos.getY());
        tag.putInt("z", relPos.getZ());
        tag.put("state", NbtUtils.writeBlockState(state));
        return tag;
    }

    public static StructureBlockEntry readNbt(CompoundTag tag, Level level) {
        BlockPos pos = new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z"));
        BlockState state = NbtUtils.readBlockState(level.holderLookup(Registries.BLOCK), tag.getCompound("state"));
        return new StructureBlockEntry(pos, state);
    }
}
