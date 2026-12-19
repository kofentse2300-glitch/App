package com.inkwellforge.item;

import com.inkwellforge.core.SuperArtType;
import com.inkwellforge.world.ArenaManager;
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
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class RubberHoseCharmItem extends Item {
    public RubberHoseCharmItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            SuperArtType next = ArenaManager.cycleSuperArt(sp);
            sp.displayClientMessage(Component.literal("Equipped Super Art: " + next.getDisplayName())
                    .withStyle(ChatFormatting.GOLD), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Right-click to cycle Super Art (I / II / III)").withStyle(ChatFormatting.AQUA));
        tip.add(Component.literal("Grants snappy 1930s rubber-hose agility.").withStyle(ChatFormatting.GRAY));
    }
}
