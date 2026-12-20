package com.jujutsukaisen.technique;

import com.jujutsukaisen.capability.PlayerJujutsuDataProvider;
import com.jujutsukaisen.network.ModNetwork;
import com.jujutsukaisen.network.packet.VfxBurstS2CPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.List;

/**
 * Active server-side gameplay effects for the O-key Jujutsu utility states:
 * - CE Reinforcement: swiftness boost + 30% incoming damage reduction (+ combo boost in CombatHandler).
 * - Reverse Cursed Technique (RCT): smooth health restoration, status cleansing, luminous mist rings.
 * - Simple Domain: 45% damage mitigation + active incoming projectile deflection within 3.2 blocks.
 */
public final class UtilityStateHandler {

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        player.getCapability(PlayerJujutsuDataProvider.CAPABILITY).ifPresent(data -> {
            if (data.isCeReinforcementActive() && player.tickCount % 20 == 0) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 35, 0, true, false, false));
            }

            if (data.isRctActive()) {
                if (player.tickCount % 4 == 0 && player.getHealth() < player.getMaxHealth()) {
                    player.heal(0.5F);
                }
                if (player.tickCount % 20 == 0) {
                    player.removeEffect(MobEffects.POISON);
                    player.removeEffect(MobEffects.WITHER);
                    player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                }
                if (player.tickCount % 16 == 0) {
                    ModNetwork.sendToNearby(level, player.getX(), player.getY() + 0.6, player.getZ(), 40.0,
                            new VfxBurstS2CPacket(VfxBurstS2CPacket.BurstType.SHOCKWAVE_RING,
                                    player.getX(), player.getY() + 0.45, player.getZ(),
                                    0.0, 1.0, 0.0, 1.45F, 14, 0xFFBCFFE7, 0xFFFFFFFF));
                }
            }

            if (data.isSimpleDomainActive()) {
                // Deflect incoming enemy projectiles entering the cyan geometric ring
                AABB dome = player.getBoundingBox().inflate(3.2);
                List<Projectile> projectiles = level.getEntitiesOfClass(Projectile.class, dome,
                        p -> p.isAlive() && p.getOwner() != player && p.getDeltaMovement().lengthSqr() > 0.01);
                for (Projectile proj : projectiles) {
                    Vec3 out = proj.position().subtract(player.position().add(0.0, 1.0, 0.0));
                    if (out.lengthSqr() < 1.0E-4) out = new Vec3(0, 1, 0);
                    proj.setDeltaMovement(out.normalize().scale(1.15));
                    proj.hurtMarked = true;
                    ModNetwork.sendToNearby(level, proj.getX(), proj.getY(), proj.getZ(), 40.0,
                            new VfxBurstS2CPacket(VfxBurstS2CPacket.BurstType.LIGHTNING_ARC,
                                    player.getX(), player.getY() + 1.0, player.getZ(),
                                    proj.getX(), proj.getY(), proj.getZ(),
                                    0.8F, 6, 0xFF33E8FF, 0xFFFFFFFF));
                }
            }
        });
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        player.getCapability(PlayerJujutsuDataProvider.CAPABILITY).ifPresent(data -> {
            if (data.isSimpleDomainActive()) {
                event.setAmount(event.getAmount() * 0.55F);
            } else if (data.isCeReinforcementActive()) {
                event.setAmount(event.getAmount() * 0.70F);
            }
        });
    }

    private UtilityStateHandler() {}
}
