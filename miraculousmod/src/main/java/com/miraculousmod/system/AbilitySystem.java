package com.miraculousmod.system;

import com.miraculousmod.core.DragonStance;
import com.miraculousmod.core.MiraculousType;
import com.miraculousmod.core.PlayerMiraculousState;
import com.miraculousmod.core.VfxType;
import com.miraculousmod.entity.AkumaEntity;
import com.miraculousmod.entity.FeatherProjectileEntity;
import com.miraculousmod.entity.MirageDecoyEntity;
import com.miraculousmod.entity.SentimonsterEntity;
import com.miraculousmod.entity.ThrownShieldEntity;
import com.miraculousmod.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Canon-accurate R / Z / G abilities for all 8 Miraculouses, with snappy cooldowns
 * and zero continuous velocity-stomping (continuous traversal runs on the client).
 */
public final class AbilitySystem {

    public static boolean triggerAbility(ServerPlayer sp, int slot) {
        if (!(sp.level() instanceof ServerLevel sl)) return false;
        PlayerMiraculousState st = MiraculousManager.get(sp);
        MiraculousType type = st.getActiveType();
        if (type == null || st.isInCutscene()) return false;

        // Allow toggling off Ryuko's elemental form early without cooldown penalty
        if (slot == 0 && type == MiraculousType.DRAGON && (st.getWindFormTicks() > 0 || st.getWaterFormTicks() > 0)) {
            st.setWindFormTicks(0);
            st.setWaterFormTicks(0);
            ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 1.0, 0),
                Vec3.ZERO, 2.8f, st.getDragonStance().getPrimaryColor(), 0xFFFFFF, 10);
            ModNetwork.syncState(sp, st);
            return true;
        }

        // Allow firing armed G follow-ups (Miraculous Ladybug!, Cataclysm Surge, Venom Lunge) even during G cooldown
        boolean armedFollowUp = slot == 2 && (
            (type == MiraculousType.LADYBUG && st.getLuckyCharmArmedTicks() > 0) ||
            (type == MiraculousType.CAT && st.getCataclysmArmedTicks() > 0) ||
            (type == MiraculousType.BEE && st.getVenomArmedTicks() > 0)
        );
        // Allow Mayura sneak+G to dismiss her Sentimonster and refund cooldown anytime
        boolean mayuraDismiss = slot == 2 && type == MiraculousType.PEACOCK && sp.isCrouching();

        if (!armedFollowUp && !mayuraDismiss && !st.getCooldowns().isReady(slot)) {
            sl.playSound(null, sp.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.35f, 0.65f);
            return false;
        }

        char keyChar = slot == 0 ? 'r' : (slot == 1 ? 'z' : 'g');
        st.setActiveWeaponAnimTicks(slot == 2 ? 26 : 16);
        st.getCombo().weaveSkill(slot == 2);
        ModNetwork.broadcastAnim(sp, type.getAbilityAnim(keyChar), true, 1);

        boolean setCooldown = !armedFollowUp && !mayuraDismiss;
        switch (type) {
            case LADYBUG -> {
                if (slot == 0) ladybugYoYoYank(sp, sl, st);
                else if (slot == 1) ladybugShieldPurify(sp, sl, st);
                else if (armedFollowUp) miraculousLadybugWave(sp, sl, st);
                else ladybugLuckyCharm(sp, sl, st);
            }
            case CAT -> {
                if (slot == 0) catBatonVault(sp, sl, st);
                else if (slot == 1) catBatonSpin(sp, sl, st);
                else if (armedFollowUp) cataclysmSurge(sp, sl, st);
                else catArmCataclysm(sp, sl, st);
            }
            case FOX -> {
                if (slot == 0) foxLeapDecoy(sp, sl, st);
                else if (slot == 1) foxIllusionCloak(sp, sl, st);
                else foxMirage(sp, sl, st);
            }
            case TURTLE -> {
                if (slot == 0) turtleShieldThrowOrSurf(sp, sl, st);
                else if (slot == 1) turtleShellGuard(sp, sl, st);
                else turtleShellter(sp, sl, st);
            }
            case BEE -> {
                if (slot == 0) beeTopSnap(sp, sl, st);
                else if (slot == 1) beeTopSpinShield(sp, sl, st);
                else if (armedFollowUp) beeVenomLunge(sp, sl, st);
                else beeArmVenom(sp, sl, st);
            }
            case BUTTERFLY -> {
                if (slot == 0) butterflyDarkWingsLunge(sp, sl, st);
                else if (slot == 1) butterflyAkumaSwarm(sp, sl, st);
                else butterflyAkumatize(sp, sl, st);
            }
            case PEACOCK -> {
                if (slot == 0) peacockFeatherVault(sp, sl, st);
                else if (slot == 1) peacockAmokPlume(sp, sl, st);
                else {
                    peacockAmokize(sp, sl, st);
                    if (mayuraDismiss) {
                        st.getCooldowns().start(2, Math.min(st.getCooldowns().getRemaining(2), 40));
                    }
                }
            }
            case DRAGON -> {
                if (slot == 0) dragonElementalForm(sp, sl, st);
                else if (slot == 1) dragonSwitchElement(sp, sl, st);
                else dragonElementalStorm(sp, sl, st);
            }
        }

        if (setCooldown) {
            st.getCooldowns().start(slot, type.getCooldownForSlot(slot));
        }
        ModNetwork.syncState(sp, st);
        return true;
    }

    public static void tickActiveAbilities(ServerPlayer sp, PlayerMiraculousState st, MiraculousType type) {
        if (!(sp.level() instanceof ServerLevel sl)) return;

        // Cat Noir Baton Shield-Spin active rotor slashes & sweeps nearby foes
        if (st.getBatonSpinTicks() > 0 && sp.tickCount % 5 == 0) {
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(3.0),
                le -> le.isAlive() && le != sp)) {
                e.hurt(sp.damageSources().playerAttack(sp), 3.0f);
                Vec3 out = e.position().subtract(sp.position()).normalize().scale(0.55).add(0, 0.16, 0);
                e.push(out.x, out.y, out.z);
                e.hurtMarked = true;
            }
        }

        // Ryuko Wind Dragon intangible cloud-body VFX & knock-up aura
        if (st.getWindFormTicks() > 0 && sp.tickCount % 3 == 0) {
            ModNetwork.broadcastVfx(sl, VfxType.TORNADO_VORTEX, sp.position().add(0, 0.1, 0),
                Vec3.ZERO, 2.3f, 0xE8FCFF, 0x5CE1E6, 6);
            if (sp.tickCount % 6 == 0) {
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(3.2),
                    le -> le.isAlive() && le != sp)) {
                    e.hurt(sp.damageSources().magic(), 3.2f);
                    e.push(0, 0.52, 0);
                    e.hurtMarked = true;
                }
            }
        }

        // Ryuko Water Dragon surging liquid-wave VFX, heal & sweep
        if (st.getWaterFormTicks() > 0 && sp.tickCount % 3 == 0) {
            sp.clearFire();
            ModNetwork.broadcastVfx(sl, VfxType.HELIX_RIBBON, sp.position(), Vec3.ZERO, 1.9f, 0x38A3FF, 0xD8F8FF, 6);
            ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 0.45, 0), Vec3.ZERO, 2.6f, 0x38A3FF, 0x0066CC, 7);
            if (sp.tickCount % 12 == 0) sp.heal(1.0f);
            if (sp.tickCount % 6 == 0) {
                Vec3 flat = flatLook(sp);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(3.4),
                    le -> le.isAlive() && le != sp)) {
                    e.hurt(sp.damageSources().magic(), 3.8f);
                    e.push(flat.x * 0.9, 0.25, flat.z * 0.9);
                    e.hurtMarked = true;
                }
            }
        }

        // Ryuko Elemental Storm (Wind + Water + Lightning combined)
        if (st.getTempestTicks() > 0 && st.getTempestTicks() % 8 == 0) {
            int wave = st.getTempestTicks() / 8;
            Vec3 p = sp.position();
            ModNetwork.broadcastVfx(sl, VfxType.TORNADO_VORTEX, p, Vec3.ZERO, 5.8f, 0xD8F8FF, 0x38A3FF, 14);
            ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, p.add(0, 0.3, 0), Vec3.ZERO, 7.2f, 0x38A3FF, 0xFFE866, 12);
            List<LivingEntity> foes = sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(8.5),
                le -> le.isAlive() && le != sp && !(le instanceof SentimonsterEntity));
            for (LivingEntity e : foes) {
                e.hurt(sp.damageSources().magic(), 4.5f);
                if (wave % 2 == 0) {
                    e.push(0, 0.48, 0);
                    e.hurtMarked = true;
                }
            }
            if (!foes.isEmpty()) {
                LivingEntity boltTarget = foes.get(wave % foes.size());
                ModNetwork.broadcastVfx(sl, VfxType.LIGHTNING_BOLT,
                    boltTarget.position().add(0, 7.5, 0), boltTarget.position().add(0, 0.4, 0),
                    0.32f, 0xFFE866, 0xFFFFFF, 10);
                boltTarget.hurt(sp.damageSources().lightningBolt(), 5.0f);
                sl.playSound(null, boltTarget.blockPosition(), SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 0.55f, 1.4f);
            }
        }
    }

    // --- 1. LADYBUG (Creation) ---
    /** Tap-R against an enemy: yanks them in (or zips in if crouching). Hold-R swings freely in ClientMovement! */
    private static void ladybugYoYoYank(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        Vec3 eye = sp.getEyePosition();
        Vec3 look = sp.getLookAngle().normalize();
        LivingEntity target = findTargetInCone(sp, sl, 26.0, 0.86);
        if (target != null) {
            ModNetwork.broadcastVfx(sl, VfxType.TETHER_LINE, eye.add(0, -0.2, 0), target.getEyePosition(), 0.09f, 0xE6193C, 0xFFFFFF, 12);
            sl.playSound(null, sp.blockPosition(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 1.0f, 1.4f);
            target.hurt(sp.damageSources().playerAttack(sp), 5.5f);
            if (sp.isCrouching()) {
                Vec3 dir = target.position().subtract(sp.position()).normalize();
                sp.setDeltaMovement(dir.scale(1.55).add(0, 0.42, 0));
                sp.hurtMarked = true;
            } else {
                Vec3 pull = sp.position().subtract(target.position()).normalize();
                target.setDeltaMovement(pull.scale(1.25).add(0, 0.35, 0));
                target.hurtMarked = true;
            }
            return;
        }
        // Fallback short snap if triggered without hold-R (e.g., server command/selftest)
        Vec3 sky = eye.add(look.scale(12.0)).add(0, 10.0, 0);
        ModNetwork.broadcastVfx(sl, VfxType.TETHER_LINE, eye.add(0, -0.2, 0), sky, 0.08f, 0xE6193C, 0xFFFFFF, 10);
        sl.playSound(null, sp.blockPosition(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.9f, 1.45f);
        st.setAirJumpsUsed(0);
    }

    /** Canon: Spinning Yo-Yo shield deflects projectiles AND purifies harmful effects / akuma projectiles. */
    private static void ladybugShieldPurify(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        st.setYoyoShieldTicks(56);
        sl.playSound(null, sp.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.95f, 1.5f);
        sl.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.7f);
        ModNetwork.broadcastVfx(sl, VfxType.SPIN_DISC, sp.getEyePosition().add(sp.getLookAngle().scale(1.2)),
            new Vec3(sp.getYRot(), sp.getXRot(), 0), 2.3f, 0xFF2E63, 0xFFFFFF, 12);
        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 1.0, 0),
            Vec3.ZERO, 5.2f, 0xFF5C8A, 0xFFFFFF, 14);
        // Purify harmful effects on self and nearby allies
        for (Player p : sl.getEntitiesOfClass(Player.class, sp.getBoundingBox().inflate(5.5))) {
            clearHarmfulEffects(p);
        }
        // Deflect/destroy nearby hostile projectiles & akumas
        for (Projectile proj : sl.getEntitiesOfClass(Projectile.class, sp.getBoundingBox().inflate(4.8))) {
            if (proj.getOwner() != null && proj.getOwner().equals(sp)) continue;
            if (proj instanceof AkumaEntity) {
                ModNetwork.broadcastVfx(sl, VfxType.SWARM_LADYBUG, proj.position(), Vec3.ZERO, 1.5f, 0xFFFFFF, 0xFF5C8A, 14);
                proj.discard();
            } else {
                proj.setDeltaMovement(sp.getLookAngle().scale(1.9));
                proj.hurtMarked = true;
            }
        }
        // Push back crowding foes
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(4.2),
            le -> le.isAlive() && le != sp)) {
            Vec3 out = e.position().subtract(sp.position()).normalize().scale(0.85).add(0, 0.25, 0);
            e.push(out.x, out.y, out.z);
            e.hurtMarked = true;
        }
    }

    /** Canon: "Lucky Charm!" creates a red-spotted tactical charm, activates Lucky Vision, and arms "Miraculous Ladybug!". */
    private static void ladybugLuckyCharm(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        st.setLuckyCharmArmedTicks(160); // 8s window to press G again for "Miraculous Ladybug!"
        ModNetwork.sendCutscene(sp, MiraculousType.LADYBUG, 18, false, "Lucky Charm!");
        sl.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.55f);
        sl.playSound(null, sp.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.7f, 1.6f);
        ModNetwork.broadcastVfx(sl, VfxType.SWARM_LADYBUG, sp.position().add(0, 1.8, 0), Vec3.ZERO, 3.6f, 0xE6193C, 0xFFD166, 26);
        ModNetwork.broadcastVfx(sl, VfxType.ENERGY_PILLAR, sp.position(), Vec3.ZERO, 2.0f, 0xFF2E63, 0xFFFFFF, 16);

        // Give a themed named Lucky Charm utility item (Golden Apple / Wind-like Ender Pearl / Cobweb)
        ItemStack charm = switch (sl.random.nextInt(3)) {
            case 0 -> new ItemStack(Items.GOLDEN_APPLE);
            case 1 -> new ItemStack(Items.ENDER_PEARL, 2);
            default -> new ItemStack(Items.COBWEB, 3);
        };
        charm.setHoverName(Component.literal("Lucky Charm").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        if (!sp.getInventory().add(charm)) sp.drop(charm, false);

        // Lucky Vision: highlight nearby threats & grant brief tactical clarity
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 140, 0, true, false));
        sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1, true, false));
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(24.0),
            le -> le.isAlive() && le != sp && le instanceof Enemy)) {
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0));
        }
        sp.displayClientMessage(Component.literal("Press [G] again for \"Miraculous Ladybug!\"").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        ModNetwork.sendShake(sp, 2.2f, 8, 0xFF2E63);
    }

    /** Canon: Tosses the Lucky Charm skyward — sweeping ladybug wave heals, purifies, blasts foes & RESTORES Cataclysm blocks! */
    public static void miraculousLadybugWave(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        st.setLuckyCharmArmedTicks(0);
        st.getCooldowns().start(2, MiraculousType.LADYBUG.getCooldownGTicks());
        ModNetwork.sendCutscene(sp, MiraculousType.LADYBUG, 22, false, "Miraculous Ladybug!");
        sl.playSound(null, sp.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0f, 1.65f);
        sl.playSound(null, sp.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.4f);
        ModNetwork.broadcastVfx(sl, VfxType.SWARM_LADYBUG, sp.position().add(0, 2.2, 0), Vec3.ZERO, 9.0f, 0xFF2E63, 0xFFD166, 36);
        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 1.0, 0), Vec3.ZERO, 14.0f, 0xFF5C8A, 0xFFFFFF, 26);

        int restored = MiraculousManager.restoreCataclysmBlocks(sl, sp.position(), 40.0);
        for (Player p : sl.getEntitiesOfClass(Player.class, sp.getBoundingBox().inflate(14.0))) {
            p.heal(10.0f);
            clearHarmfulEffects(p);
        }
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(12.0),
            le -> le.isAlive() && le != sp && le instanceof Enemy)) {
            e.hurt(sp.damageSources().magic(), 8.0f);
            Vec3 out = e.position().subtract(sp.position()).normalize().scale(1.1).add(0, 0.45, 0);
            e.push(out.x, out.y, out.z);
            e.hurtMarked = true;
        }
        if (restored > 0) {
            sp.displayClientMessage(Component.literal("Restored " + restored + " Cataclysm blocks!").withStyle(ChatFormatting.RED), true);
        }
        ModNetwork.sendShake(sp, 3.0f, 10, 0xFF5C8A);
    }

    // --- 2. CAT NOIR (Destruction) ---
    /** Canon: Extending telescoping baton vault (or long-range baton thrust at an enemy, or diving slam if looking down midair). */
    private static void catBatonVault(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        Vec3 look = sp.getLookAngle().normalize();
        Vec3 flat = flatLook(sp);
        if (!sp.onGround() && look.y < -0.62) {
            // Plunging baton dive
            sp.setDeltaMovement(flat.scale(0.9).add(0, -1.35, 0));
            sp.hurtMarked = true;
            ModNetwork.broadcastVfx(sl, VfxType.TETHER_LINE, sp.getEyePosition(), sp.position().add(0, -6.0, 0), 0.14f, 0x39FF7A, 0xE2E8F0, 12);
            sl.playSound(null, sp.blockPosition(), SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 0.9f, 0.95f);
            return;
        }
        LivingEntity target = findTargetInCone(sp, sl, 11.0, 0.90);
        if (target != null && !sp.isCrouching()) {
            // Extending baton impale/thrust
            ModNetwork.broadcastVfx(sl, VfxType.TETHER_LINE, sp.getEyePosition().add(0, -0.2, 0), target.getEyePosition(), 0.13f, 0xD8E2EC, 0x39FF7A, 12);
            ModNetwork.broadcastVfx(sl, VfxType.CLAW_GASH, target.position().add(0, 1.0, 0), new Vec3(sp.getYRot(), 0, 20), 2.4f, 0x39FF7A, 0x0A1F12, 12);
            CombatSystem.damageAndApply(sp, st, target, 7.5f, flat.scale(1.1).add(0, 0.35, 0));
            sl.playSound(null, sp.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.4f, 1.7f);
            return;
        }
        // Soaring rooftop pole-vault!
        sp.setDeltaMovement(flat.scale(1.38).add(0, 1.08, 0));
        sp.hurtMarked = true;
        st.setAirJumpsUsed(0);
        ModNetwork.broadcastAnim(sp, MiraculousType.CAT.getFlipAnim(), true, 1);
        ModNetwork.broadcastVfx(sl, VfxType.TETHER_LINE, sp.position().add(0, 0.1, 0), sp.position().subtract(flat.scale(1.8)).add(0, -4.5, 0), 0.14f, 0xCBD5E1, 0x39FF7A, 14);
        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 0.2, 0), Vec3.ZERO, 3.2f, 0x39FF7A, 0xFFFFFF, 12);
        sl.playSound(null, sp.blockPosition(), SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 0.9f, 1.55f);
        sl.playSound(null, sp.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.85f, 1.35f);
    }

    /** Canon: Spins baton as a high-speed projectile-deflecting shield rotor (and slow-fall copter midair!). */
    private static void catBatonSpin(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        st.setBatonSpinTicks(46);
        sl.playSound(null, sp.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_2, SoundSource.PLAYERS, 0.85f, 1.35f);
        ModNetwork.broadcastVfx(sl, VfxType.SPIN_DISC, sp.getEyePosition().add(sp.getLookAngle().scale(1.2)),
            new Vec3(sp.getYRot(), sp.getXRot(), 0), 2.3f, 0x39FF7A, 0xFFFFFF, 10);
        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 1.0, 0), Vec3.ZERO, 3.6f, 0x39FF7A, 0x1D202B, 12);
    }

    private static void catArmCataclysm(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        st.setCataclysmArmedTicks(160);
        ModNetwork.sendCutscene(sp, MiraculousType.CAT, 16, false, "Cataclysm!");
        sl.playSound(null, sp.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.45f, 1.65f);
        ModNetwork.broadcastVfx(sl, VfxType.ENERGY_ORB, sp.getEyePosition().add(sp.getLookAngle().scale(0.8)),
            Vec3.ZERO, 1.3f, 0x39FF7A, 0x050D08, 20);
        sp.displayClientMessage(Component.literal("Cataclysm armed — strike a mob, break a block, or press [G]!").withStyle(ChatFormatting.GREEN), true);
        ModNetwork.sendShake(sp, 2.4f, 8, 0x39FF7A);
    }

    private static void cataclysmSurge(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        Vec3 front = sp.position().add(flatLook(sp).scale(2.8));
        List<LivingEntity> foes = sl.getEntitiesOfClass(LivingEntity.class, new AABB(front, front).inflate(3.2),
            le -> le.isAlive() && le != sp);
        if (!foes.isEmpty()) {
            detonateCataclysmEntity(sp, st, foes.get(0));
            return;
        }
        detonateCataclysmBlock(sp, st, BlockPos.containing(front.x, front.y - 0.5, front.z));
    }

    public static void detonateCataclysmEntity(ServerPlayer sp, PlayerMiraculousState st, LivingEntity target) {
        if (!(sp.level() instanceof ServerLevel sl)) return;
        st.setCataclysmArmedTicks(0);
        target.hurt(sp.damageSources().wither(), 20.0f);
        target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
        Vec3 p = target.position().add(0, target.getBbHeight() * 0.5, 0);
        ModNetwork.broadcastVfx(sl, VfxType.ENERGY_ORB, p, Vec3.ZERO, 3.6f, 0x39FF7A, 0x050D08, 18);
        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, p, Vec3.ZERO, 5.8f, 0x39FF7A, 0x0A1F12, 16);
        sl.playSound(null, target.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.9f, 0.75f);
        ModNetwork.sendShake(sp, 3.8f, 10, 0x39FF7A);
        ModNetwork.syncState(sp, st);
    }

    public static void detonateCataclysmBlock(ServerPlayer sp, PlayerMiraculousState st, BlockPos center) {
        if (!(sp.level() instanceof ServerLevel sl)) return;
        st.setCataclysmArmedTicks(0);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos bp = center.offset(dx, dy, dz);
                    BlockState bs = sl.getBlockState(bp);
                    if (bs.isAir() || bs.getDestroySpeed(sl, bp) < 0) continue; // Respect bedrock/unbreakables
                    MiraculousManager.recordCataclysmBlock(sl, bp, bs);
                    sl.setBlock(bp, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        Vec3 c = Vec3.atCenterOf(center);
        ModNetwork.broadcastVfx(sl, VfxType.ENERGY_ORB, c, Vec3.ZERO, 3.4f, 0x39FF7A, 0x050D08, 18);
        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, c, Vec3.ZERO, 5.2f, 0x39FF7A, 0x0A1F12, 16);
        sl.playSound(null, center, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.95f, 0.7f);
        ModNetwork.sendShake(sp, 3.6f, 10, 0x39FF7A);
        ModNetwork.syncState(sp, st);
    }

    // --- 3. RENA ROUGE (Illusion) ---
    /** Canon: Agile bounding fox-leap leaving behind a 1-HP intangible mirage decoy that vanishes in orange smoke when touched. */
    private static void foxLeapDecoy(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        Vec3 origin = sp.position();
        Vec3 flat = flatLook(sp);
        MirageDecoyEntity.spawn(sl, sp.getUUID(), origin, 90);
        ModNetwork.broadcastVfx(sl, VfxType.AFTERIMAGE, origin, Vec3.ZERO, 1.0f, 0xFFB84D, 0xE86A17, 16);
        sp.setDeltaMovement(flat.scale(1.65).add(0, 0.56, 0));
        sp.hurtMarked = true;
        st.setFoxAmbushTicks(80);
        ModNetwork.broadcastAnim(sp, MiraculousType.FOX.getFlipAnim(), true, 1);
        sl.playSound(null, sp.blockPosition(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 1.0f, 1.45f);
        sl.playSound(null, sp.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.7f, 1.55f);
    }

    /** Canon: Flute melody cloaks you & nearby allies in an illusion (invisibility) and disorients foes. */
    private static void foxIllusionCloak(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        st.setFoxAmbushTicks(110);
        for (Player p : sl.getEntitiesOfClass(Player.class, sp.getBoundingBox().inflate(5.0))) {
            p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 95, 0, true, false));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 95, 1, true, false));
        }
        ModNetwork.broadcastVfx(sl, VfxType.ENERGY_ORB, sp.position().add(0, 1.1, 0), Vec3.ZERO, 2.8f, 0xFFB84D, 0xFFF2D6, 16);
        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 0.9, 0), Vec3.ZERO, 7.5f, 0xFFB84D, 0xE86A17, 16);
        sl.playSound(null, sp.blockPosition(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 1.0f, 1.15f);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(9.0),
            le -> le.isAlive() && le != sp && le instanceof Enemy)) {
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 65, 0));
            if (e instanceof Mob m) m.setTarget(null);
        }
    }

    /** Canon: "Mirage!" — plays her flute to weave 3 intangible illusion clones that draw all enemy aggro and shatter on touch. */
    private static void foxMirage(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        ModNetwork.sendCutscene(sp, MiraculousType.FOX, 16, false, "Mirage!");
        Vec3 c = sp.position();
        Vec3 flat = flatLook(sp);
        Vec3 right = new Vec3(-flat.z, 0, flat.x);
        Vec3[] offsets = {
            flat.scale(3.6),
            flat.scale(2.2).add(right.scale(3.2)),
            flat.scale(2.2).subtract(right.scale(3.2))
        };
        MirageDecoyEntity first = null;
        for (Vec3 off : offsets) {
            Vec3 pos = c.add(off);
            MirageDecoyEntity d = MirageDecoyEntity.spawn(sl, sp.getUUID(), pos, 160);
            if (first == null) first = d;
            ModNetwork.broadcastVfx(sl, VfxType.ENERGY_ORB, pos.add(0, 1.0, 0), Vec3.ZERO, 1.8f, 0xFFB84D, 0xFFF2D6, 16);
        }
        sp.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 80, 0, true, false));
        st.setFoxAmbushTicks(120);
        if (first != null) {
            for (Mob m : sl.getEntitiesOfClass(Mob.class, sp.getBoundingBox().inflate(18.0),
                mob -> mob instanceof Enemy && mob.isAlive())) {
                m.setTarget(first);
                m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0));
            }
        }
        ModNetwork.broadcastVfx(sl, VfxType.HEX_DOME, c, Vec3.ZERO, 7.2f, 0xFFB84D, 0xE86A17, 22);
        sl.playSound(null, sp.blockPosition(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 1.0f, 1.75f);
        sl.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.4f);
    }

    // --- 4. CARAPACE (Protection) ---
    /** Canon: Throws his hexagonal shield like a ricocheting frisbee (or while sneaking, launches a high-speed Shield-Surf!). */
    private static void turtleShieldThrowOrSurf(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        if (sp.isCrouching()) {
            st.setShieldSurfTicks(36);
            Vec3 flat = flatLook(sp);
            sp.setDeltaMovement(flat.scale(1.65).add(0, 0.24, 0));
            sp.hurtMarked = true;
            ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 0.2, 0), Vec3.ZERO, 3.2f, 0x4CFFA0, 0x228048, 12);
            sl.playSound(null, sp.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.9f, 1.3f);
            return;
        }
        Vec3 look = sp.getLookAngle().normalize();
        ThrownShieldEntity shield = new ThrownShieldEntity(sl, sp, look);
        sl.addFreshEntity(shield);
        sl.playSound(null, sp.blockPosition(), SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 1.0f, 1.15f);
        ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, sp.getEyePosition().add(look.scale(1.6)),
            new Vec3(sp.getYRot(), sp.getXRot(), 0), 2.4f, 0x4CFFA0, 0x228048, 10);
    }

    /** Canon: Braces his shell shield blocking 90% damage, reflecting projectiles, and bashing back nearby foes. */
    private static void turtleShellGuard(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        st.setAegisGuardTicks(56);
        sl.playSound(null, sp.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0f, 0.85f);
        ModNetwork.broadcastVfx(sl, VfxType.SPIN_DISC, sp.getEyePosition().add(sp.getLookAngle().scale(1.2)),
            new Vec3(sp.getYRot(), sp.getXRot(), 0), 2.4f, 0x4CFFA0, 0xA6E26B, 14);
        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 0.9, 0), Vec3.ZERO, 4.8f, 0x4CFFA0, 0xFFFFFF, 14);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(4.6),
            le -> le.isAlive() && le != sp)) {
            Vec3 out = e.position().subtract(sp.position()).normalize().scale(1.15).add(0, 0.35, 0);
            e.push(out.x, out.y, out.z);
            e.hurtMarked = true;
            e.hurt(sp.damageSources().playerAttack(sp), 5.0f);
        }
    }

    /** Canon: "Shell-ter!" — projects a giant protective green hexagonal dome (sneak to cast where aiming up to 16 blocks away). */
    private static void turtleShellter(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        Vec3 center = sp.position();
        if (sp.isCrouching()) {
            Vec3 eye = sp.getEyePosition();
            Vec3 end = eye.add(sp.getLookAngle().normalize().scale(16.0));
            BlockHitResult hit = sl.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, sp));
            center = hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : end;
        }
        ModNetwork.sendCutscene(sp, MiraculousType.TURTLE, 16, false, "Shell-ter!");
        MiraculousManager.spawnShelter(sl, sp.getUUID(), center, 7.0, 180);
        sl.playSound(null, sp.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 0.85f);
        ModNetwork.sendShake(sp, 2.4f, 8, 0x4CFFA0);
    }

    // --- 5. QUEEN BEE (Subjection / Action) ---
    /** Tap-R against an enemy: snaps the spinning top on its tether and zips straight to them. Hold-R swings/zips in ClientMovement! */
    private static void beeTopSnap(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        Vec3 eye = sp.getEyePosition();
        Vec3 look = sp.getLookAngle().normalize();
        LivingEntity target = findTargetInCone(sp, sl, 22.0, 0.86);
        if (target != null) {
            ModNetwork.broadcastVfx(sl, VfxType.TETHER_LINE, eye.add(0, -0.2, 0), target.getEyePosition(), 0.09f, 0xFFE65C, 0x18161C, 12);
            Vec3 dir = target.position().subtract(sp.position()).normalize();
            sp.setDeltaMovement(dir.scale(1.65).add(0, 0.35, 0));
            sp.hurtMarked = true;
            CombatSystem.damageAndApply(sp, st, target, 6.0f, dir.scale(0.3).add(0, 0.2, 0));
            sl.playSound(null, sp.blockPosition(), SoundEvents.BEE_STING, SoundSource.PLAYERS, 1.0f, 1.35f);
            return;
        }
        Vec3 dest = eye.add(look.scale(14.0)).add(0, 5.0, 0);
        ModNetwork.broadcastVfx(sl, VfxType.TETHER_LINE, eye.add(0, -0.2, 0), dest, 0.08f, 0xFFE65C, 0xFFFFFF, 10);
        sp.setDeltaMovement(look.scale(1.35).add(0, 0.52, 0));
        sp.hurtMarked = true;
        st.setAirJumpsUsed(0);
        sl.playSound(null, sp.blockPosition(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.9f, 1.85f);
    }

    /** Canon: Spins her top at blinding speed into a deflecting shield + stunning golden sweep ring. */
    private static void beeTopSpinShield(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        st.setBeeSpinTicks(44);
        ModNetwork.broadcastVfx(sl, VfxType.SPIN_DISC, sp.getEyePosition().add(sp.getLookAngle().scale(1.15)),
            new Vec3(sp.getYRot(), sp.getXRot(), 0), 2.1f, 0xFFE65C, 0xFFFFFF, 12);
        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 0.8, 0), Vec3.ZERO, 4.8f, 0xFFE65C, 0x18161C, 14);
        sl.playSound(null, sp.blockPosition(), SoundEvents.BEE_LOOP_AGGRESSIVE, SoundSource.PLAYERS, 0.7f, 1.45f);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(4.6),
            le -> le.isAlive() && le != sp)) {
            e.hurt(sp.damageSources().playerAttack(sp), 5.0f);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
            e.push(0, 0.42, 0);
            e.hurtMarked = true;
        }
    }

    private static void beeArmVenom(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        st.setVenomArmedTicks(160);
        ModNetwork.sendCutscene(sp, MiraculousType.BEE, 16, false, "Venom!");
        sl.playSound(null, sp.blockPosition(), SoundEvents.BEE_STING, SoundSource.PLAYERS, 1.0f, 1.15f);
        ModNetwork.broadcastVfx(sl, VfxType.ENERGY_ORB, sp.getEyePosition().add(sp.getLookAngle().scale(0.8)),
            Vec3.ZERO, 1.05f, 0xFFE65C, 0x18161C, 18);
        sp.displayClientMessage(Component.literal("Venom stinger armed — hit a mob or press [G] to lunge!").withStyle(ChatFormatting.YELLOW), true);
        ModNetwork.sendShake(sp, 2.0f, 7, 0xFFE65C);
    }

    private static void beeVenomLunge(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        Vec3 flat = flatLook(sp);
        sp.setDeltaMovement(flat.scale(1.6).add(0, 0.25, 0));
        sp.hurtMarked = true;
        Vec3 front = sp.position().add(flat.scale(3.0));
        List<LivingEntity> foes = sl.getEntitiesOfClass(LivingEntity.class, new AABB(front, front).inflate(3.0),
            le -> le.isAlive() && le != sp);
        if (!foes.isEmpty()) {
            injectVenom(sp, st, foes.get(0));
        } else {
            ModNetwork.broadcastVfx(sl, VfxType.TETHER_LINE, sp.getEyePosition(), sp.getEyePosition().add(flat.scale(4.5)), 0.12f, 0xFFE65C, 0xFFFFFF, 10);
            sl.playSound(null, sp.blockPosition(), SoundEvents.BEE_STING, SoundSource.PLAYERS, 0.9f, 1.55f);
        }
    }

    /** Canon: Venom freezes the target completely immobile like a statue for 6 seconds. */
    public static void injectVenom(ServerPlayer sp, PlayerMiraculousState st, LivingEntity target) {
        if (!(sp.level() instanceof ServerLevel sl)) return;
        st.setVenomArmedTicks(0);
        target.hurt(sp.damageSources().playerAttack(sp), 8.0f);
        MiraculousManager.freezeWithVenom(sl, target, 120);
        sl.playSound(null, target.blockPosition(), SoundEvents.BEE_STING, SoundSource.PLAYERS, 1.0f, 0.9f);
        sl.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.PLAYERS, 0.9f, 1.6f);
        ModNetwork.sendShake(sp, 2.8f, 8, 0xFFE65C);
        ModNetwork.syncState(sp, st);
    }

    // --- 6. HAWK MOTH (Transmission) ---
    /** Canon: Sweeps forward in a cloak of dark flapping akumas + concealed cane-rapier lunge. */
    private static void butterflyDarkWingsLunge(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        Vec3 flat = flatLook(sp);
        Vec3 start = sp.position();
        ModNetwork.broadcastVfx(sl, VfxType.SWARM_BUTTERFLY, start.add(0, 1.1, 0), Vec3.ZERO, 3.6f, 0xC96BFF, 0x2B1040, 20);
        sp.setDeltaMovement(flat.scale(1.65).add(0, 0.42, 0));
        sp.hurtMarked = true;
        st.setAirJumpsUsed(0);
        Vec3 tip = sp.getEyePosition().add(flat.scale(5.2));
        ModNetwork.broadcastVfx(sl, VfxType.TETHER_LINE, sp.getEyePosition().add(0, -0.2, 0), tip, 0.14f, 0xE5E0F5, 0xC96BFF, 10);
        sl.playSound(null, sp.blockPosition(), SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 0.9f, 0.95f);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(start, start.add(flat.scale(5.5))).inflate(2.2),
            le -> le.isAlive() && le != sp)) {
            e.hurt(sp.damageSources().playerAttack(sp), 7.5f);
            e.push(flat.x * 0.65, 0.25, flat.z * 0.65);
            e.hurtMarked = true;
        }
    }

    /** Canon: Releases 5 weaving homing akumas + telepathic emotional sense (Glowing on mobs in 28 blocks). */
    private static void butterflyAkumaSwarm(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        Vec3 eye = sp.getEyePosition();
        Vec3 look = sp.getLookAngle().normalize();
        Vec3 right = new Vec3(-look.z, 0, look.x);
        if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
        else right = right.normalize();
        for (int i = -2; i <= 2; i++) {
            Vec3 dir = look.add(right.scale(i * 0.18));
            sl.addFreshEntity(new AkumaEntity(sl, sp, eye.add(right.scale(i * 0.25)), dir, i * 1.1f));
        }
        // Telepathic emotional sense (canon!)
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(28.0),
            le -> le.isAlive() && le != sp)) {
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 140, 0));
        }
        sl.playSound(null, sp.blockPosition(), SoundEvents.ALLAY_ITEM_GIVEN, SoundSource.PLAYERS, 0.95f, 0.72f);
    }

    /** Canon: "Fly away, my little akuma!" — akumatizes up to 2 nearby mobs into berserk glowing purple allies! */
    private static void butterflyAkumatize(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        ModNetwork.sendCutscene(sp, MiraculousType.BUTTERFLY, 18, false, "Fly away, my little akuma!");
        ModNetwork.broadcastVfx(sl, VfxType.SWARM_BUTTERFLY, sp.position().add(0, 1.5, 0), Vec3.ZERO, 6.0f, 0xC96BFF, 0x2B1040, 30);
        sl.playSound(null, sp.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9f, 0.65f);

        List<Mob> candidates = new ArrayList<>(sl.getEntitiesOfClass(Mob.class, sp.getBoundingBox().inflate(18.0),
            m -> m.isAlive() && !(m instanceof SentimonsterEntity) && !(m instanceof MirageDecoyEntity)));
        candidates.sort(Comparator.comparingDouble(m -> m.distanceToSqr(sp)));

        int turned = 0;
        if (candidates.size() >= 2) {
            for (int i = 0; i < candidates.size() && turned < 2; i++) {
                Mob m = candidates.get(i);
                Mob rival = candidates.get((i + 1) % candidates.size());
                if (rival == m) continue;
                m.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 240, 2));
                m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 240, 1));
                m.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 240, 2));
                m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 240, 0));
                m.setTarget(rival);
                ModNetwork.broadcastVfx(sl, VfxType.TETHER_LINE, sp.getEyePosition(), m.getEyePosition(), 0.18f, 0xC96BFF, 0xFF4FD8, 22);
                ModNetwork.broadcastVfx(sl, VfxType.ENERGY_PILLAR, m.position(), Vec3.ZERO, 1.8f, 0xC96BFF, 0x2B1040, 18);
                turned++;
            }
        }
        if (turned == 0) {
            // No rival pair nearby: unleash 6 Scarlet-Akuma homing butterflies + empower Hawk Moth
            Vec3 eye = sp.getEyePosition();
            Vec3 look = sp.getLookAngle().normalize();
            for (int i = 0; i < 6; i++) {
                double ang = i * (Math.PI * 2.0 / 6.0);
                Vec3 dir = look.add(Math.cos(ang) * 0.25, 0.12, Math.sin(ang) * 0.25);
                sl.addFreshEntity(new AkumaEntity(sl, sp, eye, dir, i * 0.9f));
            }
            sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 140, 1, true, false));
        }
        ModNetwork.sendShake(sp, 2.8f, 9, 0xC96BFF);
    }

    // --- 7. MAYURA (Emotion) ---
    /** Canon: Graceful forward-soaring (or sneak back-vault) feather leap with crescent fan gust. */
    private static void peacockFeatherVault(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        Vec3 flat = flatLook(sp);
        double dirSign = sp.isCrouching() ? -1.2 : 1.35;
        sp.setDeltaMovement(flat.scale(dirSign).add(0, 0.78, 0));
        sp.hurtMarked = true;
        st.setAirJumpsUsed(0);
        ModNetwork.broadcastAnim(sp, MiraculousType.PEACOCK.getFlipAnim(), true, 1);
        Vec3 wave = sp.position().add(flat.scale(3.4)).add(0, 1.2, 0);
        ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, wave, new Vec3(sp.getYRot(), 0, 0), 4.6f, 0x1CCAD8, 0xFF4FD8, 14);
        ModNetwork.broadcastVfx(sl, VfxType.SWARM_FEATHER, sp.position().add(0, 1.0, 0), Vec3.ZERO, 3.4f, 0x1CCAD8, 0xFF4FD8, 18);
        sl.playSound(null, sp.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.9f, 1.35f);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(wave, wave).inflate(3.8),
            le -> le.isAlive() && le != sp && !(le instanceof SentimonsterEntity))) {
            e.hurt(sp.damageSources().magic(), 7.5f);
            e.push(flat.x * 0.85, 0.35, flat.z * 0.85);
            e.hurtMarked = true;
        }
    }

    /** Canon: Snaps open her peacock fan flinging 7 curving razor feathers + deflects projectiles + emotion sense. */
    private static void peacockAmokPlume(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        Vec3 eye = sp.getEyePosition();
        Vec3 look = sp.getLookAngle().normalize();
        Vec3 right = new Vec3(-look.z, 0, look.x);
        if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
        else right = right.normalize();
        for (int i = -3; i <= 3; i++) {
            Vec3 dir = look.add(right.scale(i * 0.19));
            sl.addFreshEntity(new FeatherProjectileEntity(sl, sp, eye.add(0, -0.15, 0), dir, -i * 0.018));
        }
        for (Projectile proj : sl.getEntitiesOfClass(Projectile.class, sp.getBoundingBox().inflate(4.0))) {
            if (proj.getOwner() != null && proj.getOwner().equals(sp)) continue;
            proj.setDeltaMovement(look.scale(1.8));
            proj.hurtMarked = true;
        }
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(24.0),
            le -> le.isAlive() && le != sp)) {
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0));
        }
        sl.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.PLAYERS, 0.95f, 1.25f);
    }

    /** Canon: "Receive this amok!" — conjures the towering 3D GeckoLib Senti-Guardian (sneak+G to dismiss & refund cooldown). */
    private static void peacockAmokize(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        for (SentimonsterEntity old : sl.getEntitiesOfClass(SentimonsterEntity.class, sp.getBoundingBox().inflate(56.0), s -> s.isAlliedTo(sp))) {
            old.releaseAmok();
        }
        if (sp.isCrouching()) {
            sp.displayClientMessage(Component.literal("Amok released!").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            return;
        }
        ModNetwork.sendCutscene(sp, MiraculousType.PEACOCK, 18, false, "Receive this amok!");
        Vec3 spawnPos = sp.position().add(flatLook(sp).scale(3.0));
        SentimonsterEntity.spawn(sl, sp, spawnPos);
        sl.playSound(null, sp.blockPosition(), SoundEvents.ALLAY_ITEM_GIVEN, SoundSource.PLAYERS, 1.0f, 0.85f);
        ModNetwork.sendShake(sp, 2.6f, 9, 0xFF4FD8);
    }

    // --- 8. RYUKO (Perfection / Elements) ---
    /** Canon: Physically transforms Ryuko's body into Wind Dragon, Water Dragon, or Lightning Dragon! */
    private static void dragonElementalForm(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        DragonStance stance = st.getDragonStance();
        Vec3 look = sp.getLookAngle().normalize();
        switch (stance) {
            case WIND -> {
                st.setWaterFormTicks(0);
                st.setWindFormTicks(52); // 2.6s intangible flying wind-cloud body
                st.setAirJumpsUsed(0);
                sl.playSound(null, sp.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.PLAYERS, 0.9f, 1.35f);
                ModNetwork.broadcastVfx(sl, VfxType.TORNADO_VORTEX, sp.position(), Vec3.ZERO, 3.0f, 0xE8FCFF, 0x5CE1E6, 18);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(4.5),
                    le -> le.isAlive() && le != sp)) {
                    e.push(0, 0.78, 0);
                    e.hurtMarked = true;
                    e.hurt(sp.damageSources().magic(), 5.5f);
                }
            }
            case WATER -> {
                st.setWindFormTicks(0);
                st.setWaterFormTicks(52); // 2.6s intangible surging tidal-wave body
                sp.clearFire();
                sp.heal(3.0f);
                sl.playSound(null, sp.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 1.0f, 1.15f);
                ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 0.8, 0), Vec3.ZERO, 4.8f, 0x38A3FF, 0x0066CC, 14);
            }
            case LIGHTNING -> {
                // Instant 18-block lightning-bolt body dash/blink!
                Vec3 start = sp.position();
                Vec3 end = start.add(look.scale(18.0));
                BlockHitResult hit = sl.clip(new ClipContext(sp.getEyePosition(), end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, sp));
                Vec3 dest = hit.getType() == HitResult.Type.BLOCK ? hit.getLocation().subtract(look.scale(0.85)) : end;
                sp.teleportTo(dest.x, dest.y, dest.z);
                sp.fallDistance = 0f;
                st.setAirJumpsUsed(0);
                sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 1, true, false));
                ModNetwork.broadcastVfx(sl, VfxType.LIGHTNING_BOLT, start.add(0, 1.0, 0), dest.add(0, 1.0, 0), 0.38f, 0xFFE866, 0xFFFFFF, 14);
                ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, dest.add(0, 0.6, 0), Vec3.ZERO, 4.2f, 0xFFE866, 0xFFFFFF, 12);
                sl.playSound(null, sp.blockPosition(), SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 0.85f, 1.45f);
                ModNetwork.sendShake(sp, 2.8f, 8, 0xFFE866);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(start, dest).inflate(2.4),
                    le -> le.isAlive() && le != sp)) {
                    e.hurt(sp.damageSources().lightningBolt(), 11.5f);
                }
            }
        }
    }

    /** Canon: Instant 0.3s cycle between Wind Dragon, Water Dragon, and Lightning Dragon! */
    private static void dragonSwitchElement(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        DragonStance next = st.getDragonStance().next();
        st.setDragonStance(next);
        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 1.0, 0), Vec3.ZERO, 4.2f, next.getPrimaryColor(), next.getSecondaryColor(), 12);
        sl.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.15f + next.getIndex() * 0.25f);
        sp.displayClientMessage(Component.literal(next.getDisplayName() + "!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
        if (next == DragonStance.WATER) sp.heal(1.5f);
    }

    private static void dragonElementalStorm(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        st.setTempestTicks(64);
        ModNetwork.sendCutscene(sp, MiraculousType.DRAGON, 18, false, "Wind! Water! Lightning!");
        ModNetwork.broadcastVfx(sl, VfxType.TORNADO_VORTEX, sp.position(), Vec3.ZERO, 6.6f, 0xD8F8FF, 0x38A3FF, 24);
        sl.playSound(null, sp.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 0.65f, 1.2f);
    }

    // --- Helpers ---
    private static Vec3 flatLook(ServerPlayer sp) {
        Vec3 look = sp.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        return flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
    }

    private static LivingEntity findTargetInCone(ServerPlayer sp, ServerLevel sl, double range, double minDot) {
        Vec3 eye = sp.getEyePosition();
        Vec3 look = sp.getLookAngle().normalize();
        LivingEntity best = null;
        double bestScore = range + 10.0;
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(range),
            le -> le.isAlive() && le != sp && !(le instanceof SentimonsterEntity s && s.isAlliedTo(sp)))) {
            Vec3 to = e.getEyePosition().subtract(eye);
            double d = to.length();
            if (d < 0.5 || d > range) continue;
            double dot = to.normalize().dot(look);
            if (dot < minDot) continue;
            double score = d * (1.5 - dot);
            if (score < bestScore) {
                bestScore = score;
                best = e;
            }
        }
        return best;
    }

    private static void clearHarmfulEffects(Player p) {
        List<MobEffect> toRemove = new ArrayList<>();
        for (MobEffectInstance inst : p.getActiveEffects()) {
            if (inst.getEffect().getCategory() == MobEffectCategory.HARMFUL) {
                toRemove.add(inst.getEffect());
            }
        }
        for (MobEffect eff : toRemove) {
            p.removeEffect(eff);
        }
    }
}
