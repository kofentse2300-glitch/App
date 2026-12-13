package com.webslinger.server;

import com.webslinger.SuitUtil;
import com.webslinger.WebSlingerMod;
import com.webslinger.registry.ModEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = WebSlingerMod.MODID)
public final class ServerEvents {
    private ServerEvents() {}

    @SubscribeEvent
    public static void onFall(LivingFallEvent e) {
        if (e.getEntity() instanceof Player p) {
            if (SwingTracker.isProtected(p)) {
                e.setDistance(0.0F);
                e.setCanceled(true);
            } else if (SuitUtil.wearingFullSuit(p)) {
                e.setDamageMultiplier(0.4F); // the suit absorbs most of a hard landing
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;

        if (SwingTracker.isSwinging(p)) {
            p.fallDistance = 0.0F;
            // Re-validate ownership of the shooters about once a second (e.g. item thrown away).
            if (p.tickCount % 20 == 0 && !SuitUtil.canSling(p)) {
                SwingTracker.stop(p, 20);
            }
        }

        // Full-suit perk: spring-loaded legs.
        if (p.tickCount % 40 == 0 && SuitUtil.wearingFullSuit(p)) {
            p.addEffect(new MobEffectInstance(MobEffects.JUMP, 100, 1, true, false, true));
        }
    }

    /** Webbed mobs/players can't jump. */
    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent e) {
        if (e.getEntity().hasEffect(ModEffects.WEBBED.get())) {
            Vec3 m = e.getEntity().getDeltaMovement();
            e.getEntity().setDeltaMovement(m.x, Math.min(m.y, 0.0), m.z);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) SwingTracker.clear(p);
    }

    @SubscribeEvent
    public static void onDeath(net.minecraftforge.event.entity.living.LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) SwingTracker.stop(p, 0);
    }
}
