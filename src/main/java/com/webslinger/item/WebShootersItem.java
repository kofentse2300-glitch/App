package com.webslinger.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class WebShootersItem extends Item {
    public WebShootersItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.webslinger.web_shooters.1"));
        tooltip.add(Component.translatable("tooltip.webslinger.web_shooters.2"));
        tooltip.add(Component.translatable("tooltip.webslinger.web_shooters.3"));
    }
}
