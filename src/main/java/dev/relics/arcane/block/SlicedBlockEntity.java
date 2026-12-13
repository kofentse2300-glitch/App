package dev.relics.arcane.block;

import dev.relics.arcane.ArcaneRelics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Remembers which block was cut, so the half that is left keeps its own textures. */
public class SlicedBlockEntity extends BlockEntity {
    private BlockState original = Blocks.STONE.defaultBlockState();

    public SlicedBlockEntity(BlockPos pos, BlockState state) {
        super(ArcaneRelics.SLICED_ENTITY.get(), pos, state);
    }

    public BlockState original() { return original; }

    public void setOriginal(BlockState s) {
        original = s;
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("original", NbtUtils.writeBlockState(original));
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("original")) original = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag.getCompound("original"));
    }

    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
