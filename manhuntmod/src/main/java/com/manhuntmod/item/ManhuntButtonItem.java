package com.manhuntmod.item;

import com.manhuntmod.client.screen.ManhuntControlScreen;
import com.manhuntmod.manhunt.ManhuntManager;
import com.manhuntmod.manhunt.ManhuntSavedData;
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
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ManhuntButtonItem extends Item {
    public ManhuntButtonItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                ManhuntSavedData data = ManhuntSavedData.get(sp.serverLevel());
                switch (data.state) {
                    case IDLE -> ManhuntManager.start(sp);
                    case ACTIVE -> ManhuntManager.pause(sp);
                    case PAUSED -> ManhuntManager.resume(sp);
                }
            }
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
        }

        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ManhuntControlScreen::open);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.literal("Right-Click: Open Start / Pause / End Panel").withStyle(ChatFormatting.GOLD));
        tips.add(Component.literal("Shift + Right-Click: Quick Start / Pause / Resume").withStyle(ChatFormatting.GRAY));
    }
}
