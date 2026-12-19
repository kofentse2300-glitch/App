package com.mythicfruits.data;

import com.mythicfruits.core.FormType;
import com.mythicfruits.core.FruitRules;
import com.mythicfruits.core.FruitType;
import com.mythicfruits.network.ModNetwork;
import com.mythicfruits.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber
public class FruitEvents {
    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player && !event.getObject().getCapability(FruitDataProvider.FRUIT_CAP).isPresent()) {
            event.addCapability(FruitDataProvider.ID, new FruitDataProvider());
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        event.getOriginal().getCapability(FruitDataProvider.FRUIT_CAP).ifPresent(oldCap ->
                event.getEntity().getCapability(FruitDataProvider.FRUIT_CAP).ifPresent(newCap -> newCap.copyFrom(oldCap)));
        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sp.getCapability(FruitDataProvider.FRUIT_CAP).ifPresent(cap -> ModNetwork.syncToPlayer(sp, cap));
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        player.getCapability(FruitDataProvider.FRUIT_CAP).ifPresent(cap -> {
            FruitType fruit = cap.getFruit();
            if (fruit == FruitType.NONE) return;
            if (event.getSource().is(DamageTypes.FALL) && FruitRules.isImmuneToFallDamage(fruit, cap.getFormIndex())) {
                event.setCanceled(true);
            } else if (event.getSource().is(DamageTypes.LIGHTNING_BOLT) && FruitRules.isImmuneToLightning(fruit)) {
                event.setCanceled(true);
            } else if (fruit == FruitType.PHOENIX && event.getSource().is(DamageTypes.IN_FIRE)) {
                event.setCanceled(true);
            }
        });
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()) return;
        if (!(event.player instanceof ServerPlayer player)) return;

        player.getCapability(FruitDataProvider.FRUIT_CAP).ifPresent(cap -> {
            cap.tickAll();
            FruitType fruit = cap.getFruit();
            if (fruit == FruitType.NONE) return;
            FormType form = FruitRules.getFormByIndex(fruit, cap.getFormIndex());
            if (form == null) return;

            if (!player.isCreative() && !player.isSpectator()) {
                boolean allow = form.isCanFly();
                if (player.getAbilities().mayfly != allow) {
                    player.getAbilities().mayfly = allow;
                    if (!allow) player.getAbilities().flying = false;
                    player.onUpdateAbilities();
                }
            }

            if (player.tickCount % 20 == 0) {
                if (form.getSpeedMultiplier() > 1.15f) {
                    int amp = form.getSpeedMultiplier() >= 1.5f ? 2 : 1;
                    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 45, amp, false, false, true));
                }
                if (form.getArmorBonus() >= 4.0f) {
                    int res = form.getArmorBonus() >= 9.0f ? 2 : 0;
                    player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 45, res, false, false, true));
                }
                if (fruit == FruitType.PHOENIX) {
                    player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 50, cap.getFormIndex() >= 2 ? 2 : 1, false, false, true));
                    player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 50, 0, false, false, true));
                }
                if (fruit == FruitType.DRAGON && cap.getFormIndex() >= 1) {
                    player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 50, 0, false, false, true));
                }
                if (fruit == FruitType.GUM_GUM && cap.getFormIndex() >= 4) {
                    player.addEffect(new MobEffectInstance(MobEffects.JUMP, 50, 3, false, false, true));
                }
                applyFormAuraHint(player, form);
                ModNetwork.syncToPlayer(player, cap);
            } else if (player.tickCount % 5 == 0) {
                ModNetwork.syncToPlayer(player, cap);
            }

            if (fruit == FruitType.MAGNET && player.tickCount % 4 == 0) {
                AABB area = player.getBoundingBox().inflate(7.5);
                List<ItemEntity> drops = player.level().getEntitiesOfClass(ItemEntity.class, area,
                        e -> e.getItem().is(Items.IRON_INGOT) || e.getItem().is(Items.IRON_NUGGET)
                                || e.getItem().is(Items.RAW_IRON) || e.getItem().is(Items.GOLD_INGOT));
                for (ItemEntity item : drops) {
                    Vec3 dir = player.position().add(0, 1, 0).subtract(item.position()).normalize();
                    item.setDeltaMovement(item.getDeltaMovement().add(dir.scale(0.18)));
                }
            }

            if (cap.isAuraActive() && form.getIndex() > 0 && player.tickCount % 6 == 0 && player.level() instanceof ServerLevel sl) {
                double x = player.getX(), y = player.getY() + 1.0, z = player.getZ();
                switch (fruit) {
                    case GUM_GUM -> {
                        sl.sendParticles(form == FormType.GUM_GEAR_5 ? ParticleTypes.CLOUD : ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y, z, 3, 0.45, 0.45, 0.45, 0.02);
                        if (form == FormType.GUM_GEAR_5) sl.sendParticles(ParticleTypes.END_ROD, x, y + 0.5, z, 2, 0.6, 0.6, 0.6, 0.03);
                    }
                    case DRAGON -> sl.sendParticles(form == FormType.DRAGON_FULL ? ParticleTypes.FLAME : ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 4, 0.6, 0.5, 0.6, 0.04);
                    case MAGNET -> sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 5, 0.55, 0.55, 0.55, 0.08);
                    case PHOENIX -> {
                        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 5, 0.6, 0.45, 0.6, 0.03);
                        sl.sendParticles(ParticleTypes.FLAME, x, y + 0.2, z, 2, 0.5, 0.4, 0.5, 0.02);
                    }
                    default -> {}
                }
            }
        });
    }

    private static void applyFormAuraHint(ServerPlayer player, FormType form) {
        if (form.getArmorItemId().isEmpty()) return;
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.isEmpty()) {
            ItemStack auraStack = switch (form.getArmorItemId()) {
                case "nika_hagoromo" -> new ItemStack(ModItems.NIKA_HAGOROMO.get());
                case "dragon_crown" -> new ItemStack(ModItems.DRAGON_CROWN.get());
                case "magnet_rig" -> new ItemStack(ModItems.MAGNET_RIG.get());
                case "phoenix_wings" -> new ItemStack(ModItems.PHOENIX_WINGS.get());
                default -> ItemStack.EMPTY;
            };
            if (!auraStack.isEmpty()) player.setItemSlot(EquipmentSlot.CHEST, auraStack);
        }
    }
}
