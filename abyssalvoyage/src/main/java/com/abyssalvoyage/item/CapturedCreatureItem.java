package com.abyssalvoyage.item;

import com.abyssalvoyage.registry.ModEntities;
import com.abyssalvoyage.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class CapturedCreatureItem extends Item {
    public CapturedCreatureItem(Properties properties) {
        super(properties);
    }

    public static ItemStack createSpecimen(String speciesId, String displayName, float sedation) {
        ItemStack stack = new ItemStack(ModItems.CAPTURED_CREATURE.get());
        stack.getOrCreateTag().putString("SpeciesId", speciesId);
        stack.getOrCreateTag().putString("DisplayName", displayName);
        stack.getOrCreateTag().putFloat("Sedation", sedation);
        stack.setHoverName(Component.literal("§dSpecimen: §f" + displayName));
        return stack;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        ItemStack stack = ctx.getItemInHand();
        if (!level.isClientSide && stack.hasTag()) {
            String speciesId = stack.getTag().getString("SpeciesId");
            BlockPos pos = ctx.getClickedPos().relative(ctx.getClickedFace());
            Entity spawn = switch (speciesId) {
                case "kraken_tentacle" -> ModEntities.KRAKEN_TENTACLE.get().create(level);
                case "megalodon" -> ModEntities.MEGALODON.get().create(level);
                case "giant_piranha" -> ModEntities.GIANT_PIRANHA.get().create(level);
                case "abyssal_manta" -> ModEntities.ABYSSAL_MANTA.get().create(level);
                default -> null;
            };
            if (spawn != null) {
                spawn.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
                level.addFreshEntity(spawn);
                if (ctx.getPlayer() != null && !ctx.getPlayer().getAbilities().instabuild) {
                    stack.shrink(1);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (stack.hasTag()) {
            tooltip.add(Component.literal("Captured: " + stack.getTag().getString("DisplayName")).withStyle(ChatFormatting.LIGHT_PURPLE));
            tooltip.add(Component.literal("Right-click a block to release specimen.").withStyle(ChatFormatting.GRAY));
        }
    }
}
