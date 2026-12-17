package com.miraculousmod.system;

import com.miraculousmod.core.ComboEngine;
import com.miraculousmod.core.DragonStance;
import com.miraculousmod.core.MiraculousType;
import com.miraculousmod.core.PlayerMiraculousState;
import com.miraculousmod.core.VfxType;
import com.miraculousmod.entity.AkumaEntity;
import com.miraculousmod.entity.FeatherProjectileEntity;
import com.miraculousmod.entity.SentimonsterEntity;
import com.miraculousmod.network.ModNetwork;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Executes the 32 unique 4-hit Right-Click combo steps across all 8 Miraculouses,
 * integrates continuous skill-weaving & combo cooldowns, Dragon elemental stance infusions,
 * and armed Cataclysm / Venom melee detonations.
 */
public final class CombatSystem {

    public static ComboEngine.SwingOutcome performComboSwing(ServerPlayer sp, MiraculousType expectedType) {
        PlayerMiraculousState st = MiraculousManager.get(sp);
        MiraculousType type = st.getActiveType();
        if (type == null || st.isInCutscene()) return ComboEngine.SwingOutcome.blocked(ComboEngine.Status.ON_COOLDOWN, 0);
        if (expectedType != null && expectedType != type) return ComboEngine.SwingOutcome.blocked(ComboEngine.Status.ON_COOLDOWN, 0);

        ComboEngine.SwingOutcome outcome = st.getCombo().trySwing();
        if (outcome.status() == ComboEngine.Status.ON_COOLDOWN) {
            sp.serverLevel().playSound(null, sp.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.35f, 0.6f);
            ModNetwork.syncState(sp, st);
            return outcome;
        }
        if (outcome.status() == ComboEngine.Status.SWING_BUSY) {
            return outcome;
        }

        int step = outcome.stepNumber();
        boolean finisher = outcome.isFinisher();
        st.setActiveWeaponAnimTicks(finisher ? 18 : 11);

        ServerLevel sl = sp.serverLevel();
        ModNetwork.broadcastAnim(sp, type.getComboAnim(step), true, 2);
        SoundChoreography.playComboSwing(sl, sp.blockPosition(), type, step, st.getDragonStance());

        float damage = type.getBaseComboDamage() * outcome.damageMultiplier();
        if (st.getFoxAmbushTicks() > 0 && type == MiraculousType.FOX) {
            damage *= 1.65f;
            st.setFoxAmbushTicks(0);
        }

        executeHeroComboStep(sp, sl, st, type, step, damage);

        if (finisher) {
            ModNetwork.sendShake(sp, 2.4f, 8, type.getGlowColor());
        } else {
            ModNetwork.sendShake(sp, 0.7f + step * 0.25f, 4, 0);
        }
        ModNetwork.syncState(sp, st);
        return outcome;
    }

    public static void onDirectMeleeHit(ServerPlayer sp, LivingEntity target, MiraculousType weaponType) {
        PlayerMiraculousState st = MiraculousManager.get(sp);
        if (st.getActiveType() != weaponType || st.isInCutscene()) return;
        st.getCombo().registerDirectHit();
        st.setActiveWeaponAnimTicks(8);
        tryConsumeArmedOnHit(sp, st, target);
        ModNetwork.broadcastVfx(sp.serverLevel(), VfxType.SLASH_ARC,
            target.position().add(0, target.getBbHeight() * 0.5, 0),
            new Vec3(sp.getYRot(), sp.getXRot(), (sp.tickCount % 2 == 0) ? 34 : -34),
            1.8f, weaponType.getGlowColor(), weaponType.getPrimaryColor(), 8);
        ModNetwork.syncState(sp, st);
    }

    private static void executeHeroComboStep(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st, MiraculousType type, int step, float dmg) {
        Vec3 eye = sp.getEyePosition();
        Vec3 look = sp.getLookAngle().normalize();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        if (flat.lengthSqr() < 1e-4) flat = new Vec3(0, 0, 1);
        else flat = flat.normalize();
        Vec3 center = eye.add(look.scale(step == 4 ? 2.8 : 2.3)).add(0, -0.25, 0);
        float yaw = sp.getYRot();

        switch (type) {
            case LADYBUG -> {
                switch (step) {
                    case 1 -> { // Crimson Whip Flick
                        lunge(sp, flat, 0.42, 0.04);
                        ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, center, new Vec3(yaw, 0, -14), 3.1f, 0xFF2E63, 0x16141C, 10);
                        hitTargets(sp, st, center, 2.8, dmg, flat.scale(0.35).add(0, 0.12, 0));
                    }
                    case 2 -> { // Rising Crescent Spin (pops airborne!)
                        lunge(sp, flat, 0.32, 0.24);
                        ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, center, new Vec3(yaw, -18, 68), 3.2f, 0xFF5C8A, 0xE6193C, 10);
                        hitTargets(sp, st, center, 2.7, dmg, flat.scale(0.18).add(0, 0.62, 0));
                    }
                    case 3 -> { // Twin-Orbit Cyclone (draws nearby foes inward!)
                        lunge(sp, flat, 0.25, 0.08);
                        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 1.0, 0), new Vec3(0, 0, 12), 4.0f, 0xFF2E63, 0xFFFFFF, 12);
                        ModNetwork.broadcastVfx(sl, VfxType.SWARM_LADYBUG, sp.position().add(0, 1.1, 0), Vec3.ZERO, 2.8f, 0xFF2E63, 0x16141C, 14);
                        for (LivingEntity e : queryEnemies(sp, sp.position().add(0, 1, 0), 4.2)) {
                            Vec3 pull = sp.position().subtract(e.position()).normalize().scale(0.52).add(0, 0.2, 0);
                            damageAndApply(sp, st, e, dmg, pull);
                        }
                    }
                    case 4 -> { // Spot-Strike Slam (overhead shockwave!)
                        lunge(sp, flat, 0.55, 0.18);
                        Vec3 slam = sp.position().add(flat.scale(2.8));
                        ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, slam.add(0, 1.4, 0), new Vec3(yaw, 0, 88), 3.9f, 0xFF2E63, 0xFFD166, 14);
                        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, slam.add(0, 0.2, 0), Vec3.ZERO, 5.2f, 0xFF2E63, 0x16141C, 18);
                        ModNetwork.broadcastVfx(sl, VfxType.SWARM_LADYBUG, slam.add(0, 1.2, 0), Vec3.ZERO, 3.8f, 0xFF2E63, 0xFFD166, 20);
                        hitTargets(sp, st, slam.add(0, 1, 0), 4.6, dmg, flat.scale(0.85).add(0, 0.55, 0));
                    }
                }
            }
            case CAT -> {
                switch (step) {
                    case 1 -> { // Panther Backhand
                        lunge(sp, flat, 0.58, 0.04);
                        ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, center, new Vec3(yaw, 0, 26), 2.7f, 0x39FF7A, 0x0A1F12, 9);
                        hitTargets(sp, st, center, 2.6, dmg, flat.scale(0.32).add(0, 0.1, 0));
                    }
                    case 2 -> { // Twin-Stick Cross-Slash (X-shaped dual hit!)
                        lunge(sp, flat, 0.48, 0.08);
                        ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, center, new Vec3(yaw, 0, 48), 2.9f, 0x39FF7A, 0xFFFFFF, 10);
                        ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, center, new Vec3(yaw, 0, -48), 2.9f, 0x39FF7A, 0x0A1F12, 10);
                        List<LivingEntity> hit = queryEnemies(sp, center, 2.8);
                        for (LivingEntity e : hit) {
                            damageAndApply(sp, st, e, dmg * 0.58f, flat.scale(0.2));
                            e.invulnerableTime = 0;
                            damageAndApply(sp, st, e, dmg * 0.58f, flat.scale(0.3).add(0, 0.22, 0));
                        }
                    }
                    case 3 -> { // Helicopter Sweep Kick
                        lunge(sp, flat, 0.44, 0.26);
                        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 0.9, 0), Vec3.ZERO, 3.8f, 0x39FF7A, 0xF2C94C, 12);
                        hitTargets(sp, st, sp.position().add(0, 1, 0), 3.8, dmg, flat.scale(0.55).add(0, 0.58, 0));
                    }
                    case 4 -> { // Feral Pounce Crusher (triple parallel emerald claw-gash!)
                        lunge(sp, flat, 0.95, 0.34);
                        Vec3 smash = sp.position().add(flat.scale(3.4));
                        ModNetwork.broadcastVfx(sl, VfxType.CLAW_GASH, smash.add(0, 1.3, 0), new Vec3(yaw, 0, 18), 4.4f, 0x39FF7A, 0x05140A, 16);
                        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, smash.add(0, 0.2, 0), Vec3.ZERO, 5.0f, 0x39FF7A, 0x05140A, 16);
                        hitTargets(sp, st, smash.add(0, 1, 0), 4.4, dmg, flat.scale(1.05).add(0, 0.45, 0));
                    }
                }
            }
            case FOX -> {
                switch (step) {
                    case 1 -> { // Amber Jab + sound ring
                        lunge(sp, flat, 0.46, 0.05);
                        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, center, new Vec3(yaw, 0, 90), 2.1f, 0xFFB84D, 0xE86A17, 10);
                        hitTargets(sp, st, center, 2.8, dmg, flat.scale(0.35));
                    }
                    case 2 -> { // Fox-Step Back-Spin (agile sidestep!)
                        Vec3 side = new Vec3(-flat.z, 0, flat.x).scale(0.55);
                        lunge(sp, flat.add(side).normalize(), 0.56, 0.14);
                        ModNetwork.broadcastVfx(sl, VfxType.AFTERIMAGE, sp.position(), new Vec3(yaw, 0, 0), 1.0f, 0xFFB84D, 0xFFF2D6, 12);
                        ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, center, new Vec3(yaw, 0, -28), 3.0f, 0xFFB84D, 0xFFF2D6, 10);
                        hitTargets(sp, st, center, 3.0, dmg, flat.scale(0.3).add(0, 0.2, 0));
                    }
                    case 3 -> { // Flurry of Nine Notes (twin sonic arcs)
                        lunge(sp, flat, 0.4, 0.08);
                        ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, center, new Vec3(yaw, 0, 22), 2.8f, 0xFFB84D, 0xE86A17, 10);
                        ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, center.add(look.scale(1.2)), new Vec3(yaw, 0, -22), 3.2f, 0xFFF2D6, 0xFFB84D, 11);
                        hitTargets(sp, st, center.add(look.scale(0.6)), 3.4, dmg, flat.scale(0.28).add(0, 0.18, 0));
                    }
                    case 4 -> { // Crescendo Somersault (backflip launching wide amber sonic wave!)
                        lunge(sp, flat.scale(-1), 0.72, 0.46);
                        Vec3 wave = sp.position().add(flat.scale(3.6)).add(0, 1.1, 0);
                        ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, wave, new Vec3(yaw, 0, 0), 5.2f, 0xFFB84D, 0xFFF2D6, 16);
                        ModNetwork.broadcastVfx(sl, VfxType.ENERGY_ORB, wave, Vec3.ZERO, 2.0f, 0xFFF2D6, 0xE86A17, 14);
                        hitTargets(sp, st, wave, 4.8, dmg, flat.scale(0.95).add(0, 0.55, 0));
                    }
                }
            }
            case TURTLE -> {
                switch (step) {
                    case 1 -> { // Buckler Bash
                        lunge(sp, flat, 0.36, 0.02);
                        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, center, new Vec3(yaw, 0, 88), 2.3f, 0x4CFFA0, 0x228048, 10);
                        hitTargets(sp, st, center, 2.7, dmg, flat.scale(0.62).add(0, 0.14, 0));
                    }
                    case 2 -> { // Edge-Cleaver Arc
                        lunge(sp, flat, 0.32, 0.04);
                        ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, center, new Vec3(yaw, 0, 8), 3.4f, 0x4CFFA0, 0xA6E26B, 11);
                        hitTargets(sp, st, center, 3.2, dmg, flat.scale(0.75).add(0, 0.2, 0));
                    }
                    case 3 -> { // Spinning Shell Ram (crowd plow!)
                        lunge(sp, flat, 0.88, 0.06);
                        ModNetwork.broadcastVfx(sl, VfxType.SPIN_DISC, sp.position().add(0, 1.0, 0), new Vec3(yaw, 0, 0), 2.8f, 0x4CFFA0, 0x228048, 12);
                        hitTargets(sp, st, sp.position().add(flat.scale(2.0)).add(0, 1, 0), 3.4, dmg, flat.scale(0.95).add(0, 0.25, 0));
                    }
                    case 4 -> { // Aegis Meteor Slam (concentric hexagonal launch!)
                        lunge(sp, flat, 0.45, 0.12);
                        Vec3 slam = sp.position().add(flat.scale(2.2));
                        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, slam.add(0, 0.2, 0), Vec3.ZERO, 6.2f, 0x4CFFA0, 0xA6E26B, 18);
                        ModNetwork.broadcastVfx(sl, VfxType.HEX_DOME, slam, Vec3.ZERO, 4.6f, 0x4CFFA0, 0x228048, 16);
                        hitTargets(sp, st, slam.add(0, 1, 0), 5.2, dmg, new Vec3(0, 0.88, 0));
                    }
                }
            }
            case BEE -> {
                switch (step) {
                    case 1 -> { // Stinger Whip
                        lunge(sp, flat, 0.5, 0.06);
                        ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, center, new Vec3(yaw, 0, -44), 2.9f, 0xFFE65C, 0x18161C, 9);
                        hitTargets(sp, st, center, 2.8, dmg, flat.scale(0.32).add(0, 0.15, 0));
                    }
                    case 2 -> { // Gyro Ricochet (figure-eight upper slice)
                        lunge(sp, flat, 0.38, 0.28);
                        ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, center, new Vec3(yaw, 0, 52), 3.0f, 0xFFE65C, 0xFFF0A6, 10);
                        hitTargets(sp, st, center, 2.8, dmg, flat.scale(0.2).add(0, 0.56, 0));
                    }
                    case 3 -> { // Hornet Hover-Spin (airborne gyro buzz!)
                        lunge(sp, flat, 0.35, 0.42);
                        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 1.3, 0), Vec3.ZERO, 3.8f, 0xFFE65C, 0x18161C, 12);
                        ModNetwork.broadcastVfx(sl, VfxType.TORNADO_VORTEX, sp.position(), Vec3.ZERO, 2.2f, 0xFFE65C, 0xF2B705, 14);
                        hitTargets(sp, st, sp.position().add(0, 1.3, 0), 3.9, dmg, new Vec3(0, 0.42, 0));
                    }
                    case 4 -> { // Royal Guillotine Drop
                        lunge(sp, flat, 0.48, -0.45);
                        Vec3 drop = sp.position().add(flat.scale(2.6));
                        ModNetwork.broadcastVfx(sl, VfxType.ENERGY_PILLAR, drop, Vec3.ZERO, 2.2f, 0xFFE65C, 0xF2B705, 14);
                        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, drop.add(0, 0.2, 0), Vec3.ZERO, 5.0f, 0xFFE65C, 0x18161C, 16);
                        hitTargets(sp, st, drop.add(0, 1, 0), 4.4, dmg, flat.scale(0.75).add(0, 0.48, 0));
                    }
                }
            }
            case BUTTERFLY -> {
                switch (step) {
                    case 1 -> { // Cane-Pommel Strike
                        lunge(sp, flat, 0.36, 0.02);
                        ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, center, new Vec3(yaw, 0, -16), 3.0f, 0xC96BFF, 0x4B286D, 10);
                        hitTargets(sp, st, center, 2.9, dmg, flat.scale(0.38));
                    }
                    case 2 -> { // Hidden Rapier Thrust (long-reach piercing lunge!)
                        lunge(sp, flat, 0.84, 0.04);
                        Vec3 tip = eye.add(look.scale(5.2));
                        ModNetwork.broadcastVfx(sl, VfxType.TETHER_LINE, eye.add(0, -0.2, 0), tip, 0.24f, 0xE5A0FF, 0x4B286D, 9);
                        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, eye.add(look.scale(2.8)), new Vec3(yaw, 0, 90), 1.9f, 0xC96BFF, 0xFFFFFF, 10);
                        hitTargets(sp, st, eye.add(look.scale(3.4)), 2.5, dmg, flat.scale(0.55));
                    }
                    case 3 -> { // Crescent Flourish (releases twin akumas!)
                        lunge(sp, flat, 0.25, 0.08);
                        ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, center, new Vec3(yaw, 0, 42), 3.2f, 0xC96BFF, 0xE5E0F5, 11);
                        ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, center, new Vec3(yaw, 0, -42), 3.2f, 0x5A2E85, 0xC96BFF, 11);
                        hitTargets(sp, st, center, 3.2, dmg * 0.7f, flat.scale(0.25));
                        for (int s : new int[]{-1, 1}) {
                            Vec3 side = new Vec3(-flat.z * s * 0.35, 0.1, flat.x * s * 0.35);
                            sl.addFreshEntity(new AkumaEntity(sl, sp, center.add(side), look.add(side), s * 1.4f));
                        }
                    }
                    case 4 -> { // Sovereign Impale (3 rising violet pillars!)
                        lunge(sp, flat, 0.4, 0.05);
                        for (int i = 1; i <= 3; i++) {
                            Vec3 pp = sp.position().add(flat.scale(i * 2.4));
                            ModNetwork.broadcastVfx(sl, VfxType.ENERGY_PILLAR, pp, Vec3.ZERO, 1.5f + i * 0.25f, 0xC96BFF, 0x2B1040, 16);
                            hitTargets(sp, st, pp.add(0, 1.2, 0), 2.4, dmg * 0.85f, new Vec3(0, 0.65, 0));
                        }
                        ModNetwork.broadcastVfx(sl, VfxType.SWARM_BUTTERFLY, sp.position().add(flat.scale(4)).add(0, 1.4, 0), Vec3.ZERO, 4.2f, 0xC96BFF, 0x4B286D, 24);
                    }
                }
            }
            case PEACOCK -> {
                switch (step) {
                    case 1 -> { // Plume Slice
                        lunge(sp, flat, 0.32, 0.06);
                        ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, center, new Vec3(yaw, 0, 14), 3.4f, 0x1CCAD8, 0xFF4FD8, 10);
                        hitTargets(sp, st, center, 3.1, dmg, flat.scale(0.35).add(0, 0.15, 0));
                    }
                    case 2 -> { // Waltz Reverse-Cut
                        lunge(sp, flat, 0.28, 0.14);
                        ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, center, new Vec3(yaw, 0, -32), 3.6f, 0xFF4FD8, 0x1B3B8C, 11);
                        ModNetwork.broadcastVfx(sl, VfxType.SWARM_FEATHER, center, Vec3.ZERO, 2.4f, 0x1CCAD8, 0xFF4FD8, 14);
                        hitTargets(sp, st, center, 3.3, dmg, flat.scale(0.3).add(0, 0.22, 0));
                    }
                    case 3 -> { // Gale of Feathers (3 piercing feather blades!)
                        for (int i = -1; i <= 1; i++) {
                            Vec3 side = new Vec3(-flat.z * i * 0.22, 0, flat.x * i * 0.22);
                            sl.addFreshEntity(new FeatherProjectileEntity(sl, sp, eye.add(0, -0.2, 0), look.add(side), -i * 0.015));
                        }
                        ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, center, new Vec3(yaw, 0, 0), 3.5f, 0x1CCAD8, 0xFF4FD8, 10);
                        hitTargets(sp, st, center, 3.0, dmg * 0.75f, flat.scale(0.3));
                    }
                    case 4 -> { // Empress Fan-Tempest (massive crescent!)
                        lunge(sp, flat, 0.2, 0.22);
                        Vec3 wave = sp.position().add(flat.scale(3.6)).add(0, 1.2, 0);
                        ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, wave, new Vec3(yaw, 0, 12), 5.6f, 0x1CCAD8, 0xFF4FD8, 16);
                        ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, wave.add(0, 0.4, 0), new Vec3(yaw, 0, -12), 5.0f, 0xFF4FD8, 0x1B3B8C, 16);
                        ModNetwork.broadcastVfx(sl, VfxType.SWARM_FEATHER, wave, Vec3.ZERO, 4.4f, 0x1CCAD8, 0xFF4FD8, 22);
                        hitTargets(sp, st, wave, 4.9, dmg, flat.scale(1.0).add(0, 0.55, 0));
                    }
                }
            }
            case DRAGON -> {
                DragonStance stance = st.getDragonStance();
                int c1 = stance.getPrimaryColor();
                int c2 = stance.getSecondaryColor();
                float bonusDmg = stance == DragonStance.LIGHTNING ? dmg * 1.18f : dmg;
                switch (step) {
                    case 1 -> { // Cloud-Parting Slash
                        lunge(sp, flat, 0.54, 0.06);
                        ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, center, new Vec3(yaw, 0, 56), 3.4f, c1, c2, 10);
                        applyDragonHit(sp, sl, st, stance, center, 3.1, bonusDmg, flat.scale(0.32).add(0, 0.34, 0));
                    }
                    case 2 -> { // Flowing River Cut
                        lunge(sp, flat, 0.44, 0.08);
                        ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, center, new Vec3(yaw, 0, -12), 3.8f, c1, c2, 11);
                        applyDragonHit(sp, sl, st, stance, center, 3.4, bonusDmg, flat.scale(0.35).add(0, 0.16, 0));
                    }
                    case 3 -> { // Thunder-Fang Thrust
                        lunge(sp, flat, 0.92, 0.06);
                        Vec3 tip = eye.add(look.scale(4.6));
                        ModNetwork.broadcastVfx(sl, stance == DragonStance.LIGHTNING ? VfxType.LIGHTNING_BOLT : VfxType.TETHER_LINE,
                            eye.add(0, -0.2, 0), tip, 0.25f, c1, c2, 10);
                        applyDragonHit(sp, sl, st, stance, eye.add(look.scale(3.0)), 2.8, bonusDmg, flat.scale(0.45));
                    }
                    case 4 -> { // Sovereign Dragon Fang
                        lunge(sp, flat, 0.65, 0.22);
                        Vec3 cleave = sp.position().add(flat.scale(3.2));
                        ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, cleave.add(0, 1.5, 0), new Vec3(yaw, 0, 86), 5.0f, c1, 0xC41628, 16);
                        ModNetwork.broadcastVfx(sl, VfxType.ENERGY_PILLAR, cleave, Vec3.ZERO, 2.4f, c1, c2, 16);
                        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, cleave.add(0, 0.25, 0), Vec3.ZERO, 5.6f, c1, c2, 18);
                        applyDragonHit(sp, sl, st, stance, cleave.add(0, 1.2, 0), 4.8, bonusDmg * 1.1f, flat.scale(0.88).add(0, 0.68, 0));
                    }
                }
            }
        }
    }

    private static void applyDragonHit(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st, DragonStance stance,
                                       Vec3 center, double radius, float dmg, Vec3 kb) {
        List<LivingEntity> hit = hitTargets(sp, st, center, radius, dmg, kb);
        if (hit.isEmpty()) return;
        switch (stance) {
            case WIND -> {
                for (LivingEntity e : hit) e.push(0, 0.28, 0);
            }
            case WATER -> sp.heal(Math.min(2.5f, 0.7f * hit.size()));
            case LIGHTNING -> {
                if (hit.size() >= 1) {
                    LivingEntity first = hit.get(0);
                    ModNetwork.broadcastVfx(sl, VfxType.LIGHTNING_BOLT, first.position().add(0, 4.2, 0), first.position().add(0, 0.5, 0), 0.24f, 0xFFE866, 0xFFFFFF, 9);
                }
            }
        }
    }

    private static List<LivingEntity> queryEnemies(ServerPlayer sp, Vec3 center, double radius) {
        AABB box = new AABB(center.subtract(radius, radius, radius), center.add(radius, radius, radius));
        return sp.serverLevel().getEntitiesOfClass(LivingEntity.class, box,
            e -> e.isAlive() && e != sp && !(e instanceof SentimonsterEntity s && s.isAlliedTo(sp)));
    }

    private static List<LivingEntity> hitTargets(ServerPlayer sp, PlayerMiraculousState st, Vec3 center, double radius, float dmg, Vec3 kb) {
        List<LivingEntity> targets = queryEnemies(sp, center, radius);
        for (LivingEntity e : targets) {
            damageAndApply(sp, st, e, dmg, kb);
        }
        return targets;
    }

    public static void damageAndApply(ServerPlayer sp, PlayerMiraculousState st, LivingEntity target, float dmg, Vec3 kb) {
        target.hurt(sp.damageSources().playerAttack(sp), dmg);
        if (!MiraculousManager.isVenomFrozen(target)) {
            target.push(kb.x, kb.y, kb.z);
            target.hurtMarked = true;
        }
        tryConsumeArmedOnHit(sp, st, target);
    }

    private static void tryConsumeArmedOnHit(ServerPlayer sp, PlayerMiraculousState st, LivingEntity target) {
        if (st.getActiveType() == MiraculousType.CAT && st.getCataclysmArmedTicks() > 0) {
            AbilitySystem.detonateCataclysmEntity(sp, st, target);
        } else if (st.getActiveType() == MiraculousType.BEE && st.getVenomArmedTicks() > 0) {
            AbilitySystem.injectVenom(sp, st, target);
        }
    }

    private static void lunge(ServerPlayer sp, Vec3 dir, double horiz, double vert) {
        Vec3 cur = sp.getDeltaMovement();
        sp.setDeltaMovement(cur.x * 0.25 + dir.x * horiz, Math.max(cur.y * 0.4, vert), cur.z * 0.25 + dir.z * horiz);
        sp.hurtMarked = true;
    }
}
