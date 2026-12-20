package com.abyssalvoyage.item;

import com.abyssalvoyage.core.ShipBlueprint;
import com.abyssalvoyage.network.ModNetwork;
import com.abyssalvoyage.network.OpenShipwrightScreenPacket;
import com.abyssalvoyage.registry.ModBlocks;
import com.abyssalvoyage.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dead-simple Shipwright Wrench:
 * - Right-click ANY block of your built boat -> auto-detects connected boat blocks & opens the simple Scaler GUI!
 * - Pick a preset size (Raft / Skiff / Ship) or tap +/- to adjust Width, Height, Length -> Click Pack Ship!
 * - Right-click a launched ship's Steering Wheel with the wrench -> instantly packs it back into inventory!
 */
public class ShipwrightWrenchItem extends Item {
    private static final Map<UUID, BlockPos[]> SELECTIONS = new ConcurrentHashMap<>();
    private static final Set<Block> TERRAIN_STOP = Set.of(
            Blocks.AIR, Blocks.WATER, Blocks.BEDROCK, Blocks.GRASS_BLOCK, Blocks.DIRT,
            Blocks.SAND, Blocks.GRAVEL, Blocks.STONE, Blocks.DEEPSLATE, Blocks.GRASS,
            Blocks.TALL_GRASS, Blocks.SEAGRASS, Blocks.KELP, Blocks.KELP_PLANT
    );

    public ShipwrightWrenchItem(Properties properties) {
        super(properties);
    }

    public static void updateSelection(ServerPlayer player, BlockPos minPos, BlockPos maxPos) {
        SELECTIONS.put(player.getUUID(), new BlockPos[]{minPos, maxPos});
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player player = ctx.getPlayer();
        Level level = ctx.getLevel();
        if (player == null) return InteractionResult.PASS;
        BlockPos clicked = ctx.getClickedPos();

        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            BlockPos[] bounds = autoDetectConnectedBoat(sp.serverLevel(), clicked, 512);
            SELECTIONS.put(sp.getUUID(), bounds);
            int count = countSolidBlocks(sp.serverLevel(), bounds[0], bounds[1]);
            ModNetwork.sendToPlayer(new OpenShipwrightScreenPacket(bounds[0], bounds[1], count, count * 460.0, count * 1150.0), sp);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            BlockPos center = sp.blockPosition();
            BlockPos[] bounds = SELECTIONS.getOrDefault(sp.getUUID(),
                    new BlockPos[]{center.offset(-2, -1, -2), center.offset(2, 2, 2)});
            int count = countSolidBlocks(sp.serverLevel(), bounds[0], bounds[1]);
            ModNetwork.sendToPlayer(new OpenShipwrightScreenPacket(bounds[0], bounds[1], count, count * 460.0, count * 1150.0), sp);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /**
     * BFS flood-fill from the clicked block to outline the entire connected boat cleanly
     * without grabbing ground, sand, dirt, grass, water, or stone underneath.
     */
    public static BlockPos[] autoDetectConnectedBoat(ServerLevel level, BlockPos start, int maxVisited) {
        BlockState startState = level.getBlockState(start);
        if (isTerrainOrEmpty(startState)) {
            return new BlockPos[]{start.offset(-1, 0, -1), start.offset(1, 1, 1)};
        }
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        queue.add(start);
        visited.add(start);

        int minX = start.getX(), maxX = start.getX();
        int minY = start.getY(), maxY = start.getY();
        int minZ = start.getZ(), maxZ = start.getZ();

        while (!queue.isEmpty() && visited.size() < maxVisited) {
            BlockPos cur = queue.poll();
            minX = Math.min(minX, cur.getX()); maxX = Math.max(maxX, cur.getX());
            minY = Math.min(minY, cur.getY()); maxY = Math.max(maxY, cur.getY());
            minZ = Math.min(minZ, cur.getZ()); maxZ = Math.max(maxZ, cur.getZ());
            for (Direction d : Direction.values()) {
                BlockPos next = cur.relative(d);
                if (visited.contains(next)) continue;
                if (Math.abs(next.getX() - start.getX()) > 12 || Math.abs(next.getZ() - start.getZ()) > 12 || Math.abs(next.getY() - start.getY()) > 10) continue;
                if (!isTerrainOrEmpty(level.getBlockState(next))) {
                    visited.add(next);
                    queue.add(next);
                }
            }
        }
        return new BlockPos[]{new BlockPos(minX, minY, minZ), new BlockPos(maxX, maxY, maxZ)};
    }

    private static boolean isTerrainOrEmpty(BlockState st) {
        return st.isAir() || !st.getFluidState().isEmpty() || TERRAIN_STOP.contains(st.getBlock());
    }

    public static void confirmAndPackShip(ServerPlayer sp, BlockPos minRaw, BlockPos maxRaw, String shipName) {
        ServerLevel level = sp.serverLevel();
        BlockPos minP = minCorner(minRaw, maxRaw);
        BlockPos maxP = maxCorner(minRaw, maxRaw);

        int cx = (minP.getX() + maxP.getX()) / 2;
        int cy = minP.getY();
        int cz = (minP.getZ() + maxP.getZ()) / 2;

        List<ShipBlueprint.Voxel> voxels = new ArrayList<>();
        List<BlockPos> toClear = new ArrayList<>();
        BlockPos foundHelm = null;

        for (int x = minP.getX(); x <= maxP.getX(); x++) {
            for (int y = minP.getY(); y <= maxP.getY(); y++) {
                for (int z = minP.getZ(); z <= maxP.getZ(); z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState st = level.getBlockState(pos);
                    if (st.isAir() || st.is(Blocks.WATER) || st.is(Blocks.BEDROCK) || !st.getFluidState().isEmpty()) continue;
                    int lx = x - cx, ly = y - cy, lz = z - cz;
                    voxels.add(new ShipBlueprint.Voxel(lx, ly, lz, st));
                    toClear.add(pos);
                    if (st.is(ModBlocks.STEERING_WHEEL.get())) foundHelm = new BlockPos(lx, ly, lz);
                    if (voxels.size() > ShipBlueprint.MAX_BLOCKS) {
                        sp.displayClientMessage(Component.literal("§cToo many blocks (max " + ShipBlueprint.MAX_BLOCKS + ")! Make the box smaller."), true);
                        return;
                    }
                }
            }
        }

        if (voxels.isEmpty()) {
            sp.displayClientMessage(Component.literal("§cNo ship blocks found inside the box! Build a wooden raft first and right-click it."), false);
            return;
        }

        // Automatically attach a real 3D Steering Wheel naturally on deck if missing!
        if (foundHelm == null) {
            int topY = 0;
            for (ShipBlueprint.Voxel v : voxels) {
                if (Math.abs(v.lx()) <= 1 && Math.abs(v.lz()) <= 1) topY = Math.max(topY, v.ly() + 1);
            }
            foundHelm = new BlockPos(0, topY, 0);
            voxels.add(new ShipBlueprint.Voxel(0, topY, 0, ModBlocks.STEERING_WHEEL.get().defaultBlockState()));
        }

        ShipBlueprint bp = new ShipBlueprint(shipName, voxels, foundHelm);
        ItemStack shipItem = ShipItem.createFromBlueprint(bp);
        for (BlockPos p : toClear) level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
        if (!sp.getInventory().add(shipItem)) sp.drop(shipItem, false);
        SELECTIONS.remove(sp.getUUID());
        level.playSound(null, sp.blockPosition(), ModSounds.WRENCH_PACK.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
        sp.displayClientMessage(Component.literal("§a§lPACKED! §r§b" + bp.getName() + " §f(" + voxels.size() + " blocks + Steering Wheel) §ain your inventory! Right-click water to launch."), false);
    }

    private static int countSolidBlocks(ServerLevel level, BlockPos minP, BlockPos maxP) {
        int count = 0;
        for (int x = minP.getX(); x <= maxP.getX(); x++) {
            for (int y = minP.getY(); y <= maxP.getY(); y++) {
                for (int z = minP.getZ(); z <= maxP.getZ(); z++) {
                    if (!isTerrainOrEmpty(level.getBlockState(new BlockPos(x, y, z)))) count++;
                }
            }
        }
        return count;
    }

    public static BlockPos minCorner(BlockPos a, BlockPos b) {
        return new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()));
    }

    public static BlockPos maxCorner(BlockPos a, BlockPos b) {
        return new BlockPos(Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Right-click ANY block on your boat to auto-select & scale.").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Right-click a launched ship's Steering Wheel to pack it back.").withStyle(ChatFormatting.YELLOW));
    }
}
