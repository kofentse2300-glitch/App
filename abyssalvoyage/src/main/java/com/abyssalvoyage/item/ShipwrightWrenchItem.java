package com.abyssalvoyage.item;

import com.abyssalvoyage.core.ShipBlueprint;
import com.abyssalvoyage.entity.CustomShipEntity;
import com.abyssalvoyage.network.ModNetwork;
import com.abyssalvoyage.network.OpenShipwrightScreenPacket;
import com.abyssalvoyage.network.ShipBlueprintActionPacket;
import com.abyssalvoyage.registry.ModSounds;
import com.abyssalvoyage.ship.ShipBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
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
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Shipwright Wrench.
 *  - Right-click any block of your build: auto-selects the connected structure and opens the scaler.
 *  - Shift + right-click: instantly packs the structure (no menu).
 *  - Right-click the steering wheel of a launched ship (or right-click in the air while at the helm): packs it back.
 */
public class ShipwrightWrenchItem extends Item {
    public ShipwrightWrenchItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player player = ctx.getPlayer();
        Level level = ctx.getLevel();
        if (player == null) return InteractionResult.PASS;
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            BlockPos clicked = ctx.getClickedPos();
            ShipBuilder.Selection sel = ShipBuilder.autoDetect(sp.serverLevel(), clicked);
            if (sel.min().equals(sel.max()) && ShipBuilder.isTerrainOrEmpty(sp.serverLevel().getBlockState(clicked))) {
                sp.displayClientMessage(Component.literal("§cThat is terrain, not part of a boat. Click a block of your build."), true);
                return InteractionResult.sidedSuccess(false);
            }
            if (sp.isShiftKeyDown()) {
                ShipBuilder.Result r = ShipBuilder.pack(sp, sel.anchor(), sel.min(), sel.max(), "Sea Wanderer", true, true);
                feedback(sp, r);
            } else {
                ShipBuilder.setSelection(sp, sel);
                sendScreen(sp, sel, true, true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            if (sp.getVehicle() instanceof CustomShipEntity ship) {
                ship.packInto(sp);
            } else {
                ShipBuilder.Selection sel = ShipBuilder.getSelection(sp);
                if (sel != null) {
                    sendScreen(sp, sel, true, true);
                } else {
                    sp.displayClientMessage(Component.literal("§bRight-click a block of your boat to select it. §7(Shift+click packs instantly.)"), true);
                }
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static void feedback(ServerPlayer sp, ShipBuilder.Result r) {
        if (r.ok()) {
            sp.serverLevel().playSound(null, sp.blockPosition(), ModSounds.WRENCH_PACK.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
            sp.displayClientMessage(Component.literal("§a§lPACKED! §r§b" + r.message() + " §fRight-click water to launch it."), false);
        } else {
            sp.displayClientMessage(Component.literal("§c" + r.message()), false);
        }
    }

    public static void sendScreen(ServerPlayer sp, ShipBuilder.Selection sel, boolean connected, boolean skipTerrain) {
        ShipBuilder.Estimate e = ShipBuilder.estimate(sp, sel.anchor(), sel.min(), sel.max(), connected, skipTerrain);
        ModNetwork.sendToPlayer(new OpenShipwrightScreenPacket(sel.anchor(), sel.min(), sel.max(), e.blocks(), e.mass(), e.verdict(), e.draft()), sp);
    }

    /** Handles the wrench screen buttons. */
    public static void handleAction(ServerPlayer sp, ShipBlueprintActionPacket pkt) {
        if (!(sp.getMainHandItem().getItem() instanceof ShipwrightWrenchItem)
                && !(sp.getOffhandItem().getItem() instanceof ShipwrightWrenchItem)) return;
        BlockPos min = new BlockPos(Math.min(pkt.minPos().getX(), pkt.maxPos().getX()), Math.min(pkt.minPos().getY(), pkt.maxPos().getY()), Math.min(pkt.minPos().getZ(), pkt.maxPos().getZ()));
        BlockPos max = new BlockPos(Math.max(pkt.minPos().getX(), pkt.maxPos().getX()), Math.max(pkt.minPos().getY(), pkt.maxPos().getY()), Math.max(pkt.minPos().getZ(), pkt.maxPos().getZ()));
        if (pkt.action() == 2) {
            ShipBuilder.clearSelection(sp);
            return;
        }
        if (pkt.action() == 0) {
            ShipBuilder.Selection sel = new ShipBuilder.Selection(pkt.anchor(), min, max);
            ShipBuilder.setSelection(sp, sel);
            sendScreen(sp, sel, pkt.connectedOnly(), pkt.skipTerrain());
            return;
        }
        ShipBuilder.Result r = ShipBuilder.pack(sp, pkt.anchor(), min, max, pkt.shipName(), pkt.connectedOnly(), pkt.skipTerrain());
        feedback(sp, r);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Right-click a block of your boat: select & scale it.").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Shift + right-click: pack it instantly.").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Right-click a launched ship's steering wheel: pack it back.").withStyle(ChatFormatting.YELLOW));
    }
}
