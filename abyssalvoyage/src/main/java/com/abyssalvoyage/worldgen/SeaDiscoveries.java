package com.abyssalvoyage.worldgen;

import com.abyssalvoyage.AbyssalVoyageMod;
import com.abyssalvoyage.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** One place to find in every stretch of ocean: islets, wrecks, ruins and drifting caches. */
@Mod.EventBusSubscriber(modid = AbyssalVoyageMod.MODID)
public final class SeaDiscoveries {
    private static final int REGION = 176;
    private static final String[] NAMES = {"a small island", "a shipwreck", "a temple on the sea floor", "drifting cargo"};

    private SeaDiscoveries() {}

    static final class Log extends SavedData {
        final Set<Long> built = new HashSet<>();
        final Set<Long> visited = new HashSet<>();

        static Log load(CompoundTag tag) {
            Log log = new Log();
            for (long l : tag.getLongArray("Built")) log.built.add(l);
            for (long l : tag.getLongArray("Visited")) log.visited.add(l);
            return log;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.putLongArray("Built", built.stream().mapToLong(Long::longValue).toArray());
            tag.putLongArray("Visited", visited.stream().mapToLong(Long::longValue).toArray());
            return tag;
        }
    }

    /** {x, z, kind} of the place in a region, fixed by the world seed. */
    static int[] site(long seed, int rx, int rz) {
        RandomSource r = RandomSource.create(seed ^ (rx * 341873128712L + rz * 132897987541L));
        return new int[]{rx * REGION + 40 + r.nextInt(96), rz * REGION + 40 + r.nextInt(96), r.nextInt(NAMES.length)};
    }

    @SubscribeEvent
    public static void onTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        if (level.dimension() != Level.OVERWORLD || level.getGameTime() % 20 != 0) return;
        Log log = level.getDataStorage().computeIfAbsent(Log::load, Log::new, "abyssalvoyage_discoveries");
        for (ServerPlayer p : level.players()) {
            int prx = Math.floorDiv(p.getBlockX(), REGION), prz = Math.floorDiv(p.getBlockZ(), REGION);
            int[] nearest = null;
            double best = Double.MAX_VALUE;
            for (int rx = prx - 2; rx <= prx + 2; rx++) {
                for (int rz = prz - 2; rz <= prz + 2; rz++) {
                    int[] s = site(level.getSeed(), rx, rz);
                    if (Math.hypot(s[0], s[1]) < 180) continue;
                    long key = BlockPos.asLong(rx, 0, rz);
                    double d = Math.hypot(p.getX() - s[0], p.getZ() - s[1]);
                    if (d < 96 && !log.built.contains(key) && loaded(level, s[0], s[1])) {
                        build(level, s[0], s[1], s[2]);
                        log.built.add(key);
                        log.setDirty();
                    }
                    boolean deepEnough = s[2] != 2 || p.getY() < level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, s[0], s[1]) + 8;
                    if (d < 16 && deepEnough && log.built.contains(key) && log.visited.add(key)) {
                        log.setDirty();
                        p.sendSystemMessage(Component.literal("§6Discovered " + NAMES[s[2]] + "! (" + log.visited.size() + " found)"));
                    }
                    if (!log.visited.contains(key) && d < best) {
                        best = d;
                        nearest = s;
                    }
                }
            }
            if (nearest != null && level.getGameTime() % 600 == 0) {
                p.sendSystemMessage(Component.literal("§bYou spot signs of " + NAMES[nearest[2]] + " about "
                        + (int) best + " blocks " + compass(nearest[0] - p.getX(), nearest[1] - p.getZ())));
            }
        }
    }

    private static String compass(double dx, double dz) {
        String[] dirs = {"east", "south-east", "south", "south-west", "west", "north-west", "north", "north-east"};
        return dirs[Math.floorMod((int) Math.round(Math.atan2(dz, dx) / (Math.PI / 4)), 8)];
    }

    private static boolean loaded(ServerLevel level, int x, int z) {
        for (int dx = -8; dx <= 8; dx += 8)
            for (int dz = -8; dz <= 8; dz += 8)
                if (!level.hasChunk((x + dx) >> 4, (z + dz) >> 4)) return false;
        return true;
    }

    private static void set(ServerLevel level, int x, int y, int z, BlockState state) {
        level.setBlock(new BlockPos(x, y, z), state, 2);
    }

    static void build(ServerLevel level, int x, int z, int kind) {
        BlockState lamp = Blocks.SEA_LANTERN.defaultBlockState();
        switch (kind) {
            case 0 -> {
                for (int dx = -7; dx <= 7; dx++)
                    for (int dz = -7; dz <= 7; dz++)
                        for (int y = 55; y <= 63; y++)
                            if (Math.hypot(dx, dz) <= 4 + (63 - y) * 0.4)
                                set(level, x + dx, y, z + dz, (y >= 62 ? Blocks.SAND : Blocks.SANDSTONE).defaultBlockState());
                for (int y = 64; y <= 69; y++) set(level, x - 2, y, z, Blocks.JUNGLE_LOG.defaultBlockState());
                BlockState leaf = Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
                for (int i = -3; i <= 3; i++) {
                    set(level, x - 2 + i, 70, z, leaf);
                    set(level, x - 2, 70, z + i, leaf);
                }
                set(level, x + 2, 64, z + 2, lamp);
                chest(level, x + 1, 64, z);
            }
            case 1 -> {
                for (int dz = -7; dz <= 7; dz++) {
                    int w = Math.abs(dz) > 4 ? 1 : 3;
                    for (int dx = -w; dx <= w; dx++) {
                        set(level, x + dx, 61, z + dz, Blocks.DARK_OAK_PLANKS.defaultBlockState());
                        if (Math.abs(dx) == w) for (int y = 62; y <= 63 + (dz > 2 ? 1 : 0); y++)
                            set(level, x + dx, y, z + dz, Blocks.SPRUCE_PLANKS.defaultBlockState());
                        else if (dz > -3) set(level, x + dx, 63, z + dz, Blocks.DARK_OAK_PLANKS.defaultBlockState());
                    }
                }
                for (int y = 62; y <= 73; y++) set(level, x, y, z, Blocks.SPRUCE_LOG.defaultBlockState());
                for (int dx = -3; dx <= 3; dx++)
                    for (int y = 68; y <= 71; y++)
                        if (dx != 0 && (dx * 7 + y * 3) % 5 != 0) set(level, x + dx, y, z, Blocks.WHITE_WOOL.defaultBlockState());
                set(level, x, 74, z, lamp);
                chest(level, x, 64, z + 4);
            }
            case 2 -> {
                int floor = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, x, z);
                for (int dx = -6; dx <= 6; dx++)
                    for (int dz = -6; dz <= 6; dz++)
                        for (int y = floor - 4; y <= floor; y++)
                            set(level, x + dx, y, z + dz, ((dx * 3 + dz * 5 + y) % 7 == 0 ? Blocks.MOSSY_STONE_BRICKS : Blocks.STONE_BRICKS).defaultBlockState());
                for (int cx : new int[]{-5, 0, 5})
                    for (int cz : new int[]{-5, 5}) {
                        int top = floor + 5 + Math.floorMod(cx + cz, 4);
                        for (int y = floor + 1; y <= top; y++) set(level, x + cx, y, z + cz, Blocks.PRISMARINE_BRICKS.defaultBlockState());
                        set(level, x + cx, top + 1, z + cz, lamp);
                    }
                set(level, x, floor + 1, z, Blocks.GOLD_BLOCK.defaultBlockState());
                chest(level, x, floor + 2, z);
                chest(level, x + 2, floor + 1, z);
            }
            default -> {
                for (int dx = -1; dx <= 1; dx++)
                    for (int dz = -1; dz <= 1; dz++) set(level, x + dx, 63, z + dz, Blocks.OAK_PLANKS.defaultBlockState());
                set(level, x - 1, 64, z - 1, Blocks.OAK_FENCE.defaultBlockState());
                set(level, x - 1, 65, z - 1, lamp);
                chest(level, x, 64, z);
            }
        }
    }

    private static void chest(ServerLevel level, int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.WATERLOGGED,
                !level.getFluidState(pos).isEmpty()), 2);
        if (!(level.getBlockEntity(pos) instanceof BaseContainerBlockEntity box)) return;
        RandomSource r = level.random;
        ItemStack[] loot = {
                new ItemStack(ModItems.TRANQ_DART.get(), 6 + r.nextInt(10)),
                new ItemStack(Items.COOKED_COD, 4 + r.nextInt(6)),
                new ItemStack(Items.IRON_INGOT, 2 + r.nextInt(5)),
                new ItemStack(Items.GOLD_INGOT, 1 + r.nextInt(4)),
                new ItemStack(Items.OAK_LOG, 8 + r.nextInt(16)),
                new ItemStack(r.nextInt(3) == 0 ? Items.DIAMOND : Items.LANTERN, 1 + r.nextInt(3)),
                new ItemStack(r.nextInt(4) == 0 ? ModItems.MEGALODON_TOOTH.get() : ModItems.PIRANHA_FANG.get(), 1 + r.nextInt(2))};
        Arrays.stream(loot).forEach(item -> box.setItem(r.nextInt(box.getContainerSize()), item));
    }
}
