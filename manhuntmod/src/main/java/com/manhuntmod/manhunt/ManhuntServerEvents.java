package com.manhuntmod.manhunt;

import com.manhuntmod.item.RiotShieldItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class ManhuntServerEvents {
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END) {
            ManhuntManager.tickServer(e.getServer());
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            ManhuntManager.syncAll(sp.getServer());
        }
    }

    /**
     * Intercepts frontal / explosive attacks when player is blocking with the 3D Riot Shield.
     * Withstands 25 hearts (50.0F HP) before overloading and falling for 5 seconds (100 ticks).
     */
    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent e) {
        if (!(e.getEntity() instanceof Player player) || player.level().isClientSide) return;
        if (e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;

        ItemStack active = player.getUseItem();
        if (!(active.getItem() instanceof RiotShieldItem) || !player.isUsingItem()) return;
        if (RiotShieldItem.isOverloaded(active)) return;

        Vec3 srcPos = e.getSource().getSourcePosition();
        if (srcPos != null) {
            Vec3 toSrc = srcPos.subtract(player.position());
            Vec3 horiz = new Vec3(toSrc.x, 0, toSrc.z);
            Vec3 look = player.getLookAngle();
            Vec3 lookHoriz = new Vec3(look.x, 0, look.z);
            if (horiz.lengthSqr() > 1e-4 && lookHoriz.lengthSqr() > 1e-4) {
                double dot = horiz.normalize().dot(lookHoriz.normalize());
                // Wide 150-degree frontal riot shield arc
                if (dot < -0.25) return;
            }
        }

        // Block the damage & apply to the 25-heart Riot Shield pool
        e.setCanceled(true);
        RiotShieldItem.absorbDamage(player, active, e.getAmount());
    }
}
