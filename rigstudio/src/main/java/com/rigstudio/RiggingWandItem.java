package com.rigstudio;

import com.rigstudio.data.RigState;
import com.rigstudio.network.OpenStudioPacket;
import com.rigstudio.network.RigNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class RiggingWandItem extends Item {
    public RiggingWandItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!player.level().isClientSide && player instanceof ServerPlayer sp) {
            if (!RigStudioServerEvents.canEdit(sp, target)) {
                sp.displayClientMessage(Component.literal("You need operator permission to rig another player.")
                        .withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }
            RigState state = RigStudioServerEvents.getState(target);
            if (!state.rigged) {
                state.rigged = true;
                RigStudioServerEvents.applyState(target, state);
                sp.displayClientMessage(Component.literal("Attached rig to " + target.getDisplayName().getString())
                        .withStyle(ChatFormatting.GOLD), true);
            } else {
                RigStudioServerEvents.syncToPlayer(sp, target);
            }
            RigNetwork.sendToPlayer(sp, new OpenStudioPacket(target.getId()));
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            RigState state = RigStudioServerEvents.getState(sp);
            if (!state.rigged) {
                state.rigged = true;
                RigStudioServerEvents.applyState(sp, state);
            } else {
                RigStudioServerEvents.syncToPlayer(sp, sp);
            }
            RigNetwork.sendToPlayer(sp, new OpenStudioPacket(sp.getId()));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.rigstudio.rigging_wand.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
