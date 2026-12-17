package com.miraculousmod.item;

import com.miraculousmod.core.MiraculousType;
import com.miraculousmod.system.MiraculousManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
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

public class MiraculousJewelItem extends Item {
    private final MiraculousType type;

    public MiraculousJewelItem(MiraculousType type) {
        super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
        this.type = type;
    }

    public MiraculousType getMiraculousType() {
        return type;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            MiraculousManager.toggleTransform(sp, type);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Miraculous of " + type.getConcept() + " · Kwami: " + type.getKwamiName())
            .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("\"" + type.getTransformPhrase() + "\"")
            .withStyle(ChatFormatting.ITALIC, ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.literal("Press [C] or Right-Click to Transform").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("[R] " + type.getAbilityRName() + "  [Z] " + type.getAbilityZName() + "  [G] " + type.getAbilityGName())
            .withStyle(ChatFormatting.AQUA));
    }
}
