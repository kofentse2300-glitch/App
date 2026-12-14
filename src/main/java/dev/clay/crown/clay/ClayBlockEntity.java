package dev.clay.crown.clay;

import dev.clay.crown.ClayCrown;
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
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;

import java.util.Arrays;

/**
 * One cell of the clay surface. Holds the density of its 8 corners (inside is 128 or more), a smooth
 * normal per corner, and which block it was made from.
 * Corner i sits at x = i and 1, y = i and 2, z = i and 4.
 */
public class ClayBlockEntity extends BlockEntity {
    public record Shape(long corners, byte[] normals, BlockState material) {}

    public static final ModelProperty<Shape> SHAPE = new ModelProperty<>();

    private long corners = -1L;
    private byte[] normals = new byte[24];
    private BlockState material = Blocks.DIRT.defaultBlockState();

    public ClayBlockEntity(BlockPos pos, BlockState state) {
        super(ClayCrown.CLAY_ENTITY.get(), pos, state);
    }

    public long corners() { return corners; }

    public BlockState material() { return material; }

    public static int corner(long corners, int i) {
        return (int) (corners >>> (i * 8)) & 255;
    }

    public boolean same(long c, byte[] n, BlockState m) {
        return corners == c && material == m && Arrays.equals(normals, n);
    }

    public void set(long c, byte[] n, BlockState m) {
        corners = c;
        normals = n;
        material = m;
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putLong("corners", corners);
        tag.putByteArray("normals", normals);
        tag.put("material", NbtUtils.writeBlockState(material));
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        corners = tag.getLong("corners");
        byte[] n = tag.getByteArray("normals");
        normals = n.length == 24 ? n : new byte[24];
        material = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag.getCompound("material"));
        if (level != null && level.isClientSide) {
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 8);
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public ModelData getModelData() {
        return ModelData.builder().with(SHAPE, new Shape(corners, normals, material)).build();
    }
}
