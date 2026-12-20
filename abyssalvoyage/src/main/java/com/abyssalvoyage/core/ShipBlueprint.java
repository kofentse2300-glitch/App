package com.abyssalvoyage.core;

import com.abyssalvoyage.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Immutable snapshot of a player-built ship structure:
 * relative voxel coordinates, blockstates, steering wheel offset, name, and computed physics stats.
 */
public final class ShipBlueprint {
    public static final int MAX_BLOCKS = 2048;

    public record Voxel(int lx, int ly, int lz, BlockState state) {}

    private final String name;
    private final List<Voxel> voxels;
    private final BlockPos helmOffset;
    private final ShipPhysicsEngine.HullStats stats;

    public ShipBlueprint(String name, List<Voxel> voxels, BlockPos helmOffset) {
        this.name = (name == null || name.isBlank()) ? "Custom Vessel" : name.trim();
        this.voxels = Collections.unmodifiableList(new ArrayList<>(voxels));
        this.helmOffset = helmOffset == null ? BlockPos.ZERO : helmOffset;
        List<ShipPhysicsEngine.BlockMassProperties> props = new ArrayList<>(voxels.size());
        for (Voxel v : voxels) {
            props.add(classifyBlock(v));
        }
        this.stats = ShipPhysicsEngine.computeHullStats(props);
    }

    public String getName() {
        return name;
    }

    public List<Voxel> getVoxels() {
        return voxels;
    }

    public BlockPos getHelmOffset() {
        return helmOffset;
    }

    public ShipPhysicsEngine.HullStats getStats() {
        return stats;
    }

    public static ShipPhysicsEngine.BlockMassProperties classifyBlock(Voxel v) {
        BlockState state = v.state();
        Block block = state.getBlock();
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(block);
        String path = id == null ? "" : id.getPath();

        double density = 650.0;
        double sail = 0.0;
        double durability = 4.0;

        if (block == ModBlocks.BUOYANCY_CRATE.get()) {
            density = 180.0;
            durability = 6.0;
        } else if (block == ModBlocks.STEERING_WHEEL.get()) {
            density = 420.0;
            durability = 8.0;
        } else if (state.is(BlockTags.WOOL) || path.contains("carpet") || path.contains("banner")) {
            density = 220.0;
            sail = 1.6;
            durability = 1.5;
        } else if (state.is(BlockTags.PLANKS) || state.is(BlockTags.LOGS) || state.is(BlockTags.WOODEN_SLABS)
                || state.is(BlockTags.WOODEN_STAIRS) || state.is(BlockTags.WOODEN_FENCES)
                || path.contains("barrel") || path.contains("chest") || path.contains("bamboo")) {
            density = 460.0;
            durability = 5.0;
        } else if (path.contains("glass") || state.is(BlockTags.LEAVES)) {
            density = 300.0;
            durability = 2.0;
        } else if (path.contains("iron") || path.contains("steel") || path.contains("anvil") || path.contains("copper")) {
            density = 1650.0;
            durability = 14.0;
        } else if (path.contains("stone") || path.contains("obsidian") || path.contains("brick") || path.contains("deepslate")) {
            density = 1280.0;
            durability = 10.0;
        }
        return new ShipPhysicsEngine.BlockMassProperties(v.lx(), v.ly(), v.lz(), density, sail, durability);
    }

    public CompoundTag saveToTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Name", name);
        tag.putInt("HelmX", helmOffset.getX());
        tag.putInt("HelmY", helmOffset.getY());
        tag.putInt("HelmZ", helmOffset.getZ());

        List<BlockState> palette = new ArrayList<>();
        ListTag voxelList = new ListTag();
        for (Voxel v : voxels) {
            int pIdx = palette.indexOf(v.state());
            if (pIdx < 0) {
                pIdx = palette.size();
                palette.add(v.state());
            }
            CompoundTag vt = new CompoundTag();
            vt.putShort("x", (short) v.lx());
            vt.putShort("y", (short) v.ly());
            vt.putShort("z", (short) v.lz());
            vt.putInt("p", pIdx);
            voxelList.add(vt);
        }

        ListTag paletteList = new ListTag();
        for (BlockState st : palette) {
            paletteList.add(NbtUtils.writeBlockState(st));
        }
        tag.put("Palette", paletteList);
        tag.put("Voxels", voxelList);
        return tag;
    }

    public static ShipBlueprint loadFromTag(CompoundTag tag) {
        if (tag == null || !tag.contains("Voxels", Tag.TAG_LIST)) {
            return createStarterRaft();
        }
        String name = tag.getString("Name");
        BlockPos helm = new BlockPos(tag.getInt("HelmX"), tag.getInt("HelmY"), tag.getInt("HelmZ"));

        ListTag paletteList = tag.getList("Palette", Tag.TAG_COMPOUND);
        List<BlockState> palette = new ArrayList<>(paletteList.size());
        for (int i = 0; i < paletteList.size(); i++) {
            BlockState st = NbtUtils.readBlockState(
                    BuiltInRegistries.BLOCK.asLookup(),
                    paletteList.getCompound(i)
            );
            palette.add(st.isAir() ? Blocks.OAK_PLANKS.defaultBlockState() : st);
        }

        ListTag voxelList = tag.getList("Voxels", Tag.TAG_COMPOUND);
        List<Voxel> voxels = new ArrayList<>(voxelList.size());
        for (int i = 0; i < voxelList.size(); i++) {
            CompoundTag vt = voxelList.getCompound(i);
            int p = vt.getInt("p");
            BlockState st = (p >= 0 && p < palette.size()) ? palette.get(p) : Blocks.OAK_PLANKS.defaultBlockState();
            voxels.add(new Voxel(vt.getShort("x"), vt.getShort("y"), vt.getShort("z"), st));
        }
        if (voxels.isEmpty()) {
            return createStarterRaft();
        }
        return new ShipBlueprint(name, voxels, helm);
    }

    public static ShipBlueprint createStarterRaft() {
        List<Voxel> list = new ArrayList<>();
        BlockState planks = Blocks.OAK_PLANKS.defaultBlockState();
        BlockState slab = Blocks.OAK_SLAB.defaultBlockState();
        for (int x = -1; x <= 1; x++) {
            for (int z = -2; z <= 2; z++) {
                list.add(new Voxel(x, 0, z, planks));
            }
        }
        list.add(new Voxel(0, 1, 2, slab));
        list.add(new Voxel(0, 1, -1, ModBlocks.STEERING_WHEEL.get().defaultBlockState()));
        return new ShipBlueprint("Oak Skiff", list, new BlockPos(0, 1, -1));
    }
}
