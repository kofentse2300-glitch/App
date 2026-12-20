package com.abyssalvoyage.item;

import com.abyssalvoyage.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class MythicFishItem extends Item {
    public MythicFishItem(Properties properties) {
        super(properties);
    }

    public static ItemStack createCatch(String fishName, String rarity) {
        ItemStack stack = new ItemStack(ModItems.MYTHIC_FISH.get());
        stack.getOrCreateTag().putString("FishName", fishName);
        stack.getOrCreateTag().putString("Rarity", rarity);
        stack.setHoverName(Component.literal("§d" + fishName));
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (stack.hasTag()) {
            tooltip.add(Component.literal(stack.getTag().getString("Rarity")).withStyle(ChatFormatting.GOLD));
        } else {
            tooltip.add(Component.literal("A glowing deep-sea trophy catch.").withStyle(ChatFormatting.AQUA));
        }
    }
}
