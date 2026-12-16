package com.manhuntmod.item;

import com.manhuntmod.client.ClientManhuntState;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class HunterCompassItem extends Item {
    public HunterCompassItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) {
            if (ClientManhuntState.hasNearest) {
                int dist = (int) Math.round(ClientManhuntState.nearestDist);
                double dy = ClientManhuntState.nearestY - player.getY();
                String elev = dy > 3 ? " [ABOVE]" : (dy < -3 ? " [BELOW]" : " [LEVEL]");
                player.displayClientMessage(
                        Component.literal("Nearest Hunter: " + ClientManhuntState.nearestRole + " - " + dist + "m" + elev)
                                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                        true);
            } else {
                player.displayClientMessage(
                        Component.literal("No hunters detected nearby.").withStyle(ChatFormatting.GRAY),
                        true);
            }
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.literal("Tracks the nearest active Hunter mob.").withStyle(ChatFormatting.RED));
        tips.add(Component.literal("Right-Click for exact distance & elevation.").withStyle(ChatFormatting.GRAY));
    }
}
