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
     * Intercepts attacks when player has Riot Shield Protectiveness toggled ON (G key in offhand/mainhand)
     * or is actively blocking with Right-Click. Withstands 25 hearts (50 HP) before overloading for 5 seconds.
     */
    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent e) {
        if (!(e.getEntity() instanceof Player player) || player.level().isClientSide) return;
        if (e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;

        ItemStack shield = ItemStack.EMPTY;
        if (player.isUsingItem() && player.getUseItem().getItem() instanceof RiotShieldItem) {
            shield = player.getUseItem();
        } else {
            ItemStack off = player.getOffhandItem();
            ItemStack main = player.getMainHandItem();
            if (off.getItem() instanceof RiotShieldItem && RiotShieldItem.isGuardActive(off)) {
                shield = off;
            } else if (main.getItem() instanceof RiotShieldItem && RiotShieldItem.isGuardActive(main)) {
                shield = main;
            }
        }

        if (shield.isEmpty() || RiotShieldItem.isOverloaded(shield)) return;

        Vec3 srcPos = e.getSource().getSourcePosition();
        if (srcPos != null) {
            Vec3 toSrc = srcPos.subtract(player.position());
            Vec3 horiz = new Vec3(toSrc.x, 0, toSrc.z);
            Vec3 look = player.getLookAngle();
            Vec3 lookHoriz = new Vec3(look.x, 0, look.z);
            if (horiz.lengthSqr() > 1e-4 && lookHoriz.lengthSqr() > 1e-4) {
                double dot = horiz.normalize().dot(lookHoriz.normalize());
                // Wide 210-degree riot guard arc while protectiveness is active
                if (dot < -0.35) return;
            }
        }

        e.setCanceled(true);
        RiotShieldItem.absorbDamage(player, shield, e.getAmount());
    }
}
