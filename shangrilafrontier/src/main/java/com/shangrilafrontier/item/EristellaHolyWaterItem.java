package com.shangrilafrontier.item;

import com.shangrilafrontier.core.SLFEffects;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class EristellaHolyWaterItem extends Item {
    public EristellaHolyWaterItem() {
        super(new Properties().stacksTo(8));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            player.removeEffect(SLFEffects.CLEAR_SKY_SHOCK.get());
            player.removeEffect(SLFEffects.MUD_SLOW.get());
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 360, 1));
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1));
            player.heal(10.0f);
            player.sendSystemMessage(Component.literal("\u00a7b[Eristella Blessing] Clear Sky lightning suppressed!"));
            level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8f, 1.35f);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.literal("\u00a77Sacred flask blessed by Eristella."));
        tips.add(Component.literal("\u00a7bCounters Wezaemon's Clear Sky shock & heals HP."));
    }
}
