package com.tacticalarmory.server;

import com.tacticalarmory.gun.GunItem;
import com.tacticalarmory.injury.MobInjuryManager;
import com.tacticalarmory.injury.MobInjuryState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class ServerEvents {
    @SubscribeEvent
    public void onLivingTick(LivingEvent.LivingTickEvent event) {
        MobInjuryManager.tickEntity(event.getEntity());
    }

    @SubscribeEvent
    public void onLivingAttack(LivingAttackEvent event) {
        Entity attacker = event.getSource().getEntity();
        if (attacker instanceof LivingEntity living && !(attacker instanceof Player)) {
            MobInjuryState state = MobInjuryManager.getState(living);
            if (!state.canUseMeleeAttack()) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public void onLivingHurt(LivingHurtEvent event) {
        Entity attacker = event.getSource().getEntity();
        if (attacker instanceof LivingEntity living && !(attacker instanceof Player)) {
            MobInjuryState state = MobInjuryManager.getState(living);
            float scale = state.meleeDamageScale();
            if (scale <= 0.0F) {
                event.setCanceled(true);
            } else if (scale < 0.99F) {
                event.setAmount(event.getAmount() * scale);
            }
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        Player player = event.player;
        ItemStack held = player.getMainHandItem();
        if (!(held.getItem() instanceof GunItem gun)) return;

        CompoundTag tag = held.getTag();
        if (tag == null) return;
        long end = tag.getLong(GunItem.TAG_RELOAD_END);
        if (end > 0 && player.level().getGameTime() >= end) {
            int needed = gun.spec.magSize - gun.getAmmo(held);
            int loaded = GunItem.consumeReserveAmmo(player, gun.spec, needed);
            gun.setAmmo(held, gun.getAmmo(held) + loaded);
            tag.putLong(GunItem.TAG_RELOAD_END, 0);
            player.level().playSound(null, player.blockPosition(), SoundEvents.PISTON_CONTRACT,
                    SoundSource.PLAYERS, 0.55F, gun.spec.reloadSoundPitch + 0.35F);
        }
    }
}
