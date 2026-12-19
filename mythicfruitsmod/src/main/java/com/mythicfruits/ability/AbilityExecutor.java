package com.mythicfruits.ability;

import com.mythicfruits.core.AbilityDef;
import com.mythicfruits.core.FormType;
import com.mythicfruits.core.FruitRules;
import com.mythicfruits.core.FruitType;
import com.mythicfruits.data.FruitDataProvider;
import com.mythicfruits.entity.AbilityEffectEntity;
import com.mythicfruits.entity.TransformationAuraEntity;
import com.mythicfruits.network.ModNetwork;
import com.mythicfruits.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class AbilityExecutor {
    private AbilityExecutor() {}

    public static void toggleAura(ServerPlayer player) {
        player.getCapability(FruitDataProvider.FRUIT_CAP).ifPresent(cap -> {
            cap.setAuraActive(!cap.isAuraActive());
            ModNetwork.syncToPlayer(player, cap);
        });
    }

    public static void cycleForm(ServerPlayer player, int delta) {
        player.getCapability(FruitDataProvider.FRUIT_CAP).ifPresent(cap -> {
            if (cap.getFruit() == FruitType.NONE) return;
            int nextIdx = FruitRules.cycleFormIndex(cap.getFruit(), cap.getFormIndex(), delta);
            cap.setFormIndex(nextIdx);
            FormType form = FruitRules.getFormByIndex(cap.getFruit(), nextIdx);
            if (form == null) return;

            // Swap 3D GeckoLib transformation aura item cleanly when switching forms
            if (form.getArmorItemId().isEmpty()) {
                ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
                if (chest.is(ModItems.NIKA_HAGOROMO.get()) || chest.is(ModItems.DRAGON_CROWN.get())
                        || chest.is(ModItems.MAGNET_RIG.get()) || chest.is(ModItems.PHOENIX_WINGS.get())) {
                    player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                }
            } else {
                ItemStack aura = switch (form.getArmorItemId()) {
                    case "nika_hagoromo" -> new ItemStack(ModItems.NIKA_HAGOROMO.get());
                    case "dragon_crown" -> new ItemStack(ModItems.DRAGON_CROWN.get());
                    case "magnet_rig" -> new ItemStack(ModItems.MAGNET_RIG.get());
                    case "phoenix_wings" -> new ItemStack(ModItems.PHOENIX_WINGS.get());
                    default -> ItemStack.EMPTY;
                };
                if (!aura.isEmpty()) player.setItemSlot(EquipmentSlot.CHEST, aura);
            }

            TransformationAuraEntity.spawnAt(player.level(), player);
            ModNetwork.playAnimTracking(player, "transform_roar", 3);
            ModNetwork.sendVfxPulse(player, "transform_" + cap.getFruit().getId(), form.getVfxColor(),
                    3.6f, nextIdx >= 2 ? 0.9f : 0.45f, form.getDisplayName());
            ModNetwork.syncToPlayer(player, cap);

            player.level().playSound(null, player.blockPosition(),
                    nextIdx >= 2 ? SoundEvents.ENDER_DRAGON_GROWL : SoundEvents.BEACON_POWER_SELECT,
                    SoundSource.PLAYERS, 1.0f, nextIdx >= 2 ? 1.15f : 1.3f);
        });
    }

    public static void execute(ServerPlayer player, int slot) {
        if (slot < 0 || slot > 4) return;
        player.getCapability(FruitDataProvider.FRUIT_CAP).ifPresent(cap -> {
            FruitType fruit = cap.getFruit();
            if (fruit == FruitType.NONE) return;
            AbilityDef def = AbilityDef.get(fruit, slot);
            if (def == null) return;
            if (cap.getCooldown(slot) > 0 || cap.getStamina() < def.staminaCost()) return;

            FormType form = FruitRules.getFormByIndex(fruit, cap.getFormIndex());
            float dmg = FruitRules.computeAbilityDamage(def, form);
            cap.setCooldown(slot, def.cooldownTicks());
            cap.setStamina(cap.getStamina() - def.staminaCost());
            ModNetwork.syncToPlayer(player, cap);
            ModNetwork.playAnimTracking(player, def.playerAnim(), 2);

            ServerLevel sl = player.serverLevel();
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle().normalize();

            switch (def.id()) {
                case "gum_pistol" -> {
                    float scale = cap.getFormIndex() >= 2 ? 1.8f : 1.1f;
                    AbilityEffectEntity.spawn(sl, player, "elastic_fist", "haki_punch", eye.add(look.scale(1.4)), look.scale(1.55), dmg, scale, 18, 2.2f, cap.getFormIndex() >= 2, false);
                    sl.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1.0f, 0.9f);
                }
                case "gum_gatling" -> {
                    for (int i = -1; i <= 1; i++) {
                        Vec3 offset = eye.add(look.scale(1.3)).add(i * 0.65, (i % 2) * 0.35, -i * 0.4);
                        AbilityEffectEntity.spawn(sl, player, "elastic_fist", "gatling", offset, look.scale(1.8), dmg, 0.85f, 16, 1.9f, false, false);
                    }
                    sl.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, 1.4f);
                }
                case "gum_rocket" -> {
                    player.setDeltaMovement(look.scale(2.2).add(0, 0.45, 0));
                    player.hurtMarked = true;
                    AbilityEffectEntity.spawn(sl, player, "shockwave_ring", "dash_wind", player.position().add(0, 0.8, 0), Vec3.ZERO, dmg, 1.4f, 14, 3.0f, false, false);
                    sl.playSound(null, player.blockPosition(), SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, 1.0f, 1.3f);
                }
                case "gum_bajrang" -> {
                    AbilityEffectEntity.spawn(sl, player, "elastic_fist", "nika_slam", eye.add(look.scale(3.0)).add(0, 2.5, 0), look.scale(1.15).add(0, -0.35, 0), dmg, 3.6f, 28, 4.6f, true, false);
                    ModNetwork.sendVfxPulse(player, "nika_slam", 0xFFE680, 6.0f, 1.1f, "BAJRANG GUN");
                    sl.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.3f, 0.7f);
                }
                case "gum_drums" -> {
                    radialKnockback(sl, player, 9.5, dmg, 1.3, false);
                    AbilityEffectEntity.spawn(sl, player, "shockwave_ring", "drums_haki", player.position().add(0, 0.5, 0), Vec3.ZERO, dmg, 2.8f, 20, 6.5f, false, false);
                    ModNetwork.sendVfxPulse(player, "drums_haki", 0xFFF2B2, 6.5f, 0.75f, "DRUMS OF LIBERATION");
                    sl.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASEDRUM.get(), SoundSource.PLAYERS, 1.5f, 0.75f);
                }
                case "dragon_bolo" -> {
                    AbilityEffectEntity.spawn(sl, player, "dragon_beam", "fire_beam", eye.add(look.scale(2.0)), look.scale(1.65), dmg, 1.7f, 28, 2.8f, true, false);
                    ModNetwork.sendVfxPulse(player, "fire_beam", 0xFF7B29, 3.8f, 0.65f, "");
                    sl.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.2f, 0.65f);
                }
                case "dragon_kaifu" -> {
                    for (int i = -1; i <= 1; i++) {
                        Vec3 spread = look.yRot(i * 0.22f);
                        AbilityEffectEntity.spawn(sl, player, "wind_crescent", "wind_slash", eye.add(spread.scale(1.5)), spread.scale(1.85), dmg, 1.3f, 24, 2.4f, false, false);
                    }
                    sl.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.1f, 0.8f);
                }
                case "dragon_twister" -> {
                    AbilityEffectEntity.spawn(sl, player, "wind_crescent", "cyclone", eye.add(look.scale(4.0)), look.scale(0.35), dmg, 2.2f, 44, 5.2f, false, true);
                    ModNetwork.sendVfxPulse(player, "cyclone", 0x8DEFFF, 5.0f, 0.55f, "TATSUMAKI");
                    sl.playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 1.2f, 0.9f);
                }
                case "dragon_flaming" -> {
                    player.setDeltaMovement(look.scale(1.85).add(0, 0.25, 0));
                    player.hurtMarked = true;
                    AbilityEffectEntity.spawn(sl, player, "dragon_beam", "magma_surge", eye.add(look.scale(1.8)), look.scale(1.8), dmg, 3.2f, 34, 4.5f, true, false);
                    ModNetwork.sendVfxPulse(player, "magma_surge", 0xFF4F1C, 6.2f, 1.1f, "FLAMING DRUM DRAGON");
                    sl.playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.4f, 0.7f);
                }
                case "dragon_raimei" -> {
                    player.setDeltaMovement(look.scale(2.6));
                    player.hurtMarked = true;
                    radialKnockback(sl, player, 6.5, dmg, 1.6, false);
                    AbilityEffectEntity.spawn(sl, player, "shockwave_ring", "thunder_bagua", eye.add(look.scale(2.2)), Vec3.ZERO, dmg, 2.1f, 16, 4.2f, false, false);
                    ModNetwork.sendVfxPulse(player, "thunder_bagua", 0xC83DFF, 4.5f, 0.95f, "RAIMEI HAKKE");
                    sl.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.2f, 1.1f);
                }
                case "magnet_repel" -> {
                    boolean pull = player.isShiftKeyDown();
                    radialKnockback(sl, player, 9.0, dmg, pull ? -1.2 : 1.7, pull);
                    AbilityEffectEntity.spawn(sl, player, "shockwave_ring", "mag_pulse", player.position().add(0, 1.0, 0), Vec3.ZERO, dmg * 0.5f, 2.2f, 18, 4.5f, false, pull);
                    ModNetwork.sendVfxPulse(player, "mag_pulse", pull ? 0x7CE8FF : 0xFF3B8E, 5.2f, 0.5f, pull ? "ATTRACT" : "REPEL");
                    sl.playSound(null, player.blockPosition(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 1.0f, pull ? 1.4f : 0.75f);
                }
                case "magnet_gibson" -> {
                    AbilityEffectEntity.spawn(sl, player, "scrap_gauntlet", "scrap_smash", eye.add(look.scale(1.6)), look.scale(1.5), dmg, 1.6f, 22, 2.6f, true, false);
                    sl.playSound(null, player.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.0f, 0.7f);
                }
                case "magnet_vise" -> {
                    AbilityEffectEntity.spawn(sl, player, "scrap_gauntlet", "twin_crush", eye.add(look.scale(4.5)).add(2.5, 0, 0), new Vec3(-0.65, 0, 0), dmg, 1.5f, 20, 3.0f, false, true);
                    AbilityEffectEntity.spawn(sl, player, "scrap_gauntlet", "twin_crush", eye.add(look.scale(4.5)).add(-2.5, 0, 0), new Vec3(0.65, 0, 0), dmg, 1.5f, 20, 3.0f, false, true);
                    sl.playSound(null, player.blockPosition(), SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 1.1f, 0.8f);
                }
                case "magnet_railgun" -> {
                    AbilityEffectEntity.spawn(sl, player, "railgun_cannon", "railgun_beam", eye.add(look.scale(2.2)), look.scale(2.6), dmg, 2.1f, 30, 3.2f, true, false);
                    ModNetwork.sendVfxPulse(player, "railgun_beam", 0xFF3DA5, 6.5f, 1.25f, "DAMNED PUNK");
                    sl.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.4f, 1.25f);
                }
                case "magnet_assign" -> {
                    radialKnockback(sl, player, 10.5, dmg, -1.6, true);
                    AbilityEffectEntity.spawn(sl, player, "shockwave_ring", "mag_assign", eye.add(look.scale(4.0)), Vec3.ZERO, dmg, 2.4f, 26, 5.5f, false, true);
                    ModNetwork.sendVfxPulse(player, "mag_assign", 0x7CE8FF, 5.8f, 0.8f, "ASSIGN");
                    sl.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.1f, 0.85f);
                }
                case "phoenix_bluebird" -> {
                    player.setDeltaMovement(look.scale(2.15).add(0, 0.2, 0));
                    player.hurtMarked = true;
                    AbilityEffectEntity.spawn(sl, player, "phoenix_shield", "bluebird", eye.add(look.scale(1.5)), look.scale(1.85), dmg, 1.4f, 18, 2.6f, false, false);
                    sl.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.1f, 1.4f);
                }
                case "phoenix_brand" -> {
                    AbilityEffectEntity.spawn(sl, player, "wind_crescent", "blue_fire_arc", eye.add(look.scale(1.6)), look.scale(1.75), dmg, 1.85f, 24, 3.0f, false, false);
                    sl.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0f, 1.25f);
                }
                case "phoenix_cyclone" -> {
                    player.heal(10.0f);
                    player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 2));
                    radialKnockback(sl, player, 8.5, dmg, 1.25, false);
                    AbilityEffectEntity.spawn(sl, player, "shockwave_ring", "heal_dome", player.position().add(0, 0.8, 0), Vec3.ZERO, dmg * 0.4f, 2.6f, 28, 5.0f, false, false);
                    ModNetwork.sendVfxPulse(player, "heal_dome", 0x29D9FF, 6.0f, 0.55f, "RESURRECTION FLAME");
                    sl.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.3f, 1.1f);
                }
                case "phoenix_meteor" -> {
                    player.heal(16.0f);
                    player.setDeltaMovement(look.scale(1.6).add(0, -0.55, 0));
                    player.hurtMarked = true;
                    AbilityEffectEntity.spawn(sl, player, "phoenix_shield", "phoenix_nova", eye.add(look.scale(2.0)), look.scale(1.35), dmg, 3.4f, 28, 4.8f, true, false);
                    ModNetwork.sendVfxPulse(player, "phoenix_nova", 0xFFD24D, 7.0f, 1.05f, "UNDYING METEOR");
                    sl.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.3f, 0.9f);
                }
                case "phoenix_shield" -> {
                    AbilityEffectEntity.spawn(sl, player, "phoenix_shield", "flame_guard", eye.add(look.scale(2.0)), Vec3.ZERO, dmg, 1.9f, 55, 3.2f, false, false);
                    player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 2));
                    sl.playSound(null, player.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.2f, 1.2f);
                }
                default -> {}
            }

            sl.sendParticles(ParticleTypes.FLASH, eye.x + look.x, eye.y + look.y, eye.z + look.z, 1, 0, 0, 0, 0);
        });
    }

    private static void radialKnockback(ServerLevel sl, ServerPlayer caster, double radius, float dmg, double strength, boolean pull) {
        AABB box = caster.getBoundingBox().inflate(radius);
        List<LivingEntity> list = sl.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && e != caster);
        for (LivingEntity target : list) {
            target.hurt(sl.damageSources().magic(), dmg);
            Vec3 dir = target.position().subtract(caster.position()).normalize();
            double mult = pull ? -Math.abs(strength) : strength;
            target.setDeltaMovement(dir.x * mult, pull ? 0.3 : 0.65, dir.z * mult);
        }
    }
}
