package com.godshand.item;

import com.godshand.client.model.GodsHandRenderer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

public class GodsHandItem extends Item {
    public GodsHandItem(Properties properties) {
        super(properties);
    }

    public static boolean isInOffHand(Player player) {
        return player != null && player.getOffhandItem().getItem() instanceof GodsHandItem;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand == InteractionHand.MAIN_HAND) {
            ItemStack offhand = player.getOffhandItem();
            if (offhand.isEmpty()) {
                player.setItemSlot(EquipmentSlot.OFFHAND, stack.copy());
                player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                level.playSound(null, player.blockPosition(), SoundEvents.NETHERITE_BLOCK_PLACE,
                        SoundSource.PLAYERS, 1.0f, 0.85f);
                return InteractionResultHolder.sidedSuccess(ItemStack.EMPTY, level.isClientSide);
            }
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.godshand.gods_hand.desc1").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("item.godshand.gods_hand.desc2").withStyle(ChatFormatting.RED));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private GodsHandRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new GodsHandRenderer();
                }
                return renderer;
            }
        });
    }
}
