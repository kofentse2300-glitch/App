package com.valentinemod.system;

import com.valentinemod.armor.CupidSeraphArmorItem;
import com.valentinemod.core.ValentineConstants;
import com.valentinemod.core.ValentineLogic;
import com.valentinemod.registry.ModBiomes;
import com.valentinemod.registry.ModEffects;
import com.valentinemod.registry.ModParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class ValentineEvents {
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    public static int countSeraphArmor(Player player) {
        int count = 0;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!stack.isEmpty() && stack.getItem() instanceof CupidSeraphArmorItem) {
                count++;
            }
        }
        return count;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Player player = event.player;
        int worn = countSeraphArmor(player);
        boolean inSanctuary = player.level().getBiome(player.blockPosition()).is(ModBiomes.ROSEPETAL_SANCTUARY);

        if (ValentineLogic.isFullSeraphSet(worn)) {
            if (!player.onGround() && !player.isInWater() && !player.getAbilities().flying) {
                Vec3 vel = player.getDeltaMovement();
                double nextVy = ValentineLogic.computeSeraphGlideVy(vel.y, player.isShiftKeyDown(), inSanctuary);
                if (nextVy != vel.y) {
                    player.setDeltaMovement(vel.x, nextVy, vel.z);
                    player.resetFallDistance();
                }
            }
            if (!player.level().isClientSide && player.level() instanceof ServerLevel sl) {
                if (player.tickCount % 6 == 0 && (player.isSprinting() || !player.onGround())) {
                    sl.sendParticles(ModParticles.FLOATING_HEART.get(),
                            player.getX(), player.getY() + 0.8, player.getZ(),
                            1, 0.35, 0.25, 0.35, 0.02);
                }
                if (inSanctuary && player.tickCount % ValentineConstants.SANCTUARY_CHECK_INTERVAL_TICKS == 0) {
                    player.addEffect(new MobEffectInstance(ModEffects.LOVES_GRACE.get(), 60, 0, true, false));
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player) {
            int worn = countSeraphArmor(player);
            if (worn > 0) {
                event.setDamageMultiplier(ValentineLogic.computeSeraphFallDamage(1.0f, worn));
            }
        }
    }

    private ValentineEvents() {}
}
