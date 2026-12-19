package com.inkwellforge.item;

import com.inkwellforge.registry.InkwellItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class InkContractKitItem extends Item {
    public InkContractKitItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            grant(player, new ItemStack(InkwellItems.PEASHOOTER.get()));
            grant(player, new ItemStack(InkwellItems.SPREAD_SHOT.get()));
            grant(player, new ItemStack(InkwellItems.CHASER.get()));
            grant(player, new ItemStack(InkwellItems.LOBBER.get()));
            grant(player, new ItemStack(InkwellItems.BARON_ROOT_SIGN_ITEM.get()));
            grant(player, new ItemStack(InkwellItems.BRASS_AUTOMATON_SIGN_ITEM.get()));
            grant(player, new ItemStack(InkwellItems.KING_ROLLER_SIGN_ITEM.get()));
            grant(player, new ItemStack(InkwellItems.RUBBER_HOSE_CHARM.get()));
            level.playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                    SoundSource.PLAYERS, 0.8f, 1.15f);
            player.displayClientMessage(Component.literal("Granted full Inkwell Contract Kit — place a Boss Sign and right-click it!")
                    .withStyle(ChatFormatting.GOLD), true);
            if (!player.isCreative()) {
                stack.shrink(1);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private void grant(Player player, ItemStack item) {
        if (!player.getInventory().add(item)) {
            player.drop(item, false);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Right-click to receive all 4 weapons,").withStyle(ChatFormatting.YELLOW));
        tip.add(Component.literal("the 3 Boss Contract Signs & Rubber-Hose Charm.").withStyle(ChatFormatting.GRAY));
    }
}
