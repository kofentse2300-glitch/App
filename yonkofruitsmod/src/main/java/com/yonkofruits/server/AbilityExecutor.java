package com.yonkofruits.server;

import com.yonkofruits.capability.YonkoDataProvider;
import com.yonkofruits.core.AbilityDefinition;
import com.yonkofruits.core.FormDefinition;
import com.yonkofruits.core.FruitCatalog;
import com.yonkofruits.core.FruitType;
import com.yonkofruits.entity.AbilityVfxEntity;
import com.yonkofruits.network.ModNetwork;
import com.yonkofruits.network.VfxBurstPacket;
import com.yonkofruits.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class AbilityExecutor {
    private AbilityExecutor() {}

    public static boolean executeAbility(ServerPlayer player, int slot) {
        final boolean[] success = {false};
        player.getCapability(YonkoDataProvider.CAPABILITY).ifPresent(cap -> {
            var state = cap.state();
            if (state.getFruit() == FruitType.NONE) return;

            AbilityDefinition ability = FruitCatalog.getAbility(state.getFruit(), slot);
            if (ability == null) return;

            if (!state.tryConsume(ability)) {
                int cd = state.getCooldown(slot);
                if (cd > 0) {
                    player.displayClientMessage(Component.literal(ability.displayName() + " ready in " + String.format("%.1fs", cd / 20.0)).withStyle(ChatFormatting.GRAY), true);
                } else {
                    player.displayClientMessage(Component.literal("Not enough Haki / Energy!").withStyle(ChatFormatting.RED), true);
                }
                return;
            }

            FormDefinition form = state.getActiveForm();
            ServerLevel level = player.serverLevel();
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle().normalize();
            float damage = ability.damageForForm(form);

            performAbility(player, level, ability, form, eye, look, damage, state);
            ModNetwork.syncToPlayer(player);
            success[0] = true;
        });
        return success[0];
    }

    private static void performAbility(ServerPlayer player, ServerLevel level, AbilityDefinition ability, FormDefinition form,
                                       Vec3 eye, Vec3 look, float damage, com.yonkofruits.core.YonkoState state) {
        String id = ability.id();

        // Spawning signature 3D GeckoLib VFX entity
        Vec3 spawnPos = eye.add(look.scale(Math.min(2.6, Math.max(1.2, ability.range() * 0.1))));
        Vec3 drift = Vec3.ZERO;
        float scale = switch (id) {
            case "nika_bajrang" -> 3.6f;
            case "dragon_kaen_daiko" -> 3.2f;
            case "magnet_damned_punk" -> 2.4f;
            case "dragon_boro" -> 2.2f;
            case "dragon_tatsumaki" -> 2.8f;
            case "magnet_bull" -> 2.0f;
            case "phoenix_resurrection" -> 2.8f;
            case "nika_red_hawk" -> 2.0f;
            case "nika_drum" -> 2.6f;
            default -> 1.35f;
        };

        switch (id) {
            case "nika_pistol", "nika_gatling", "nika_red_hawk", "nika_bajrang" -> {
                drift = look.scale(id.equals("nika_bajrang") ? 0.35 : 0.72);
                Vec3 impact = eye.add(look.scale(Math.min(ability.range(), 16.0)));
                if (id.equals("nika_bajrang")) {
                    spawnPos = impact.add(0, 6.5, 0);
                    drift = new Vec3(0, -0.32, 0);
                    level.playSound(null, BlockPos.containing(impact), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.4f, 0.55f);
                } else {
                    level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.1f, 0.8f);
                }
                int hits = id.equals("nika_gatling") ? 4 : 1;
                for (int h = 0; h < hits; h++) {
                    Vec3 center = eye.add(look.scale(3.0 + (h * 3.0) % Math.max(4.0, ability.range() * 0.7)));
                    damageInSphere(player, level, center, ability.radius(), damage, look.scale(id.equals("nika_red_hawk") ? 1.8 : 1.1), id.equals("nika_red_hawk"));
                }
                if (ability.terrainBreak()) {
                    carveCrater(level, BlockPos.containing(impact), ability.terrainRadius());
                }
                spawnBurst(level, impact, ability);
            }
            case "nika_rocket", "phoenix_bluebird", "dragon_ragnaraku" -> {
                double dashSpeed = id.equals("nika_rocket") ? 2.15 : (id.equals("phoenix_bluebird") ? 1.9 : 1.7);
                player.setDeltaMovement(look.scale(dashSpeed).add(0, 0.28, 0));
                player.hurtMarked = true;
                Vec3 targetPos = eye.add(look.scale(ability.range() * 0.55));
                damageInSphere(player, level, targetPos, ability.radius() + 1.5, damage, look.scale(1.4).add(0, 0.45, 0), id.equals("phoenix_bluebird"));
                if (ability.terrainBreak()) carveCrater(level, BlockPos.containing(targetPos), ability.terrainRadius());
                level.playSound(null, player.blockPosition(),
                        id.equals("dragon_ragnaraku") ? SoundEvents.LIGHTNING_BOLT_THUNDER : SoundEvents.TRIDENT_RIPTIDE_3,
                        SoundSource.PLAYERS, 1.2f, 1.0f);
                spawnBurst(level, targetPos, ability);
            }
            case "nika_drum" -> {
                player.heal(8.0f);
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 1));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1));
                damageInSphere(player, level, player.position().add(0, 1, 0), ability.radius(), damage, new Vec3(0, 0.65, 0), false);
                level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.6f, 1.1f);
                level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.0f, 0.9f);
                spawnBurst(level, player.position().add(0, 1, 0), ability);
            }
            case "dragon_boro", "magnet_damned_punk" -> {
                drift = look.scale(0.85);
                Vec3 end = traceBeam(player, level, eye, look, ability.range(), ability.radius(), damage, id.equals("dragon_boro"));
                if (ability.terrainBreak()) carveCrater(level, BlockPos.containing(end), ability.terrainRadius());
                level.playSound(null, player.blockPosition(),
                        id.equals("dragon_boro") ? SoundEvents.BLAZE_SHOOT : SoundEvents.BEACON_ACTIVATE,
                        SoundSource.PLAYERS, 1.5f, id.equals("dragon_boro") ? 0.6f : 1.5f);
                spawnBurst(level, end, ability);
            }
            case "dragon_kaifu" -> {
                for (int i = -1; i <= 1; i++) {
                    Vec3 rotated = rotateY(look, i * 0.22);
                    Vec3 slicePos = eye.add(rotated.scale(10.0));
                    damageInSphere(player, level, slicePos, ability.radius(), damage, rotated.scale(1.3), false);
                    spawnBurst(level, slicePos, ability);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.3f, 1.4f);
            }
            case "dragon_tatsumaki" -> {
                Vec3 center = eye.add(look.scale(8.5));
                spawnPos = center.subtract(0, 1.5, 0);
                drift = look.scale(0.18);
                List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, ability.radius() * 2, 12.0, ability.radius() * 2),
                        e -> e != player && e.isAlive());
                for (LivingEntity t : targets) {
                    Vec3 swirl = center.subtract(t.position()).normalize().scale(0.8).add(0, 1.05, 0);
                    t.setDeltaMovement(swirl);
                    t.hurt(player.damageSources().playerAttack(player), damage);
                    t.hurtMarked = true;
                }
                level.playSound(null, BlockPos.containing(center), SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, 1.4f, 0.7f);
                spawnBurst(level, center, ability);
            }
            case "dragon_clouds" -> {
                if (state.getActiveForm().canFly()) {
                    state.setFlightActive(true);
                    FormHandler.applyFormAttributes(player);
                }
                player.setDeltaMovement(player.getDeltaMovement().add(0, 0.85, 0));
                player.hurtMarked = true;
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160, 0));
                level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0f, 1.2f);
                spawnBurst(level, player.position(), ability);
            }
            case "dragon_kaen_daiko" -> {
                drift = look.scale(0.55);
                Vec3 target = eye.add(look.scale(14.0));
                damageInSphere(player, level, target, ability.radius(), damage, look.scale(2.0).add(0, 0.55, 0), true);
                if (ability.terrainBreak()) carveCrater(level, BlockPos.containing(target), ability.terrainRadius());
                level.playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.5f, 0.7f);
                spawnBurst(level, target, ability);
            }
            case "magnet_repel" -> {
                Vec3 origin = player.position().add(0, 1, 0);
                List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(origin, ability.radius() * 2, ability.radius() * 1.5, ability.radius() * 2),
                        e -> e != player && e.isAlive());
                for (LivingEntity t : targets) {
                    Vec3 push = t.position().subtract(origin).normalize().scale(2.1).add(0, 0.55, 0);
                    t.setDeltaMovement(push);
                    t.hurt(player.damageSources().playerAttack(player), damage);
                    t.hurtMarked = true;
                }
                level.playSound(null, player.blockPosition(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.PLAYERS, 1.3f, 1.4f);
                spawnBurst(level, origin, ability);
            }
            case "magnet_attract", "magnet_assign" -> {
                Vec3 anchor = eye.add(look.scale(id.equals("magnet_assign") ? 9.0 : 2.5));
                List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(anchor, ability.radius() * 2.2, 10.0, ability.radius() * 2.2),
                        e -> e != player && e.isAlive());
                for (LivingEntity t : targets) {
                    Vec3 pull = anchor.subtract(t.position()).normalize().scale(1.6).add(0, 0.25, 0);
                    t.setDeltaMovement(pull);
                    t.hurt(player.damageSources().playerAttack(player), damage);
                    t.hurtMarked = true;
                    if (id.equals("magnet_assign")) {
                        t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 3));
                        t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0));
                    }
                }
                level.playSound(null, BlockPos.containing(anchor), SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 1.2f, 1.35f);
                spawnBurst(level, anchor, ability);
            }
            case "magnet_gibson", "magnet_bull" -> {
                drift = look.scale(id.equals("magnet_bull") ? 0.72 : 0.25);
                Vec3 hitPos = eye.add(look.scale(id.equals("magnet_bull") ? 14.0 : 5.5));
                damageInSphere(player, level, hitPos, ability.radius(), damage, look.scale(1.7).add(0, 0.45, 0), false);
                if (ability.terrainBreak()) carveCrater(level, BlockPos.containing(hitPos), ability.terrainRadius());
                level.playSound(null, BlockPos.containing(hitPos), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.4f, 0.65f);
                spawnBurst(level, hitPos, ability);
            }
            case "phoenix_hooin", "phoenix_talons" -> {
                Vec3 center = eye.add(look.scale(id.equals("phoenix_talons") ? 6.0 : 2.5));
                damageInSphere(player, level, center, ability.radius(), damage, look.scale(1.2).add(0, 0.4, 0), true);
                level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.2f, 1.2f);
                spawnBurst(level, center, ability);
            }
            case "phoenix_thistle" -> {
                state.setShieldTicks(140);
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 140, 2));
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 240, 0));
                damageInSphere(player, level, player.position().add(0, 1, 0), ability.radius(), damage, new Vec3(0, 0.5, 0), false);
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.2f, 1.35f);
                spawnBurst(level, player.position().add(0, 1, 0), ability);
            }
            case "phoenix_regen" -> {
                player.heal(16.0f);
                player.removeAllEffects();
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 2));
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 240, 0));
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5f, 1.2f);
                spawnBurst(level, player.position().add(0, 1, 0), ability);
            }
            case "phoenix_resurrection" -> {
                player.heal(player.getMaxHealth());
                player.removeAllEffects();
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 240, 2));
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 240, 2));
                damageInSphere(player, level, player.position().add(0, 1, 0), ability.radius(), damage, new Vec3(0, 0.9, 0), true);
                level.playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.3f, 1.15f);
                spawnBurst(level, player.position().add(0, 1.5, 0), ability);
            }
            default -> spawnBurst(level, eye.add(look.scale(4.0)), ability);
        }

        AbilityVfxEntity vfx = ModEntities.ABILITY_VFX.get().create(level);
        if (vfx != null) {
            vfx.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
            vfx.setYRot(player.getYRot());
            vfx.setXRot(player.getXRot() * 0.4f);
            vfx.configure(ability.vfxEntityType(), ability.vfxDurationTicks(), scale, ability.primaryColor(), drift);
            level.addFreshEntity(vfx);
        }
    }

    private static void spawnBurst(ServerLevel level, Vec3 pos, AbilityDefinition ability) {
        ModNetwork.broadcastVfx(level, new VfxBurstPacket(
                pos.x, pos.y, pos.z,
                ability.primaryColor(), ability.secondaryColor(),
                Math.max(3.5f, ability.radius()),
                ability.vfxDurationTicks(),
                ability.id(),
                ability.callout()
        ));
    }

    private static Vec3 traceBeam(ServerPlayer player, ServerLevel level, Vec3 eye, Vec3 look, float range, float radius, float damage, boolean ignite) {
        Vec3 last = eye;
        int steps = Math.max(4, (int) (range / 2.2f));
        for (int i = 1; i <= steps; i++) {
            Vec3 p = eye.add(look.scale(i * 2.2));
            damageInSphere(player, level, p, radius, damage * 0.45f, look.scale(0.85), ignite);
            last = p;
            BlockPos bp = BlockPos.containing(p);
            if (!level.getBlockState(bp).isAir() && !level.getBlockState(bp).is(Blocks.WATER)) {
                break;
            }
        }
        damageInSphere(player, level, last, radius + 1.5, damage, look.scale(1.5).add(0, 0.35, 0), ignite);
        return last;
    }

    private static void damageInSphere(ServerPlayer player, ServerLevel level, Vec3 center, double radius, float damage, Vec3 knockback, boolean ignite) {
        if (damage <= 0) return;
        AABB box = AABB.ofSize(center, radius * 2.0, radius * 2.0, radius * 2.0);
        List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive());
        for (LivingEntity target : entities) {
            if (target.position().distanceToSqr(center) <= radius * radius * 1.15) {
                target.hurt(player.damageSources().playerAttack(player), damage);
                target.setDeltaMovement(target.getDeltaMovement().add(knockback));
                target.hurtMarked = true;
                if (ignite) target.setSecondsOnFire(5);
            }
        }
    }

    public static void carveCrater(ServerLevel level, BlockPos center, int radius) {
        if (radius <= 0 || !level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return;
        int r = Math.min(radius, 4);
        int rSq = r * r;
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dy * dy + dz * dz <= rSq) {
                        BlockPos pos = center.offset(dx, dy, dz);
                        BlockState state = level.getBlockState(pos);
                        if (!state.isAir() && state.getDestroySpeed(level, pos) >= 0 && !state.is(Blocks.OBSIDIAN) && !state.is(Blocks.BEDROCK)) {
                            level.destroyBlock(pos, false);
                        }
                    }
                }
            }
        }
    }

    private static Vec3 rotateY(Vec3 v, double angleRad) {
        double cos = Math.cos(angleRad);
        double sin = Math.sin(angleRad);
        return new Vec3(v.x * cos - v.z * sin, v.y, v.x * sin + v.z * cos);
    }
}
