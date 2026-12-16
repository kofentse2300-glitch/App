package com.apexsupercars.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class CarWrenchItem extends Item {
    public CarWrenchItem(Properties props) {
        super(props);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Right-click Supercar: Inspect telemetry").withStyle(ChatFormatting.AQUA));
        tip.add(Component.literal("Sneak + Right-click: Pack Supercar into inventory").withStyle(ChatFormatting.GRAY));
    }
}
