package com.hastemod.items;

import com.hastemod.network.HasteActionPacket;
import com.hastemod.network.HasteNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class HasteAbilityItem extends Item {
    private final String actionKey;

    public HasteAbilityItem(String actionKey, Properties properties) {
        super(properties);
        this.actionKey = actionKey;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            HasteNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> serverPlayer),
                    new HasteActionPacket(actionKey, "MEADOW", level.getGameTime()));
        }
        player.getCooldowns().addCooldown(this, 6);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        switch (actionKey) {
            case "START" -> {
                tooltip.add(Component.literal("Right-click or press [H] to start/stop a Haste Run").withStyle(ChatFormatting.AQUA));
                tooltip.add(Component.literal("Smooth clay terrain, giant machines & fast momentum").withStyle(ChatFormatting.GRAY));
            }
            case "R" -> {
                tooltip.add(Component.literal("Key [R] — Hoverboard Glide").withStyle(ChatFormatting.AQUA));
                tooltip.add(Component.literal("Summon the glowing Courier's Board beneath you.").withStyle(ChatFormatting.GRAY));
            }
            case "G" -> {
                tooltip.add(Component.literal("Key [G] — Grapple Slingshot").withStyle(ChatFormatting.YELLOW));
                tooltip.add(Component.literal("Tether forward to boost rings for explosive speed.").withStyle(ChatFormatting.GRAY));
            }
            case "Z" -> {
                tooltip.add(Component.literal("Key [Z] — Time Slow & Surge").withStyle(ChatFormatting.LIGHT_PURPLE));
                tooltip.add(Component.literal("Dilate gravity to line up Perfect Landings.").withStyle(ChatFormatting.GRAY));
            }
            case "C" -> {
                tooltip.add(Component.literal("Key [C] — Overdrive Boost Pulse").withStyle(ChatFormatting.GOLD));
                tooltip.add(Component.literal("Launch forward & upward with magnet spark pull.").withStyle(ChatFormatting.GRAY));
            }
        }
    }
}
