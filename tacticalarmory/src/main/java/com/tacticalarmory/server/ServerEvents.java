package com.tacticalarmory.server;

import com.tacticalarmory.gun.GunItem;
import com.tacticalarmory.injury.HitZone;
import com.tacticalarmory.injury.MobInjuryManager;
import com.tacticalarmory.injury.MobInjuryState;
import com.tacticalarmory.injury.RagdollCorpseEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class ServerEvents {
    @SubscribeEvent
    public void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity living = event.getEntity();
        if (living == null || living.isRemoved() || !living.isAlive()) return;
        MobInjuryManager.tickEntity(living);
    }

    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer sp && event.getTarget() instanceof LivingEntity living) {
            MobInjuryManager.syncToPlayer(living, sp);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onLivingDeath(LivingDeathEvent event) {
        if (event.isCanceled()) return;
        LivingEntity dead = event.getEntity();
        if (dead == null || dead.level().isClientSide || dead instanceof Player) return;
        if (dead instanceof EnderDragon || dead instanceof WitherBoss) return;
        try {
            MobInjuryState st = MobInjuryManager.getState(dead);
            if (st.hasAnyInjury() || event.getSource().getEntity() instanceof Player) {
                HitZone zone = (st.lastHitZoneOrdinal >= 0 && st.lastHitZoneOrdinal < HitZone.values().length)
                        ? HitZone.values()[st.lastHitZoneOrdinal] : HitZone.CHEST;
                RagdollCorpseEntity.spawnFromLiving(dead, zone, MobInjuryManager.getLastShotDir(dead));
                dead.deathTime = 19;
            }
        } catch (Throwable ignored) {
            // Never crash a server during entity death handling
        }
    }

    @SubscribeEvent
    public void onLivingAttack(LivingAttackEvent event) {
        if (event.getSource() == null) return;
        Entity attacker = event.getSource().getEntity();
        if (attacker instanceof LivingEntity living && !(attacker instanceof Player)) {
            if (!MobInjuryManager.getState(living).canUseMeleeAttack()) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public void onLivingHurt(LivingHurtEvent event) {
        if (event.getSource() == null) return;
        Entity attacker = event.getSource().getEntity();
        if (attacker instanceof LivingEntity living && !(attacker instanceof Player)) {
            float scale = MobInjuryManager.getState(living).meleeDamageScale();
            if (scale <= 0.0F) {
                event.setCanceled(true);
            } else if (scale < 0.99F) {
                event.setAmount(event.getAmount() * scale);
            }
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player == null || event.player.level().isClientSide) return;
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
