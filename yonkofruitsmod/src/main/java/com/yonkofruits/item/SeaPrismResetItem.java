package com.yonkofruits.item;

import com.yonkofruits.capability.YonkoDataProvider;
import com.yonkofruits.core.FruitType;
import com.yonkofruits.network.ModNetwork;
import com.yonkofruits.server.FormHandler;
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

public class SeaPrismResetItem extends Item {
    public SeaPrismResetItem() {
        super(new Properties().stacksTo(16).rarity(Rarity.RARE));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.getCapability(YonkoDataProvider.CAPABILITY).ifPresent(cap -> {
                cap.state().setFruit(FruitType.NONE);
                FormHandler.applyFormAttributes(serverPlayer);
                FormHandler.removeAvatarEntity(serverPlayer);
                ModNetwork.syncToPlayer(serverPlayer);
                serverPlayer.displayClientMessage(Component.literal("Devil Fruit power purged by Sea Prism!").withStyle(ChatFormatting.AQUA), true);
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.9f, 1.2f);
            });
            if (!player.isCreative()) {
                stack.shrink(1);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Right-click to purge your active Devil Fruit.").withStyle(ChatFormatting.GRAY));
    }
}
