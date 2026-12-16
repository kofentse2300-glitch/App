package com.ninjagomod.item;

import com.ninjagomod.world.LandmarkBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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

public class RealmKeyItem extends Item {
    private final ResourceKey<Level> targetDimension;
    private final String realmName;

    public RealmKeyItem(ResourceKey<Level> targetDimension, String realmName, Properties props) {
        super(props);
        this.targetDimension = targetDimension;
        this.realmName = realmName;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            ServerLevel targetLevel = sp.server.getLevel(targetDimension);
            if (targetLevel != null) {
                LandmarkBuilder.teleportToRealm(sp, targetLevel);
                level.playSound(null, sp.blockPosition(), SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.8F, 1.1F);
            } else {
                sp.sendSystemMessage(Component.literal("Realm dimension not loaded: " + realmName).withStyle(ChatFormatting.RED));
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Opens a Realm Gate to: " + realmName).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Right Click to travel").withStyle(ChatFormatting.GRAY));
    }
}
