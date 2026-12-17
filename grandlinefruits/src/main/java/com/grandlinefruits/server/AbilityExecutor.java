package com.grandlinefruits.server;

import com.grandlinefruits.ability.AbilitySlot;
import com.grandlinefruits.ability.AttackStyle;
import com.grandlinefruits.ability.ComboDefinition;
import com.grandlinefruits.ability.DevilFruitAbility;
import com.grandlinefruits.ability.GearForm;
import com.grandlinefruits.capability.DevilFruitProvider;
import com.grandlinefruits.entity.RubberAttackEntity;
import com.grandlinefruits.network.NetworkHandler;
import com.grandlinefruits.network.PlayPlayerAnimPacket;
import com.grandlinefruits.network.SyncDevilFruitPacket;
import com.grandlinefruits.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public final class AbilityExecutor {
    private static final UUID GEAR_SPEED_UUID = UUID.fromString("3e7f3a11-7d5b-4a8e-9b10-12a4f5001122");
    private static final UUID GEAR_ARMOR_UUID = UUID.fromString("4a8f1b22-6c4e-4d9f-a211-23b5e6112233");

    private AbilityExecutor() {}

    public static void transformGear(ServerPlayer player, boolean resetToBase) {
        player.getCapability(DevilFruitProvider.DEVIL_FRUIT_CAP).ifPresent(data -> {
            if (!data.hasGumGumFruit()) {
                player.displayClientMessage(Component.translatable("message.grandlinefruits.no_fruit"), true);
                return;
            }
            GearForm next = resetToBase ? GearForm.NO_GEAR : data.getCurrentForm().next();
            data.setCurrentForm(next);
            data.setComboStep(0);
            data.setCutsceneTicks(next.getCutsceneTicks());
            applyGearAttributes(player, next);

            ServerLevel level = player.serverLevel();
            level.playSound(null, player.blockPosition(),
                    ModSounds.byName(next.getTransformSound()), SoundSource.PLAYERS, 1.15f, 1.0f);

            NetworkHandler.sendToPlayer(player, new SyncDevilFruitPacket(
                    data.saveNbt(), next.getTransformAnim(), next.getId(), "NONE"));
            NetworkHandler.sendToTrackingAndSelf(player,
                    new PlayPlayerAnimPacket(player.getUUID(), next.getTransformAnim(), next.getId()));
        });
    }

    public static void executeAbility(ServerPlayer player, AbilitySlot slot, boolean shiftHeld) {
        player.getCapability(DevilFruitProvider.DEVIL_FRUIT_CAP).ifPresent(data -> {
            if (!data.hasGumGumFruit()) {
                player.displayClientMessage(Component.translatable("message.grandlinefruits.no_fruit"), true);
                return;
            }
            DevilFruitAbility ability = DevilFruitAbility.resolve(data.getCurrentForm(), slot, shiftHeld);
            if (ability == null) return;

            long now = System.currentTimeMillis();
            if (data.isOnCooldown(ability, now)) return;

            data.triggerCooldown(ability, now);
            ServerLevel level = player.serverLevel();
            Vec3 rawLook = player.getLookAngle();
            Vec3 look = rawLook.lengthSqr() > 1.0E-5 ? rawLook.normalize() : new Vec3(0, 0, 1);

            // Movement impulses for Rocket / Whip / Gigant / Bajrang
            if (ability.getStyle() == AttackStyle.ROCKET) {
                double speed = ability.getForm() == GearForm.GEAR_5 ? 2.15 : (ability.getForm() == GearForm.GEAR_2 ? 1.85 : 1.45);
                player.setDeltaMovement(look.x * speed, Math.max(0.35, look.y * speed + 0.25), look.z * speed);
                player.hurtMarked = true;
                player.fallDistance = 0f;
            } else if (ability.getStyle() == AttackStyle.BAJRANG) {
                player.setDeltaMovement(0, 0.72, 0);
                player.hurtMarked = true;
                player.fallDistance = 0f;
            } else if (ability.getStyle() == AttackStyle.GIGANT) {
                data.setGigantTicks(80);
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 2, false, false));
            }

            // Spawn sculpted non-blocky RubberAttackEntity (multi-fist volley for Gatling!)
            if (ability.getStyle() == AttackStyle.GATLING) {
                int count = ability.getForm() == GearForm.GEAR_4_SNAKE ? 7 : 6;
                for (int i = 0; i < count; i++) {
                    float side = ((i % 2 == 0) ? -1f : 1f) * (0.4f + (i / 2) * 0.35f);
                    Vec3 spread = look.add(
                            (level.random.nextDouble() - 0.5) * 0.26,
                            (level.random.nextDouble() - 0.5) * 0.20,
                            (level.random.nextDouble() - 0.5) * 0.26);
                    Vec3 normSpread = spread.lengthSqr() > 1.0E-5 ? spread.normalize() : look;
                    level.addFreshEntity(RubberAttackEntity.fromAbility(level, player, ability, normSpread, side, 8 + i * 2, i == 0));
                }
            } else if (ability.getStyle() == AttackStyle.BAZOOKA) {
                level.addFreshEntity(RubberAttackEntity.fromAbility(level, player, ability, look, -0.75f, 14, true));
                level.addFreshEntity(RubberAttackEntity.fromAbility(level, player, ability, look, 0.75f, 14, false));
            } else {
                int ticks = switch (ability.getStyle()) {
                    case BAJRANG -> 26;
                    case OVERHEAD_SLAM, GIGANT -> 18;
                    case CULVERIN -> 16;
                    default -> 12;
                };
                level.addFreshEntity(RubberAttackEntity.fromAbility(level, player, ability, look, 0.65f, ticks, true));
            }

            level.playSound(null, player.blockPosition(),
                    ModSounds.byName(ability.getSoundId()), SoundSource.PLAYERS, 1.1f,
                    0.94f + level.random.nextFloat() * 0.14f);

            NetworkHandler.sendToPlayer(player, new SyncDevilFruitPacket(
                    data.saveNbt(), ability.getAnimName(), "", ability.getCameraProfile().name()));
            NetworkHandler.sendToTrackingAndSelf(player,
                    new PlayPlayerAnimPacket(player.getUUID(), ability.getAnimName(), data.getCurrentForm().getId()));
        });
    }

    public static void executeCombo(ServerPlayer player) {
        player.getCapability(DevilFruitProvider.DEVIL_FRUIT_CAP).ifPresent(data -> {
            if (!data.hasGumGumFruit()) return;
            long now = System.currentTimeMillis();
            if (!data.canTriggerCombo(now)) return;

            ComboDefinition combo = data.advanceCombo(now);
            ServerLevel level = player.serverLevel();
            Vec3 rawLook = player.getLookAngle();
            Vec3 look = rawLook.lengthSqr() > 1.0E-5 ? rawLook.normalize() : new Vec3(0, 0, 1);

            float lunge = combo.getLungeSpeed();
            if (lunge > 0.0f) {
                player.push(look.x * lunge * 0.45, combo.getStep() == 3 ? 0.18 : 0.04, look.z * lunge * 0.45);
                player.hurtMarked = true;
            }

            float side = (combo.getStep() % 2 == 0) ? 0.65f : -0.65f;
            level.addFreshEntity(RubberAttackEntity.fromCombo(level, player, combo, look, side));
            level.playSound(null, player.blockPosition(),
                    combo.hasHaki() ? ModSounds.HAKI_CLASH.get() : ModSounds.RUBBER_SNAP.get(),
                    SoundSource.PLAYERS, 0.85f, 1.05f + combo.getStep() * 0.08f);

            NetworkHandler.sendToPlayer(player, new SyncDevilFruitPacket(
                    data.saveNbt(), combo.getAnimName(), "", "NONE"));
            NetworkHandler.sendToTrackingAndSelf(player,
                    new PlayPlayerAnimPacket(player.getUUID(), combo.getAnimName(), data.getCurrentForm().getId()));
        });
    }

    public static void applyGearAttributes(ServerPlayer player, GearForm form) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(GEAR_SPEED_UUID);
            if (form.getSpeedBonus() > 0f) {
                speed.addTransientModifier(new AttributeModifier(GEAR_SPEED_UUID, "GrandLineGearSpeed",
                        form.getSpeedBonus(), AttributeModifier.Operation.MULTIPLY_TOTAL));
            }
        }
        AttributeInstance armor = player.getAttribute(Attributes.ARMOR);
        if (armor != null) {
            armor.removeModifier(GEAR_ARMOR_UUID);
            if (form.getHakiArmor() > 0) {
                armor.addTransientModifier(new AttributeModifier(GEAR_ARMOR_UUID, "GrandLineGearHaki",
                        form.getHakiArmor(), AttributeModifier.Operation.ADDITION));
            }
        }
    }
}
