package com.devilfruitsmod.system;

import com.devilfruitsmod.core.AbilityDef;
import com.devilfruitsmod.core.AbilityRegistry;
import com.devilfruitsmod.core.AbilitySlot;
import com.devilfruitsmod.core.CameraStyle;
import com.devilfruitsmod.core.ComboEngine;
import com.devilfruitsmod.core.GearForm;
import com.devilfruitsmod.core.PlayerFruitState;
import com.devilfruitsmod.core.VfxType;
import com.devilfruitsmod.network.ModNetwork;
import com.devilfruitsmod.network.S2CAttackCameraPacket;
import com.devilfruitsmod.network.S2CCutscenePacket;
import com.devilfruitsmod.network.S2CPlayAnimPacket;
import com.devilfruitsmod.network.S2CScreenShakePacket;
import com.devilfruitsmod.network.S2CSpawnVfxPacket;
import com.devilfruitsmod.network.S2CSyncStatePacket;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraft.world.phys.EntityHitResult;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class DevilFruitManager {
    private static final UUID SPEED_MOD_UUID = UUID.fromString("9b2f5a10-4c6e-4f21-8b71-3d2100000001");
    private static final UUID STEP_MOD_UUID = UUID.fromString("9b2f5a10-4c6e-4f21-8b71-3d2100000002");

    private static final Map<UUID, PlayerFruitState> STATES = new HashMap<>();
    private static final Map<UUID, Long> LAST_STEAM_TICK = new HashMap<>();

    public static PlayerFruitState getState(Player player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> {
            PlayerFruitState st = new PlayerFruitState();
            CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
            if (persisted.contains(PlayerFruitState.NBT_ROOT)) {
                st.load(persisted.getCompound(PlayerFruitState.NBT_ROOT));
            }
            return st;
        });
    }

    public static void persist(Player player, PlayerFruitState state) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persisted.put(PlayerFruitState.NBT_ROOT, state.save());
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    public static void grantFruit(Player player, boolean fromEating) {
        if (!(player.level() instanceof ServerLevel level)) return;
        PlayerFruitState st = getState(player);
        st.setHasFruit(true);
        st.setForm(GearForm.BASE);
        persist(player, st);
        applyFormAttributes(player, st);
        syncState(player, st);

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.CONDUIT_ACTIVATE, SoundSource.PLAYERS, 1.0f, 1.15f);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 0.85f, 1.35f);
        if (fromEating) {
            // Classic disgusting Devil Fruit taste followed by vitality!
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 45, 0, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 1, false, false));
            player.displayClientMessage(Component.literal("You ate the Gum-Gum Fruit! Press J to shift Gears, R/G/Z/C/X for attacks, Left Click for combos.")
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
        ModNetwork.sendNear(level, player.position(), 80, new S2CSpawnVfxPacket(
                VfxType.CLOUD_BURST.ordinal(), player.getId(),
                player.getX(), player.getY() + 1.0, player.getZ(),
                0, 1, 0, 1.8f, 18, 0xFFA569E8, 0xFFF5D8FF, 0
        ));
    }

    public static void removeFruit(Player player) {
        PlayerFruitState st = getState(player);
        st.setHasFruit(false);
        persist(player, st);
        applyFormAttributes(player, st);
        syncState(player, st);
    }

    public static void tryCycleTransform(Player player, boolean revertToBase) {
        PlayerFruitState st = getState(player);
        if (!st.hasFruit()) {
            player.displayClientMessage(Component.literal("Eat the Gum-Gum Fruit first.").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (st.isInCutscene()) return;
        GearForm target = revertToBase ? GearForm.BASE : st.getForm().next();
        if (target == st.getForm()) return;
        setForm(player, target, target != GearForm.BASE);
    }

    public static void setForm(Player player, GearForm target, boolean playCutscene) {
        if (!(player.level() instanceof ServerLevel level)) return;
        PlayerFruitState st = getState(player);
        if (!st.hasFruit()) st.setHasFruit(true);
        st.clearCooldowns();
        st.setComboStep(0);

        if (!playCutscene || target.getCutsceneTicks() <= 0) {
            st.setForm(target);
            persist(player, st);
            applyFormAttributes(player, st);
            syncState(player, st);
            broadcastAnim(level, player, target.getTransformAnim(), 2);
            if (target == GearForm.BASE) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.PUFFER_FISH_BLOW_OUT, SoundSource.PLAYERS, 0.9f, 1.15f);
            }
            return;
        }

        int dur = target.getCutsceneTicks();
        st.setCutsceneTicks(dur);
        st.setInvulnTicks(dur + 8);
        // Apply new form visuals cleanly at the climax pop (~60% into cutscene)
        int climaxTick = Math.max(8, (int) Math.round(dur * 0.60));
        broadcastAnim(level, player, target.getTransformAnim(), 3);
        if (player instanceof ServerPlayer sp) {
            ModNetwork.sendToPlayer(sp, new S2CCutscenePacket(target.getIndex(), dur, player.getYRot()));
        }

        // Clean, purposeful transformation choreography cues (zero messy particle spam!)
        scheduleTransformBeats(level, player, target, climaxTick);

        final UUID uid = player.getUUID();
        ScheduledTaskQueue.schedule(climaxTick, () -> {
            Player p = level.getServer().getPlayerList().getPlayer(uid);
            Player targetP = (p != null) ? p : (player.isAlive() ? player : null);
            if (targetP == null || !targetP.isAlive()) return;
            PlayerFruitState cur = getState(targetP);
            if (!cur.hasFruit()) return;
            cur.setForm(target);
            persist(targetP, cur);
            applyFormAttributes(targetP, cur);
            syncState(targetP, cur);
        });
    }

    private static void scheduleTransformBeats(ServerLevel level, Player player, GearForm form, int climaxTick) {
        switch (form) {
            case GEAR_2 -> {
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.1f, 1.25f);
                ScheduledTaskQueue.schedule(11, () -> {
                    if (!player.isAlive()) return;
                    level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.2f, 1.45f);
                    ModNetwork.sendNear(level, player.position(), 72, new S2CSpawnVfxPacket(
                            VfxType.SHOCK_RING.ordinal(), player.getId(),
                            player.getX(), player.getY() + 0.15, player.getZ(), 0, 1, 0,
                            2.4f, 10, 0xFFFF7A8A, 0xFFFFD6DC, 0));
                });
                ScheduledTaskQueue.schedule(climaxTick, () -> {
                    if (!player.isAlive()) return;
                    level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.9f, 1.35f);
                    ModNetwork.sendNear(level, player.position(), 72, new S2CSpawnVfxPacket(
                            VfxType.STEAM_PUFF.ordinal(), player.getId(),
                            player.getX(), player.getY() + 1.0, player.getZ(), 0, 1, 0,
                            1.8f, 22, 0xFFFFFFFF, 0xFFFFD0D8, 0));
                    shake(player, 1.6f, 8, 0, 0);
                });
            }
            case GEAR_3 -> {
                ScheduledTaskQueue.schedule(6, () -> {
                    if (player.isAlive()) {
                        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PUFFER_FISH_BLOW_UP, SoundSource.PLAYERS, 1.0f, 0.72f);
                    }
                });
                ScheduledTaskQueue.schedule(climaxTick, () -> {
                    if (!player.isAlive()) return;
                    level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.PLAYERS, 1.0f, 0.65f);
                    ModNetwork.sendNear(level, player.position(), 80, new S2CSpawnVfxPacket(
                            VfxType.SHOCK_RING.ordinal(), player.getId(),
                            player.getX(), player.getY() + 0.9, player.getZ(), 0, 1, 0,
                            3.6f, 14, 0xFF2B2027, 0xFFC82838, S2CSpawnVfxPacket.FLAG_HAKI));
                    shake(player, 2.2f, 10, 0, 0);
                });
            }
            case GEAR_4_BOUNCE -> {
                ScheduledTaskQueue.schedule(7, () -> {
                    if (player.isAlive()) {
                        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PUFFER_FISH_BLOW_UP, SoundSource.PLAYERS, 1.15f, 0.58f);
                    }
                });
                ScheduledTaskQueue.schedule(18, () -> {
                    if (player.isAlive()) {
                        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.2f, 0.85f);
                    }
                });
                ScheduledTaskQueue.schedule(climaxTick, () -> {
                    if (!player.isAlive()) return;
                    level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.75f, 0.80f);
                    level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 1.0f, 0.62f);
                    ModNetwork.sendNear(level, player.position(), 96, new S2CSpawnVfxPacket(
                            VfxType.CLOUD_BURST.ordinal(), player.getId(),
                            player.getX(), player.getY() + 1.1, player.getZ(), 0, 1, 0,
                            3.8f, 20, 0xFFFFFFFF, 0xFFD92638, 0));
                    shake(player, 3.2f, 12, 2, 0xFF140D12);
                });
            }
            case GEAR_4_SNAKE -> {
                ScheduledTaskQueue.schedule(7, () -> {
                    if (player.isAlive()) {
                        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.9f, 1.55f);
                    }
                });
                ScheduledTaskQueue.schedule(climaxTick, () -> {
                    if (!player.isAlive()) return;
                    level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 1.1f, 0.82f);
                    level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.55f, 1.35f);
                    ModNetwork.sendNear(level, player.position(), 96, new S2CSpawnVfxPacket(
                            VfxType.SHOCK_RING.ordinal(), player.getId(),
                            player.getX(), player.getY() + 0.9, player.getZ(), 0, 1, 0,
                            4.2f, 14, 0xFFD42048, 0xFF18111A, 0));
                    shake(player, 2.6f, 10, 2, 0xFF190C14);
                });
            }
            case GEAR_5 -> {
                // Iconic Drums of Liberation rhythm! (doom dut da da!)
                int[] drumTicks = {8, 13, 16, 20, 25, 28};
                float[] drumPitches = {0.72f, 1.08f, 0.92f, 0.72f, 1.12f, 0.96f};
                for (int i = 0; i < drumTicks.length; i++) {
                    final float pitch = drumPitches[i];
                    final boolean big = (i == 0 || i == 3);
                    ScheduledTaskQueue.schedule(drumTicks[i], () -> {
                        if (!player.isAlive()) return;
                        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                                SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, big ? 1.4f : 1.0f, pitch);
                        if (big) {
                            ModNetwork.sendNear(level, player.position(), 96, new S2CSpawnVfxPacket(
                                    VfxType.SHOCK_RING.ordinal(), player.getId(),
                                    player.getX(), player.getY() + 0.25, player.getZ(), 0, 1, 0,
                                    3.2f, 14, 0xFFFFFFFF, 0xFFF7D674, S2CSpawnVfxPacket.FLAG_NIKA));
                        }
                    });
                }
                ScheduledTaskQueue.schedule(climaxTick, () -> {
                    if (!player.isAlive()) return;
                    level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.85f, 1.18f);
                    level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.85f, 1.35f);
                    // One clean dramatic awakening lightning pillar behind the player (no cluttered particle soup)
                    Vec3 back = player.getLookAngle().multiply(-1, 0, -1).normalize().scale(2.4);
                    Vec3 boltBase = player.position().add(back);
                    ModNetwork.sendNear(level, player.position(), 112, new S2CSpawnVfxPacket(
                            VfxType.LIGHTNING_STRIKE.ordinal(), player.getId(),
                            boltBase.x, boltBase.y + 18.0, boltBase.z,
                            boltBase.x, boltBase.y, boltBase.z,
                            1.15f, 14, 0xFFFFFFFF, 0xFFF7D36A, S2CSpawnVfxPacket.FLAG_NIKA));
                    ModNetwork.sendNear(level, player.position(), 112, new S2CSpawnVfxPacket(
                            VfxType.CLOUD_BURST.ordinal(), player.getId(),
                            player.getX(), player.getY() + 1.1, player.getZ(), 0, 1, 0,
                            5.0f, 24, 0xFFFFFFFF, 0xFFFFF4D1, S2CSpawnVfxPacket.FLAG_NIKA));
                    player.setDeltaMovement(player.getDeltaMovement().add(0, 0.42, 0));
                    player.hurtMarked = true;
                    shake(player, 3.8f, 14, 2, 0xFFFFFFFF);
                });
            }
            default -> {}
        }
    }

    public static boolean tryUseAbility(Player player, AbilitySlot slot, boolean sneaking) {
        if (!(player.level() instanceof ServerLevel level)) return false;
        PlayerFruitState st = getState(player);
        if (!st.hasFruit() || st.isInCutscene()) return false;
        AbilityDef def = AbilityRegistry.resolve(st.getForm(), slot, sneaking);
        if (def == null) return false;
        if (st.isOnCooldown(def.id())) return false;

        st.setCooldown(def.id(), def.cooldownTicks());
        broadcastAnim(level, player, def.animName(), 2);
        if (def.cameraStyle() != CameraStyle.NONE && player instanceof ServerPlayer sp) {
            ModNetwork.sendToPlayer(sp, new S2CAttackCameraPacket(
                    def.cameraStyle().ordinal(), def.cameraStyle().getDurationTicks(), player.getYRot(), player.getXRot()));
        }
        AbilityExecutor.execute(level, player, st, def);
        syncState(player, st);
        return true;
    }

    public static boolean tryComboAttack(Player player) {
        if (!(player.level() instanceof ServerLevel level)) return false;
        PlayerFruitState st = getState(player);
        if (!st.hasFruit() || st.isInCutscene()) return false;
        long now = level.getGameTime();
        if (!ComboEngine.canSwing(now, st.getLastComboTick())) return false;

        int step = ComboEngine.nextStep(now, st.getLastComboTick(), st.getComboStep());
        st.setComboStep(step);
        st.setLastComboTick(now);

        ComboEngine.ComboHit hit = ComboEngine.getHit(st.getForm(), step);
        broadcastAnim(level, player, hit.animName(), 1);

        // Subtle forward combat momentum so combos feel free and kinetic
        Vec3 look = player.getLookAngle().normalize();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        if (flat.lengthSqr() > 0.001) {
            double lunge = hit.isFinisher() ? 0.34 : 0.18;
            if (st.getForm() == GearForm.GEAR_2 || st.getForm() == GearForm.GEAR_4_SNAKE) lunge *= 1.35;
            Vec3 vel = player.getDeltaMovement();
            player.setDeltaMovement(vel.x * 0.55 + flat.normalize().x * lunge, vel.y, vel.z * 0.55 + flat.normalize().z * lunge);
            player.hurtMarked = true;
        }

        double gigantMult = st.isGigant() ? 1.55 : 1.0;
        double reach = hit.reach() * gigantMult;
        Vec3 eye = player.getEyePosition().add(0, -0.18, 0);
        Vec3 tip = eye.add(look.scale(reach));

        int flags = hit.rightSide() ? S2CSpawnVfxPacket.FLAG_RIGHT_HAND : S2CSpawnVfxPacket.FLAG_LEFT_HAND;
        if (hit.isKick()) flags |= S2CSpawnVfxPacket.FLAG_KICK;
        if (st.getForm().isHakiForm() && st.getForm() != GearForm.GEAR_5) flags |= S2CSpawnVfxPacket.FLAG_HAKI;
        if (st.getForm() == GearForm.GEAR_5) flags |= S2CSpawnVfxPacket.FLAG_NIKA;
        int colA = st.getForm().getPrimaryColor();
        int colB = st.getForm().getSecondaryColor();
        float fistScale = switch (st.getForm()) {
            case GEAR_3 -> hit.isFinisher() ? 1.45f : 1.10f;
            case GEAR_4_BOUNCE -> hit.isFinisher() ? 1.25f : 0.92f;
            case GEAR_5 -> hit.isFinisher() ? 1.30f : 0.85f;
            default -> hit.isFinisher() ? 0.62f : 0.44f;
        };
        if (st.isGigant()) fistScale *= 1.45f;

        ModNetwork.sendNear(level, eye, 72, new S2CSpawnVfxPacket(
                VfxType.COMBO_SLASH_FIST.ordinal(), player.getId(),
                eye.x, eye.y, eye.z, tip.x, tip.y, tip.z,
                fistScale, hit.isFinisher() ? 8 : 6, colA, colB, flags));

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                hit.isFinisher() ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, hit.isFinisher() ? 0.95f : 0.65f,
                st.getForm() == GearForm.GEAR_2 || st.getForm() == GearForm.GEAR_4_SNAKE ? 1.35f : 0.95f + step * 0.08f);

        // Generous smooth capsule hit along extended rubber strike
        AABB box = new AABB(eye, tip).inflate(hit.arcRadius() * gigantMult);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != player && e.isAlive() && !e.isSpectator());
        boolean hitAny = false;
        DamageSource src = level.damageSources().playerAttack(player);
        for (LivingEntity e : targets) {
            Vec3 toE = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(eye);
            double proj = toE.dot(look);
            if (proj < -0.5 || proj > reach + hit.arcRadius()) continue;
            Vec3 closest = eye.add(look.scale(Math.max(0, Math.min(reach, proj))));
            if (closest.distanceToSqr(e.position().add(0, e.getBbHeight() * 0.5, 0)) > (hit.arcRadius() * gigantMult + e.getBbWidth()) * (hit.arcRadius() * gigantMult + e.getBbWidth())) {
                continue;
            }
            e.invulnerableTime = 0; // Crisp combo chain responsiveness!
            e.hurt(src, (float) (hit.damage() * (st.isGigant() ? 1.35 : 1.0)));
            Vec3 kbDir = new Vec3(look.x, 0.22 + (hit.isFinisher() ? 0.28 : 0.0), look.z).normalize();
            e.setDeltaMovement(e.getDeltaMovement().add(kbDir.scale(hit.knockback())));
            e.hurtMarked = true;
            hitAny = true;
            ModNetwork.sendNear(level, e.position(), 64, new S2CSpawnVfxPacket(
                    VfxType.SHOCK_RING.ordinal(), player.getId(),
                    e.getX(), e.getY() + e.getBbHeight() * 0.5, e.getZ(),
                    look.x, look.y, look.z,
                    hit.isFinisher() ? 1.9f : 1.1f, 7, colA, colB, flags));
        }
        if (hitAny) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    hit.isFinisher() ? SoundEvents.PLAYER_ATTACK_KNOCKBACK : SoundEvents.PLAYER_ATTACK_CRIT,
                    SoundSource.PLAYERS, 0.85f, hit.isFinisher() ? 0.85f : 1.15f);
            shake(player, hit.isFinisher() ? 2.2f : 0.8f, hit.isFinisher() ? 7 : 4, 0, 0);
        }
        syncState(player, st);
        return true;
    }

    public static void trySkyBounce(Player player) {
        if (!(player.level() instanceof ServerLevel level)) return;
        PlayerFruitState st = getState(player);
        if (!st.hasFruit() || st.isInCutscene() || player.onGround()) return;
        int max = st.getForm().getMaxAirBounces();
        if (st.getAirBouncesUsed() >= max) return;

        st.setAirBouncesUsed(st.getAirBouncesUsed() + 1);
        Vec3 look = player.getLookAngle();
        double up = (st.getForm() == GearForm.GEAR_5 || st.getForm() == GearForm.GEAR_4_BOUNCE) ? 0.78 : 0.64;
        double fwd = (st.getForm() == GearForm.GEAR_4_SNAKE || st.getForm() == GearForm.GEAR_2) ? 0.68 : 0.48;
        player.setDeltaMovement(look.x * fwd, up, look.z * fwd);
        player.hurtMarked = true;
        player.resetFallDistance();

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                st.getForm() == GearForm.GEAR_4_BOUNCE ? SoundEvents.SLIME_JUMP : SoundEvents.PHANTOM_FLAP,
                SoundSource.PLAYERS, 0.8f, st.getForm() == GearForm.GEAR_5 ? 1.35f : 0.9f);
        ModNetwork.sendNear(level, player.position(), 72, new S2CSpawnVfxPacket(
                VfxType.SHOCK_RING.ordinal(), player.getId(),
                player.getX(), player.getY() + 0.08, player.getZ(),
                0, 1, 0, 1.9f, 9, 0xFFFFFFFF, st.getForm().getPrimaryColor(),
                st.getForm() == GearForm.GEAR_5 ? S2CSpawnVfxPacket.FLAG_NIKA : 0));
    }

    public static void tickServer(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            tickPlayer(player);
        }
    }

    public static void tickPlayer(Player player) {
        if (!(player.level() instanceof ServerLevel level)) return;
        PlayerFruitState st = STATES.get(player.getUUID());
        if (st == null || !st.hasFruit()) return;

        boolean gigantExpired = st.tickDown();
        if (gigantExpired) {
            applyFormAttributes(player, st);
            syncState(player, st);
        }

        if (player.onGround()) {
            st.setAirBouncesUsed(0);
            if (st.wasAirborneGigant() && st.isGigant() && player.fallDistance > 2.6f) {
                // Satisfying heavy Gigant landing stomp!
                TerrainBreaker.carveCrater(level, player.position(), 2.6f, false, 8);
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.IRON_GOLEM_DAMAGE, SoundSource.PLAYERS, 1.1f, 0.55f);
                ModNetwork.sendNear(level, player.position(), 88, new S2CSpawnVfxPacket(
                        VfxType.SHOCK_RING.ordinal(), player.getId(),
                        player.getX(), player.getY() + 0.12, player.getZ(), 0, 1, 0,
                        4.8f, 14, 0xFFFFFFFF, 0xFFF5D882, S2CSpawnVfxPacket.FLAG_NIKA));
                shake(player, 2.8f, 10, 0, 0);
            }
            st.setWasAirborneGigant(false);
        } else if (st.isGigant()) {
            st.setWasAirborneGigant(true);
        }

        // Rocket / Dawn Rocket flying collision damage
        if (st.getRocketTicks() > 0) {
            List<LivingEntity> hit = level.getEntitiesOfClass(LivingEntity.class,
                    player.getBoundingBox().inflate(st.isGigant() ? 2.4 : 1.5),
                    e -> e != player && e.isAlive() && !e.isSpectator());
            for (LivingEntity e : hit) {
                e.hurt(level.damageSources().playerAttack(player), st.getRocketDamage());
                e.setDeltaMovement(player.getDeltaMovement().scale(0.85).add(0, 0.45, 0));
                e.hurtMarked = true;
            }
        }

        // Subtle clean ambient steam ribbon in Gear 2 (very restrained — 1 every 16 ticks, NOT clutter!)
        long now = level.getGameTime();
        if (st.getForm() == GearForm.GEAR_2 && now - LAST_STEAM_TICK.getOrDefault(player.getUUID(), 0L) >= 16) {
            LAST_STEAM_TICK.put(player.getUUID(), now);
            ModNetwork.sendNear(level, player.position(), 56, new S2CSpawnVfxPacket(
                    VfxType.STEAM_PUFF.ordinal(), player.getId(),
                    player.getX(), player.getY() + 1.25, player.getZ(), 0, 1, 0,
                    0.95f, 18, 0xFFFFFFFF, 0xFFFFD8DF, 0));
        }

        // Gentle form buffs refreshed cleanly every second (no noisy swirling vanilla particles)
        if (now % 20 == 0 && st.getForm() != GearForm.BASE) {
            int res = st.getForm().getResistanceAmp();
            if (res > 0) {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 35, res - 1, true, false, false));
            }
            if (st.getForm() == GearForm.GEAR_4_BOUNCE || st.getForm() == GearForm.GEAR_5 || st.isGigant()) {
                player.addEffect(new MobEffectInstance(MobEffects.JUMP, 35, st.isGigant() ? 3 : 2, true, false, false));
            } else if (st.getForm() == GearForm.GEAR_2 || st.getForm() == GearForm.GEAR_4_SNAKE) {
                player.addEffect(new MobEffectInstance(MobEffects.JUMP, 35, 1, true, false, false));
            }
        }

        // Classic subtle Devil Fruit water heaviness (not punishing in Gear 5)
        if (player.isInWater() && !player.isCreative() && st.getForm() != GearForm.GEAR_5) {
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x * 0.88, Math.min(v.y, -0.045), v.z * 0.88);
        }

        // Gentle cutscene hover drag so player stays framed cleanly
        if (st.isInCutscene()) {
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x * 0.55, Math.max(v.y * 0.5, -0.04), v.z * 0.55);
            player.resetFallDistance();
        }
    }

    public static void applyFormAttributes(Player player, PlayerFruitState st) {
        AttributeInstance spd = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (spd != null) {
            spd.removeModifier(SPEED_MOD_UUID);
            if (st.hasFruit() && st.getForm().getSpeedBonus() > 0.001) {
                spd.addTransientModifier(new AttributeModifier(SPEED_MOD_UUID, "devilfruit_gear_speed",
                        st.getForm().getSpeedBonus(), AttributeModifier.Operation.MULTIPLY_TOTAL));
            }
        }
        AttributeInstance step = player.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get());
        if (step != null) {
            step.removeModifier(STEP_MOD_UUID);
            double bonus = st.isGigant() ? 1.5 : (st.getForm() == GearForm.GEAR_4_BOUNCE || st.getForm() == GearForm.GEAR_5 ? 0.65 : 0.0);
            if (st.hasFruit() && bonus > 0) {
                step.addTransientModifier(new AttributeModifier(STEP_MOD_UUID, "devilfruit_step",
                        bonus, AttributeModifier.Operation.ADDITION));
            }
        }
    }

    public static void syncState(Player player, PlayerFruitState st) {
        if (!(player.level() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        int comboCd = (int) Math.max(0, ComboEngine.COMBO_COOLDOWN_TICKS - (now - st.getLastComboTick()));
        S2CSyncStatePacket selfPkt = new S2CSyncStatePacket(
                player.getId(), st.hasFruit(), st.getForm().getIndex(), st.getGigantTicks(),
                st.getComboStep(), comboCd, new HashMap<>(st.getCooldownsView()));
        if (player instanceof ServerPlayer sp) {
            ModNetwork.sendToPlayer(sp, selfPkt);
        }
        S2CSyncStatePacket otherPkt = new S2CSyncStatePacket(
                player.getId(), st.hasFruit(), st.getForm().getIndex(), st.getGigantTicks(),
                0, 0, Collections.emptyMap());
        for (ServerPlayer viewer : level.players()) {
            if (viewer != player) {
                ModNetwork.sendToPlayer(viewer, otherPkt);
            }
        }
    }

    public static void broadcastAnim(ServerLevel level, Player player, String animName, int fadeTicks) {
        ModNetwork.sendNear(level, player.position(), 96, new S2CPlayAnimPacket(player.getId(), animName, fadeTicks));
    }

    public static void shake(Player player, float intensity, int ticks, int flashTicks, int flashColor) {
        if (player instanceof ServerPlayer sp) {
            ModNetwork.sendToPlayer(sp, new S2CScreenShakePacket(intensity, ticks, flashTicks, flashColor));
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        Player p = event.getEntity();
        PlayerFruitState st = getState(p);
        applyFormAttributes(p, st);
        syncState(p, st);
        if (p instanceof ServerPlayer sp && p.level() instanceof ServerLevel level) {
            for (ServerPlayer other : level.players()) {
                if (other != sp) {
                    PlayerFruitState ost = getState(other);
                    ModNetwork.sendToPlayer(sp, new S2CSyncStatePacket(
                            other.getId(), ost.hasFruit(), ost.getForm().getIndex(), ost.getGigantTicks(),
                            0, 0, Collections.emptyMap()));
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Player p = event.getEntity();
        PlayerFruitState st = STATES.remove(p.getUUID());
        LAST_STEAM_TICK.remove(p.getUUID());
        if (st != null) {
            persist(p, st);
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        Player oldP = event.getOriginal();
        Player newP = event.getEntity();
        PlayerFruitState oldSt = getState(oldP);
        PlayerFruitState newSt = getState(newP);
        newSt.copyFrom(oldSt);
        persist(newP, newSt);
        applyFormAttributes(newP, newSt);
        if (newP instanceof ServerPlayer sp) {
            ScheduledTaskQueue.schedule(2, () -> syncState(sp, getState(sp)));
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        Player p = event.getEntity();
        PlayerFruitState st = getState(p);
        applyFormAttributes(p, st);
        syncState(p, st);
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof Player target && event.getEntity() instanceof ServerPlayer viewer) {
            PlayerFruitState st = getState(target);
            ModNetwork.sendToPlayer(viewer, new S2CSyncStatePacket(
                    target.getId(), st.hasFruit(), st.getForm().getIndex(), st.getGigantTicks(),
                    0, 0, Collections.emptyMap()));
        }
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player p && !p.level().isClientSide && getState(p).hasFruit()) {
            // Rubber body: zero fall damage!
            event.setDamageMultiplier(0.0f);
            event.setCanceled(true);
            // Subtle joyful rubber bounce on big drops in Gear 4/5
            PlayerFruitState st = getState(p);
            if (event.getDistance() > 5.0f && !p.isShiftKeyDown()
                    && (st.getForm() == GearForm.GEAR_4_BOUNCE || st.getForm() == GearForm.GEAR_5)) {
                double bounce = Math.min(0.82, event.getDistance() * 0.048);
                p.setDeltaMovement(p.getDeltaMovement().x, bounce, p.getDeltaMovement().z);
                p.hurtMarked = true;
                if (p.level() instanceof ServerLevel sl) {
                    sl.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 0.7f, 1.1f);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof Player p && !p.level().isClientSide && getState(p).getInvulnTicks() > 0) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        if (event.getRayTraceResult() instanceof EntityHitResult ehr
                && ehr.getEntity() instanceof Player p
                && !p.level().isClientSide
                && event.getProjectile() instanceof AbstractArrow arrow
                && getState(p).hasFruit()) {
            // Classic Luffy rubber arrow bounce-back!
            event.setCanceled(true);
            Vec3 rev = arrow.getDeltaMovement().scale(-0.85).add(0, 0.22, 0);
            arrow.setDeltaMovement(rev);
            arrow.setOwner(p);
            if (p.level() instanceof ServerLevel sl) {
                sl.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 0.7f, 1.45f);
                ModNetwork.sendNear(sl, arrow.position(), 48, new S2CSpawnVfxPacket(
                        VfxType.SHOCK_RING.ordinal(), p.getId(),
                        arrow.getX(), arrow.getY(), arrow.getZ(),
                        rev.x, rev.y, rev.z, 0.85f, 6, 0xFFFFFFFF, 0xFFF2D0B6, 0));
            }
        }
    }

    @SubscribeEvent
    public static void onLivingJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof Player p && !p.level().isClientSide) {
            PlayerFruitState st = getState(p);
            if (st.hasFruit() && st.getForm() == GearForm.GEAR_5 && p.isSprinting()) {
                p.setDeltaMovement(p.getDeltaMovement().add(0, 0.14, 0));
            }
        }
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        Player p = event.getEntity();
        if (p.level().isClientSide) return;
        if (p.getMainHandItem().isEmpty() && getState(p).hasFruit()) {
            event.setCanceled(true);
            tryComboAttack(p);
        }
    }

    private DevilFruitManager() {}
}
