package com.deepwake.item;

import com.deepwake.core.OceanWeatherEngine;
import com.deepwake.core.ShipBlueprint;
import com.deepwake.entity.CustomShipEntity;
import com.deepwake.registry.ModEntities;
import com.deepwake.registry.ModItems;
import com.deepwake.worldgen.OceanWorldEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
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
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return InteractionResultHolder.pass(stack);
        }
        Vec3 loc = hit.getLocation();
        if (!level.isClientSide) {
            ShipBlueprint bp = stack.hasTag() && stack.getTag().contains("Blueprint")
                    ? ShipBlueprint.loadFromTag(stack.getTag().getCompound("Blueprint"))
                    : ShipBlueprint.createStarterRaft();
            CustomShipEntity ship = ModEntities.CUSTOM_SHIP.get().create(level);
            if (ship != null) {
                double waveY = OceanWeatherEngine.sampleWaveHeight(loc.x, loc.z, level.getGameTime(), OceanWorldEvents.getCurrentWeather());
                ship.applyBlueprint(bp);
                ship.moveTo(loc.x, Math.max(loc.y + 0.5, waveY), loc.z, player.getYRot(), 0);
                level.addFreshEntity(ship);
                level.playSound(null, loc.x, loc.y, loc.z, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 1.0f, 0.9f);
                player.displayClientMessage(Component.literal("§bLaunched §f" + bp.getName() + "§b! Right-click to sail, or wrench the steering wheel to pack."), true);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        ShipBlueprint bp = (stack.hasTag() && stack.getTag().contains("Blueprint"))
                ? ShipBlueprint.loadFromTag(stack.getTag().getCompound("Blueprint"))
                : ShipBlueprint.createStarterRaft();
        tooltip.add(Component.literal("Blocks: " + bp.getStats().blockCount + " | Hull HP: " + (int) bp.getStats().maxHullHp).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Sails: " + String.format("%.1f", bp.getStats().totalSailArea) + " m² | Draft: " + (int) (bp.getStats().draftRatio() * 100) + "%").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Right-click water to launch.").withStyle(ChatFormatting.DARK_AQUA));
    }
}
