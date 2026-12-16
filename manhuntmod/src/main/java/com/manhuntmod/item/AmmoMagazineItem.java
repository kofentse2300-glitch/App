package com.manhuntmod.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class AmmoMagazineItem extends Item {
    public AmmoMagazineItem(Properties props) {
        super(props);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.literal("300 AP-Explosive Rounds for the Valkyrie-M16").withStyle(ChatFormatting.GRAY));
        tips.add(Component.literal("Stacks up to 64. Press [R] while holding Machine Gun to reload.").withStyle(ChatFormatting.GOLD));
    }
}
