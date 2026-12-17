package com.miraculousmod.item;

import com.miraculousmod.core.MiraculousType;
import com.miraculousmod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class MiracleBoxItem extends Item {
    public MiracleBoxItem() {
        super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            for (MiraculousType type : MiraculousType.values()) {
                ItemStack jewel = new ItemStack(ModItems.JEWELS.get(type).get());
                if (!sp.getInventory().add(jewel)) {
                    sp.drop(jewel, false);
                }
            }
            level.playSound(null, sp.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 1.25f);
            sp.displayClientMessage(Component.literal("The Miracle Box opens — 8 Miraculouses awaken!").withStyle(ChatFormatting.GOLD), true);
            if (!sp.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean isFoil(ItemStack stack) { return true; }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Guardian's Octagonal Box").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Right-Click to claim all 8 Miraculous jewels").withStyle(ChatFormatting.GRAY));
    }
}
