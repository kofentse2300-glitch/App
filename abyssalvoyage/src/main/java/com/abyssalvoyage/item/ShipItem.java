package com.abyssalvoyage.item;

import com.abyssalvoyage.core.ShipBlueprint;
import com.abyssalvoyage.entity.CustomShipEntity;
import com.abyssalvoyage.registry.ModItems;
import com.abyssalvoyage.ship.ShipBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A ship packed into an item. Right-click water (or the shore) to launch it. */
public class ShipItem extends Item {
    public ShipItem(Properties properties) {
        super(properties);
    }

    public static ItemStack createFromBlueprint(ShipBlueprint bp) {
        ItemStack stack = new ItemStack(ModItems.PACKED_SHIP.get());
        stack.getOrCreateTag().put("Blueprint", bp.save());
        stack.setHoverName(Component.literal("§b" + bp.getName()).withStyle(s -> s.withItalic(false)));
        return stack;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        // clicking a block: if the face is water-adjacent, launch at the water surface next to it
        Player player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;
        Level level = ctx.getLevel();
        Vec3 loc = ctx.getClickLocation();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        return launchAt(level, player, ctx.getItemInHand(), loc.x, loc.z) ? InteractionResult.CONSUME : InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        double x, z;
        if (hit.getType() == HitResult.Type.BLOCK) {
            x = hit.getLocation().x;
            z = hit.getLocation().z;
        } else {
            Vec3 look = player.getLookAngle();
            double len = Math.max(0.1, Math.hypot(look.x, look.z));
            x = player.getX() + look.x / len * 7.0;
            z = player.getZ() + look.z / len * 7.0;
        }
        if (level.isClientSide) return InteractionResultHolder.sidedSuccess(stack, true);
        launchAt(level, player, stack, x, z);
        return InteractionResultHolder.consume(stack);
    }

    private boolean launchAt(Level level, Player player, ItemStack stack, double x, double z) {
        if (!(level instanceof net.minecraft.server.level.ServerLevel sl)) return false;
        net.minecraft.core.BlockPos check = net.minecraft.core.BlockPos.containing(x, 62, z);
        if (!sl.getFluidState(check).is(net.minecraft.tags.FluidTags.WATER) && !sl.getFluidState(check.above()).is(net.minecraft.tags.FluidTags.WATER)) {
            player.displayClientMessage(Component.literal("§cA ship can only be launched onto water. Aim at the sea."), true);
            return false;
        }
        ShipBlueprint bp = (stack.hasTag() && stack.getTag().contains("Blueprint"))
                ? ShipBlueprint.load(stack.getTag().getCompound("Blueprint"))
                : ShipBlueprint.createStarterRaft();
        CustomShipEntity ship = ShipBuilder.launch(sl, bp, x, z, player.getYRot());
        if (ship == null) return false;
        level.playSound(null, x, 63, z, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 1.2f, 0.9f);
        boolean floats = !Double.isNaN(bp.grid().estimateWaterline());
        player.displayClientMessage(Component.literal(floats
                ? "§aLaunched §f" + bp.getName() + "§a! Right-click the steering wheel to take the helm."
                : "§cLaunched §f" + bp.getName() + "§c, but it is too heavy and will sink!"), true);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (stack.hasTag() && stack.getTag().contains("Blueprint")) {
            ShipBlueprint bp = ShipBlueprint.load(stack.getTag().getCompound("Blueprint"));
            tooltip.add(Component.literal("Blocks: " + bp.count() + "  Size: " + bp.sx() + "x" + bp.sy() + "x" + bp.sz()).withStyle(ChatFormatting.AQUA));
        }
        tooltip.add(Component.literal("Right-click water to launch.").withStyle(ChatFormatting.GREEN));
    }
}
