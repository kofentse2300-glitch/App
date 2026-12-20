package com.deepwake.item;

import com.deepwake.client.ClientWrenchSelection;
import com.deepwake.core.ShipBlueprint;
import com.deepwake.network.ModNetwork;
import com.deepwake.network.OpenShipwrightScreenPacket;
import com.deepwake.registry.ModBlocks;
import com.deepwake.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Shipwright Wrench:
 * - Right-click block 1: sets Corner A
 * - Right-click block 2: sets Corner B (expands selection box)
 * - Shift+Right-click anywhere: opens the interactive Shipwright Scale & Confirm GUI
 * - Right-click Steering Wheel on a launched ship: packs the whole ship into inventory!
 */
public class ShipwrightWrenchItem extends Item {
    private static final Map<UUID, BlockPos[]> SELECTIONS = new ConcurrentHashMap<>();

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

        if (player.isShiftKeyDown()) {
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                openScaleScreen(sp, clicked);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            BlockPos[] sel = SELECTIONS.computeIfAbsent(sp.getUUID(), k -> new BlockPos[2]);
            if (sel[0] == null || (sel[0] != null && sel[1] != null)) {
                sel[0] = clicked;
                sel[1] = null;
                sp.displayClientMessage(Component.literal("§bCorner A set: §f" + clicked.toShortString() + " §7— Right-click opposite corner, then Shift+Right-click to scale & pack."), true);
            } else {
                sel[1] = clicked;
                BlockPos minP = minCorner(sel[0], sel[1]);
                BlockPos maxP = maxCorner(sel[0], sel[1]);
                int count = countSolidBlocks(sp.serverLevel(), minP, maxP);
                sp.displayClientMessage(Component.literal("§aCorner B set! §f" + count + " blocks §7selected. §bShift+Right-click §7to scale & confirm ship."), true);
            }
        } else {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientWrenchSelection.onBlockClick(clicked, player.isShiftKeyDown()));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                openScaleScreen(sp, sp.blockPosition());
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return InteractionResultHolder.pass(stack);
    }

    private void openScaleScreen(ServerPlayer sp, BlockPos fallback) {
        BlockPos[] sel = SELECTIONS.get(sp.getUUID());
        BlockPos a = (sel != null && sel[0] != null) ? sel[0] : fallback.offset(-2, -1, -2);
        BlockPos b = (sel != null && sel[1] != null) ? sel[1] : fallback.offset(2, 2, 2);
        BlockPos minP = minCorner(a, b);
        BlockPos maxP = maxCorner(a, b);
        int count = countSolidBlocks(sp.serverLevel(), minP, maxP);
        double estMass = count * 460.0;
        double estBuoy = count * 1150.0;
        ModNetwork.sendToPlayer(new OpenShipwrightScreenPacket(minP, maxP, count, estMass, estBuoy), sp);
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
                    if (st.isAir() || st.is(Blocks.WATER) || st.is(Blocks.BEDROCK) || !st.getFluidState().isEmpty()) {
                        continue;
                    }
                    int lx = x - cx;
                    int ly = y - cy;
                    int lz = z - cz;
                    voxels.add(new ShipBlueprint.Voxel(lx, ly, lz, st));
                    toClear.add(pos);
                    if (st.is(ModBlocks.STEERING_WHEEL.get())) {
                        foundHelm = new BlockPos(lx, ly, lz);
                    }
                    if (voxels.size() > ShipBlueprint.MAX_BLOCKS) {
                        sp.displayClientMessage(Component.literal("§cToo many blocks (max " + ShipBlueprint.MAX_BLOCKS + ")! Shrink your scale box."), true);
                        return;
                    }
                }
            }
        }

        if (voxels.isEmpty()) {
            sp.displayClientMessage(Component.literal("§cNo ship blocks found inside the selection box!"), true);
            return;
        }

        // Automatically attach a Steering Wheel naturally on deck if the builder didn't place one!
        if (foundHelm == null) {
            int topY = 0;
            for (ShipBlueprint.Voxel v : voxels) {
                if (v.lx() == 0 && v.lz() == 0) {
                    topY = Math.max(topY, v.ly() + 1);
                }
            }
            foundHelm = new BlockPos(0, topY, 0);
            voxels.add(new ShipBlueprint.Voxel(foundHelm.getX(), foundHelm.getY(), foundHelm.getZ(), ModBlocks.STEERING_WHEEL.get().defaultBlockState()));
        }

        ShipBlueprint bp = new ShipBlueprint(shipName, voxels, foundHelm);
        ItemStack shipItem = ShipItem.createFromBlueprint(bp);

        // Clear the built structure cleanly without spawning item drops
        for (BlockPos p : toClear) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
        }

        if (!sp.getInventory().add(shipItem)) {
            sp.drop(shipItem, false);
        }
        SELECTIONS.remove(sp.getUUID());
        level.playSound(null, sp.blockPosition(), ModSounds.WRENCH_PACK.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
        sp.displayClientMessage(Component.literal("§a§lBUILT! §r§b" + bp.getName() + " §f(" + voxels.size() + " blocks, with Steering Wheel) added to inventory!"), false);
    }

    private static int countSolidBlocks(ServerLevel level, BlockPos minP, BlockPos maxP) {
        int count = 0;
        for (int x = minP.getX(); x <= maxP.getX(); x++) {
            for (int y = minP.getY(); y <= maxP.getY(); y++) {
                for (int z = minP.getZ(); z <= maxP.getZ(); z++) {
                    BlockState st = level.getBlockState(new BlockPos(x, y, z));
                    if (!st.isAir() && !st.is(Blocks.WATER) && st.getFluidState().isEmpty()) {
                        count++;
                        if (count > ShipBlueprint.MAX_BLOCKS) return count;
                    }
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
        tooltip.add(Component.literal("Right-click corners to select your ship.").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Shift+Right-click to scale & pack into inventory.").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Right-click a ship's Steering Wheel to pack it back.").withStyle(ChatFormatting.YELLOW));
    }
}
