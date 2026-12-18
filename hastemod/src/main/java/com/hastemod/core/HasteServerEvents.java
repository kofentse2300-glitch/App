package com.hastemod.core;

import com.hastemod.HasteMod;
import com.hastemod.items.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = HasteMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class HasteServerEvents {

    @SubscribeEvent
    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide) {
            if (!player.getInventory().contains(new ItemStack(ModItems.HASTE_COMPASS.get()))) {
                player.getInventory().add(new ItemStack(ModItems.HASTE_COMPASS.get()));
                player.getInventory().add(new ItemStack(ModItems.COURIERS_BOARD.get()));
                player.getInventory().add(new ItemStack(ModItems.HIERS_JAVELIN.get()));
                player.getInventory().add(new ItemStack(ModItems.WRAITHS_HOURGLASS.get()));
                player.getInventory().add(new ItemStack(ModItems.SAGES_OVERDRIVE.get()));
            }
            player.sendSystemMessage(Component.literal("[Haste: Broken Worlds] Press ")
                    .withStyle(ChatFormatting.AQUA)
                    .append(Component.literal("[H]").withStyle(ChatFormatting.YELLOW))
                    .append(Component.literal(" or run ").withStyle(ChatFormatting.AQUA))
                    .append(Component.literal("/haste").withStyle(ChatFormatting.GOLD))
                    .append(Component.literal(" to start! Keys: R Board, G Grapple, Z Time Slow, C Overdrive").withStyle(ChatFormatting.GRAY)));
        }
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player && player.isNoGravity()) {
            event.setCanceled(true);
        }
    }
}
