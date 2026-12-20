package com.abyssalvoyage.item;

import com.abyssalvoyage.core.OceanWeatherEngine;
import com.abyssalvoyage.core.ShipBlueprint;
import com.abyssalvoyage.entity.CustomShipEntity;
import com.abyssalvoyage.registry.ModEntities;
import com.abyssalvoyage.registry.ModItems;
import com.abyssalvoyage.worldgen.OceanWorldEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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

public class ShipItem extends Item {
    public ShipItem(Properties properties) {
        super(properties);
    }

    public static ItemStack createFromBlueprint(ShipBlueprint bp) {
        ItemStack stack = new ItemStack(ModItems.PACKED_SHIP.get());
        stack.getOrCreateTag().put("Blueprint", bp.saveToTag());
        stack.setHoverName(Component.literal("§b" + bp.getName()));
        return stack;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;
        BlockPos pos = ctx.getClickedPos().relative(ctx.getClickedFace());
        return launchAt(ctx.getLevel(), player, ctx.getItemInHand(),
                new Vec3(pos.getX() + 0.5, pos.getY() + 0.35, pos.getZ() + 0.5))
                ? InteractionResult.sidedSuccess(ctx.getLevel().isClientSide)
                : InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        Vec3 spawnLoc;
        if (hit.getType() == HitResult.Type.BLOCK) {
            spawnLoc = hit.getLocation().add(0, 0.35, 0);
        } else {
            // Aimed out across the ocean: place cleanly 4.5 blocks ahead at sea/wave height
            Vec3 look = player.getLookAngle();
            spawnLoc = new Vec3(player.getX() + look.x * 4.5, OceanWeatherEngine.SEA_LEVEL + 0.35, player.getZ() + look.z * 4.5);
        }
        launchAt(level, player, stack, spawnLoc);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private boolean launchAt(Level level, Player player, ItemStack stack, Vec3 loc) {
        if (!level.isClientSide) {
            ShipBlueprint bp = (stack.hasTag() && stack.getTag().contains("Blueprint"))
                    ? ShipBlueprint.loadFromTag(stack.getTag().getCompound("Blueprint"))
                    : ShipBlueprint.createStarterRaft();
            CustomShipEntity ship = ModEntities.CUSTOM_SHIP.get().create(level);
            if (ship == null) return false;
            double waveY = OceanWeatherEngine.sampleWaveHeight(loc.x, loc.z, level.getGameTime(), OceanWorldEvents.getCurrentWeather());
            double placeY = Math.max(loc.y, waveY + 0.15);
            ship.applyBlueprint(bp);
            ship.moveTo(loc.x, placeY, loc.z, player.getYRot(), 0.0f);
            level.addFreshEntity(ship);
            level.playSound(null, loc.x, placeY, loc.z, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 1.0f, 0.9f);
            player.displayClientMessage(Component.literal("§aLaunched §f" + bp.getName() + "§a! Right-click to board, or wrench the steering wheel to pack."), true);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        ShipBlueprint bp = (stack.hasTag() && stack.getTag().contains("Blueprint"))
                ? ShipBlueprint.loadFromTag(stack.getTag().getCompound("Blueprint"))
                : ShipBlueprint.createStarterRaft();
        tooltip.add(Component.literal("Blocks: " + bp.getStats().blockCount + " | Hull HP: " + (int) bp.getStats().maxHullHp).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Sails: " + String.format("%.1f", bp.getStats().totalSailArea) + " m²").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Right-click water or shore to launch!").withStyle(ChatFormatting.GREEN));
    }
}
