package com.abyssalvoyage.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class TranquilizerDartItem extends Item {
    public TranquilizerDartItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Ammo for Tranquilizer Shotgun & Sniper.").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Crafted from Piranha Fangs + Venom Glands.").withStyle(ChatFormatting.GRAY));
    }
}
