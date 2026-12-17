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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/**
 * All 24 bespoke R / Z / G abilities across the 8 Miraculouses.
 * Zero duplicated skills — each power mirrors its show mechanics & pairs with continuous combo weaving.
 */
public final class AbilitySystem {

    public static boolean triggerAbility(ServerPlayer sp, int slot) {
        PlayerMiraculousState st = MiraculousManager.get(sp);
        MiraculousType type = st.getActiveType();
        if (type == null || st.isInCutscene()) return false;

        // Special re-press triggers while Cataclysm / Venom are armed!
        if (slot == 2) {
            if (type == MiraculousType.CAT && st.getCataclysmArmedTicks() > 0) {
                releaseCataclysmWave(sp, st);
                return true;
            }
            if (type == MiraculousType.BEE && st.getVenomArmedTicks() > 0) {
                venomStingerLunge(sp, st);
                return true;
            }
        }

        if (!st.getCooldowns().isReady(slot)) {
            sp.serverLevel().playSound(null, sp.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.35f, 0.55f);
            return false;
        }

        ServerLevel sl = sp.serverLevel();
        char keyChar = slot == 0 ? 'r' : (slot == 1 ? 'z' : 'g');
        ModNetwork.broadcastAnim(sp, type.getAbilityAnim(keyChar), true, 2);
        st.setActiveWeaponAnimTicks(slot == 2 ? 26 : 16);
        st.getCombo().weaveSkill(slot == 2);

        switch (type) {
            case LADYBUG -> {
                if (slot == 0) ladybugGrapple(sp, sl, st);
                else if (slot == 1) ladybugSpinShield(sp, sl, st);
                else ladybugLuckyCharm(sp, sl, st);
            }
            case CAT -> {
                if (slot == 0) catPoleVault(sp, sl, st);
                else if (slot == 1) catCycloneRush(sp, sl, st);
                else catArmCataclysm(sp, sl, st);
            }
            case FOX -> {
                if (slot == 0) foxPhantomDash(sp, sl, st);
                else if (slot == 1) foxDisorientingChord(sp, sl, st);
                else foxMirage(sp, sl, st);
            }
            case TURTLE -> {
                if (slot == 0) turtleRicochetShield(sp, sl, st);
                else if (slot == 1) turtleAegisGuard(sp, sl, st);
                else turtleShelter(sp, sl, st);
            }
            case BEE -> {
                if (slot == 0) beeHiveZip(sp, sl, st);
                else if (slot == 1) beePollenVortex(sp, sl, st);
                else beeArmVenom(sp, sl, st);
            }
            case BUTTERFLY -> {
                if (slot == 0) butterflyDarkStep(sp, sl, st);
                else if (slot == 1) butterflyAkumaSwarm(sp, sl, st);
                else butterflyEvilize(sp, sl, st);
            }
            case PEACOCK -> {
                if (slot == 0) peacockFeatherVault(sp, sl, st);
                else if (slot == 1) peacockAmokBarrage(sp, sl, st);
                else peacockAmokize(sp, sl, st);
            }
            case DRAGON -> {
                if (slot == 0) dragonElementalSurge(sp, sl, st);
                else if (slot == 1) dragonShiftStance(sp, sl, st);
                else dragonTriTempest(sp, sl, st);
            }
        }

        // Cataclysm & Venom start cooldown when armed/released
        st.getCooldowns().start(slot, type.getCooldownForSlot(slot));
        ModNetwork.syncState(sp, st);
        return true;
    }

    public static void tickActiveAbilities(ServerPlayer sp, PlayerMiraculousState st, MiraculousType type) {
        ServerLevel sl = sp.serverLevel();
        if (type == MiraculousType.DRAGON && st.getTempestTicks() > 0 && st.getTempestTicks() % 8 == 0) {
            int rem = st.getTempestTicks();
            Vec3 c = sp.position();
            ModNetwork.broadcastVfx(sl, VfxType.TORNADO_VORTEX, c, Vec3.ZERO, 6.2f, 0xD8F8FF, 0x38A3FF, 14);
            ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, c.add(0, 0.3, 0), Vec3.ZERO, 10.5f, 0xFFE866, 0xC41628, 12);
            List<LivingEntity> foes = sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(11.0),
                e -> e.isAlive() && e != sp);
            int struck = 0;
            for (LivingEntity e : foes) {
                e.hurt(sp.damageSources().magic(), 5.5f);
                Vec3 swirl = e.position().subtract(c).normalize();
                e.push(-swirl.z * 0.45, 0.28, swirl.x * 0.45);
                if (struck < 4) {
                    ModNetwork.broadcastVfx(sl, VfxType.LIGHTNING_BOLT, e.position().add(0, 9.0, 0), e.position().add(0, 0.4, 0), 0.34f, 0xFFE866, 0xFFFFFF, 10);
                    struck++;
                }
            }
            sl.playSound(null, sp.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.55f, 1.35f);
            if (rem <= 8) {
                ModNetwork.broadcastVfx(sl, VfxType.ENERGY_PILLAR, c, Vec3.ZERO, 4.8f, 0xC41628, 0xFFD15C, 22);
                ModNetwork.sendShake(sp, 4.0f, 12, 0xFFD15C);
            }
        }
        // Carapace Aegis end rebound pulse
        if (type == MiraculousType.TURTLE && st.getAegisGuardTicks() == 1) {
            ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 1.0, 0), Vec3.ZERO, 5.5f, 0x4CFFA0, 0xFFFFFF, 16);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(5.2), le -> le.isAlive() && le != sp)) {
                Vec3 out = e.position().subtract(sp.position()).normalize().scale(1.1).add(0, 0.38, 0);
                e.push(out.x, out.y, out.z);
                e.hurt(sp.damageSources().playerAttack(sp), 6.0f);
            }
        }
    }

    // --- 1. LADYBUG ---
    private static void ladybugGrapple(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        Vec3 eye = sp.getEyePosition();
        Vec3 look = sp.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(32.0));
        // Check entity yank first
        List<LivingEntity> candidates = sl.getEntitiesOfClass(LivingEntity.class,
            new AABB(eye, end).inflate(1.6), e -> e.isAlive() && e != sp);
        candidates.sort(Comparator.comparingDouble(e -> e.distanceToSqr(sp)));
        if (!candidates.isEmpty()) {
            LivingEntity target = candidates.get(0);
            ModNetwork.broadcastVfx(sl, VfxType.TETHER_LINE, eye.add(0, -0.2, 0), target.position().add(0, 1, 0), 0.16f, 0xFF2E63, 0xFFFFFF, 12);
            if (sp.isCrouching()) {
                Vec3 zip = target.position().subtract(sp.position()).normalize().scale(1.55).add(0, 0.3, 0);
                sp.setDeltaMovement(zip);
                sp.hurtMarked = true;
            } else {
                Vec3 yank = sp.position().subtract(target.position()).normalize().scale(1.45).add(0, 0.42, 0);
                target.setDeltaMovement(yank);
                target.hurtMarked = true;
                target.hurt(sp.damageSources().playerAttack(sp), 5.0f);
            }
            sl.playSound(null, sp.blockPosition(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 1.0f, 1.3f);
            return;
        }
        BlockHitResult hit = sl.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, sp));
        if (hit.getType() == HitResult.Type.BLOCK) {
            st.setGrappleAnchor(hit.getLocation(), 28);
            ModNetwork.broadcastVfx(sl, VfxType.TETHER_LINE, eye.add(0, -0.2, 0), hit.getLocation(), 0.16f, 0xFF2E63, 0xFFFFFF, 10);
            sl.playSound(null, sp.blockPosition(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 1.0f, 1.45f);
        } else {
            // Open-air silk zip vault
            sp.setDeltaMovement(look.scale(1.35).add(0, 0.55, 0));
            sp.hurtMarked = true;
            ModNetwork.broadcastVfx(sl, VfxType.TETHER_LINE, eye.add(0, -0.2, 0), eye.add(look.scale(12)), 0.14f, 0xFF2E63, 0xFFFFFF, 8);
            sl.playSound(null, sp.blockPosition(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.9f, 1.6f);
        }
    }

    private static void ladybugSpinShield(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        st.setYoyoShieldTicks(70); // 3.5s deflect barrier
        sl.playSound(null, sp.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0f, 1.5f);
        ModNetwork.broadcastVfx(sl, VfxType.SPIN_DISC, sp.getEyePosition().add(sp.getLookAngle().scale(1.3)),
            new Vec3(sp.getYRot(), sp.getXRot(), 0), 2.1f, 0xFF2E63, 0xFFFFFF, 16);
    }

    private static void ladybugLuckyCharm(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        Vec3 c = sp.position();
        ModNetwork.sendCutscene(sp, MiraculousType.LADYBUG, 18, false, "Lucky Charm! Miraculous Ladybug!");
        ModNetwork.broadcastVfx(sl, VfxType.HEX_DOME, c, Vec3.ZERO, 14.0f, 0xFF2E63, 0xFFD166, 28);
        ModNetwork.broadcastVfx(sl, VfxType.SWARM_LADYBUG, c.add(0, 1.5, 0), Vec3.ZERO, 10.5f, 0xFF2E63, 0xFFD166, 38);
        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, c.add(0, 0.5, 0), Vec3.ZERO, 16.0f, 0xFFD166, 0xFF2E63, 28);
        sl.playSound(null, sp.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.85f, 1.25f);
        ModNetwork.sendShake(sp, 3.0f, 10, 0xFF5C8A);

        sp.heal(10.0f);
        sp.removeAllEffects();
        sp.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 240, 1));
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 140, 1));
        sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 1));

        // Grant a practical Lucky Charm item!
        ItemStack charm = switch (sl.random.nextInt(3)) {
            case 0 -> new ItemStack(Items.GOLDEN_APPLE, 1);
            case 1 -> new ItemStack(Items.ENDER_PEARL, 2);
            default -> new ItemStack(Items.FIREWORK_ROCKET, 3);
        };
        if (!sp.getInventory().add(charm)) sp.drop(charm, false);

        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(14.0), le -> le.isAlive() && le != sp)) {
            if (e instanceof Enemy) {
                e.hurt(sp.damageSources().magic(), 12.0f);
                Vec3 out = e.position().subtract(c).normalize().scale(0.95).add(0, 0.45, 0);
                e.push(out.x, out.y, out.z);
            } else if (e instanceof net.minecraft.world.entity.player.Player ally) {
                ally.heal(6.0f);
                ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1));
            }
        }
    }

    // --- 2. CAT NOIR ---
    private static void catPoleVault(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        Vec3 look = sp.getLookAngle().normalize();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        flat = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
        ModNetwork.broadcastVfx(sl, VfxType.TETHER_LINE, sp.position().add(0, -0.5, 0), sp.position().add(0, 6.5, 0), 0.22f, 0xD8E2EC, 0x39FF7A, 14);
        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 0.2, 0), Vec3.ZERO, 3.8f, 0x39FF7A, 0x1D202B, 14);
        if (!sp.onGround() && look.y < -0.55) {
            sp.setDeltaMovement(look.scale(1.9));
        } else {
            sp.setDeltaMovement(flat.scale(1.42).add(0, 1.18, 0));
        }
        sp.hurtMarked = true;
        sl.playSound(null, sp.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_2, SoundSource.PLAYERS, 0.85f, 1.15f);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(3.2), le -> le.isAlive() && le != sp)) {
            e.hurt(sp.damageSources().playerAttack(sp), 5.0f);
            e.push(0, 0.72, 0);
        }
    }

    private static void catCycloneRush(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        Vec3 flat = sp.getLookAngle().multiply(1, 0, 1);
        flat = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
        sp.setDeltaMovement(flat.scale(1.75).add(0, 0.16, 0));
        sp.hurtMarked = true;
        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 1.0, 0), Vec3.ZERO, 4.2f, 0x39FF7A, 0xFFFFFF, 14);
        ModNetwork.broadcastVfx(sl, VfxType.CLAW_GASH, sp.position().add(flat.scale(3.0)).add(0, 1.2, 0), new Vec3(sp.getYRot(), 0, -24), 4.0f, 0x39FF7A, 0x05140A, 14);
        sl.playSound(null, sp.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, 1.45f);
        int count = 0;
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class,
            new AABB(sp.position(), sp.position().add(flat.scale(8.0))).inflate(2.5), le -> le.isAlive() && le != sp)) {
            if (count++ >= 6) break;
            e.hurt(sp.damageSources().playerAttack(sp), 8.5f);
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
            e.push(flat.x * 0.4, 0.35, flat.z * 0.4);
        }
    }

    private static void catArmCataclysm(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        st.setCataclysmArmedTicks(200); // 10s
        ModNetwork.sendCutscene(sp, MiraculousType.CAT, 16, false, "Cataclysm!");
        ModNetwork.broadcastVfx(sl, VfxType.ENERGY_ORB, sp.getEyePosition().add(0, 0.4, 0), Vec3.ZERO, 1.8f, 0x39FF7A, 0x050D08, 20);
        sl.playSound(null, sp.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.55f, 1.65f);
        sp.displayClientMessage(Component.literal("Cataclysm armed — strike an enemy/block or press [G] again for a shock-wave!").withStyle(ChatFormatting.GREEN), true);
    }

    public static void detonateCataclysmEntity(ServerPlayer sp, PlayerMiraculousState st, LivingEntity target) {
        st.setCataclysmArmedTicks(0);
        ServerLevel sl = sp.serverLevel();
        Vec3 c = target.position().add(0, target.getBbHeight() * 0.5, 0);
        target.hurt(sp.damageSources().wither(), Math.min(42.0f, Math.max(24.0f, target.getMaxHealth() * 0.45f)));
        target.addEffect(new MobEffectInstance(MobEffects.WITHER, 120, 2));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 140, 1));
        Vec3 out = target.position().subtract(sp.position()).normalize().scale(1.3).add(0, 0.6, 0);
        target.push(out.x, out.y, out.z);
        spawnCataclysmBurst(sp, sl, c);
    }

    public static void detonateCataclysmBlock(ServerPlayer sp, PlayerMiraculousState st, BlockPos origin) {
        st.setCataclysmArmedTicks(0);
        ServerLevel sl = sp.serverLevel();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx * dx + dy * dy + dz * dz > 2) continue;
                    BlockPos bp = origin.offset(dx, dy, dz);
                    BlockState bs = sl.getBlockState(bp);
                    if (!bs.isAir() && bs.getDestroySpeed(sl, bp) >= 0f && bs.getDestroySpeed(sl, bp) < 40f) {
                        sl.destroyBlock(bp, false, sp);
                    }
                }
            }
        }
        spawnCataclysmBurst(sp, sl, Vec3.atCenterOf(origin));
    }

    private static void releaseCataclysmWave(ServerPlayer sp, PlayerMiraculousState st) {
        st.setCataclysmArmedTicks(0);
        ServerLevel sl = sp.serverLevel();
        Vec3 flat = sp.getLookAngle().multiply(1, 0, 1);
        flat = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 target = sp.position().add(flat.scale(5.5));
        ModNetwork.broadcastVfx(sl, VfxType.CLAW_GASH, target.add(0, 1.3, 0), new Vec3(sp.getYRot(), 0, 0), 6.0f, 0x39FF7A, 0x050D08, 22);
        spawnCataclysmBurst(sp, sl, target.add(0, 1.0, 0));
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(target, target).inflate(5.5), le -> le.isAlive() && le != sp)) {
            e.hurt(sp.damageSources().wither(), 22.0f);
            e.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
        }
    }

    private static void spawnCataclysmBurst(ServerPlayer sp, ServerLevel sl, Vec3 c) {
        ModNetwork.broadcastVfx(sl, VfxType.ENERGY_ORB, c, Vec3.ZERO, 4.2f, 0x39FF7A, 0x050D08, 22);
        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, c, Vec3.ZERO, 8.2f, 0x39FF7A, 0x050D08, 22);
        ModNetwork.broadcastVfx(sl, VfxType.CLAW_GASH, c, new Vec3(sp.getYRot(), 0, 40), 5.2f, 0x39FF7A, 0xFFFFFF, 18);
        sl.playSound(null, BlockPos.containing(c), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.9f, 0.72f);
        ModNetwork.sendShake(sp, 5.2f, 14, 0x39FF7A);
    }

    // --- 3. RENA ROUGE (FOX) ---
    private static void foxPhantomDash(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        Vec3 origin = sp.position();
        MirageDecoyEntity.spawn(sl, sp.getUUID(), origin, 80);
        Vec3 look = sp.getLookAngle().multiply(1, 0, 1);
        look = look.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : look.normalize();
        sp.setDeltaMovement(look.scale(1.85).add(0, 0.24, 0));
        sp.hurtMarked = true;
        ModNetwork.broadcastVfx(sl, VfxType.AFTERIMAGE, origin, new Vec3(sp.getYRot(), 0, 0), 1.1f, 0xFFB84D, 0xFFF2D6, 20);
        ModNetwork.broadcastVfx(sl, VfxType.HELIX_RIBBON, origin, Vec3.ZERO, 2.0f, 0xFFB84D, 0xE86A17, 16);
        sl.playSound(null, sp.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.7f, 1.55f);
    }

    private static void foxDisorientingChord(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        sp.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 80, 0, true, false));
        sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 1, true, false));
        st.setFoxAmbushTicks(90);
        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 1.0, 0), Vec3.ZERO, 9.5f, 0xFFB84D, 0xFFF2D6, 22);
        sl.playSound(null, sp.blockPosition(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 1.0f, 1.45f);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(9.5), le -> le.isAlive() && le != sp)) {
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
            e.setYRot(e.getYRot() + 180f);
            if (e instanceof Mob m) m.setTarget(null);
        }
    }

    private static void foxMirage(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        Vec3 c = sp.position();
        ModNetwork.sendCutscene(sp, MiraculousType.FOX, 16, false, "Mirage!");
        ModNetwork.broadcastVfx(sl, VfxType.HEX_DOME, c, Vec3.ZERO, 12.0f, 0xFFB84D, 0xFFF2D6, 36);
        ModNetwork.broadcastVfx(sl, VfxType.ENERGY_ORB, c.add(0, 2.2, 0), Vec3.ZERO, 2.8f, 0xFFF2D6, 0xE86A17, 26);
        sl.playSound(null, sp.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1.0f, 1.25f);
        for (int i = 0; i < 3; i++) {
            double ang = i * (Math.PI * 2.0 / 3.0);
            Vec3 dp = c.add(Math.cos(ang) * 4.5, 0.2, Math.sin(ang) * 4.5);
            MirageDecoyEntity.spawn(sl, sp.getUUID(), dp, 180);
            ModNetwork.broadcastVfx(sl, VfxType.HELIX_RIBBON, dp, Vec3.ZERO, 1.8f, 0xFFB84D, 0xE86A17, 18);
        }
        sp.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100, 0, true, false));
        st.setFoxAmbushTicks(110);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(12.0), le -> le.isAlive() && le instanceof Enemy)) {
            e.hurt(sp.damageSources().magic(), 8.0f);
        }
    }

    // --- 4. CARAPACE (TURTLE) ---
    private static void turtleRicochetShield(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        ThrownShieldEntity shield = new ThrownShieldEntity(sl, sp, sp.getLookAngle());
        sl.addFreshEntity(shield);
        sl.playSound(null, sp.blockPosition(), SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 0.95f, 0.95f);
    }

    private static void turtleAegisGuard(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        st.setAegisGuardTicks(60); // 3s
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 65, 2, true, false));
        sp.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 0, true, false));
        sl.playSound(null, sp.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0f, 0.85f);
    }

    private static void turtleShelter(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        ModNetwork.sendCutscene(sp, MiraculousType.TURTLE, 16, false, "Shelter!");
        MiraculousManager.spawnShelter(sl, sp.getUUID(), sp.position().add(0, 0.5, 0), 6.5, 200);
        sl.playSound(null, sp.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 0.9f);
        ModNetwork.sendShake(sp, 2.5f, 8, 0x4CFFA0);
    }

    // --- 5. QUEEN BEE ---
    private static void beeHiveZip(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        Vec3 start = sp.getEyePosition();
        Vec3 look = sp.getLookAngle().normalize();
        Vec3 end = start.add(look.scale(11.0));
        sp.setDeltaMovement(look.scale(1.65).add(0, 0.25, 0));
        sp.hurtMarked = true;
        ModNetwork.broadcastVfx(sl, VfxType.TETHER_LINE, start.add(0, -0.2, 0), end, 0.16f, 0xFFE65C, 0x18161C, 10);
        sl.playSound(null, sp.blockPosition(), SoundEvents.BEE_LOOP_AGGRESSIVE, SoundSource.PLAYERS, 0.85f, 1.45f);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(start, end).inflate(2.0), le -> le.isAlive() && le != sp)) {
            e.hurt(sp.damageSources().playerAttack(sp), 7.5f);
            e.push(0, 0.35, 0);
        }
    }

    private static void beePollenVortex(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        Vec3 target = sp.position().add(sp.getLookAngle().multiply(1, 0, 1).normalize().scale(4.2));
        ModNetwork.broadcastVfx(sl, VfxType.TORNADO_VORTEX, target, Vec3.ZERO, 4.0f, 0xFFE65C, 0xF2B705, 24);
        sl.playSound(null, sp.blockPosition(), SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, 0.8f, 1.6f);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(target, target).inflate(4.6), le -> le.isAlive() && le != sp)) {
            e.hurt(sp.damageSources().magic(), 6.0f);
            e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 32, 1));
            e.push(0, 0.45, 0);
        }
    }

    private static void beeArmVenom(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        st.setVenomArmedTicks(160); // 8s
        ModNetwork.sendCutscene(sp, MiraculousType.BEE, 16, false, "Venom!");
        ModNetwork.broadcastVfx(sl, VfxType.ENERGY_ORB, sp.getEyePosition().add(0, 0.3, 0), Vec3.ZERO, 1.5f, 0xFFE65C, 0x18161C, 18);
        sl.playSound(null, sp.blockPosition(), SoundEvents.BEE_STING, SoundSource.PLAYERS, 1.0f, 0.85f);
        sp.displayClientMessage(Component.literal("Venom armed — strike an enemy or press [G] again for Stinger Lunge!").withStyle(ChatFormatting.YELLOW), true);
    }

    private static void venomStingerLunge(ServerPlayer sp, PlayerMiraculousState st) {
        st.setVenomArmedTicks(0);
        ServerLevel sl = sp.serverLevel();
        Vec3 look = sp.getLookAngle().normalize();
        sp.setDeltaMovement(look.scale(1.6).add(0, 0.18, 0));
        sp.hurtMarked = true;
        List<LivingEntity> foes = sl.getEntitiesOfClass(LivingEntity.class,
            new AABB(sp.position(), sp.position().add(look.scale(7.5))).inflate(2.2), e -> e.isAlive() && e != sp);
        foes.sort(Comparator.comparingDouble(e -> e.distanceToSqr(sp)));
        if (!foes.isEmpty()) {
            injectVenom(sp, st, foes.get(0));
        }
    }

    public static void injectVenom(ServerPlayer sp, PlayerMiraculousState st, LivingEntity target) {
        st.setVenomArmedTicks(0);
        ServerLevel sl = sp.serverLevel();
        MiraculousManager.freezeWithVenom(sl, target, 110); // 5.5s paralysis!
        target.hurt(sp.damageSources().playerAttack(sp), 7.0f);
        sl.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.8f);
        ModNetwork.sendShake(sp, 2.2f, 8, 0xFFE65C);
    }

    // --- 6. HAWK MOTH (BUTTERFLY) ---
    private static void butterflyDarkStep(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        Vec3 origin = sp.position();
        Vec3 look = sp.getLookAngle().normalize();
        sp.setDeltaMovement(look.scale(1.65).add(0, 0.52, 0));
        sp.hurtMarked = true;
        sp.invulnerableTime = 14;
        ModNetwork.broadcastVfx(sl, VfxType.SWARM_BUTTERFLY, origin.add(0, 1.1, 0), Vec3.ZERO, 3.6f, 0xC96BFF, 0x2B1040, 22);
        sl.playSound(null, sp.blockPosition(), SoundEvents.ALLAY_THROW, SoundSource.PLAYERS, 0.9f, 0.7f);
    }

    private static void butterflyAkumaSwarm(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        Vec3 eye = sp.getEyePosition();
        Vec3 look = sp.getLookAngle().normalize();
        Vec3 right = new Vec3(-look.z, 0, look.x);
        if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
        else right = right.normalize();
        for (int i = -2; i <= 2; i++) {
            Vec3 spawnPos = eye.add(right.scale(i * 0.45)).add(0, -0.1, 0);
            Vec3 dir = look.add(right.scale(i * 0.18)).add(0, 0.08 * Math.abs(i), 0);
            sl.addFreshEntity(new AkumaEntity(sl, sp, spawnPos, dir, i * 1.1f));
        }
        ModNetwork.broadcastVfx(sl, VfxType.SWARM_BUTTERFLY, eye.add(look), Vec3.ZERO, 2.8f, 0xC96BFF, 0x5A2E85, 18);
        sl.playSound(null, sp.blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.9f, 1.15f);
    }

    private static void butterflyEvilize(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        Vec3 c = sp.position();
        ModNetwork.sendCutscene(sp, MiraculousType.BUTTERFLY, 18, false, "Fly away, my little akuma!");
        ModNetwork.broadcastVfx(sl, VfxType.SWARM_BUTTERFLY, c.add(0, 1.6, 0), Vec3.ZERO, 9.5f, 0xC96BFF, 0x2B1040, 36);
        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, c.add(0, 0.4, 0), Vec3.ZERO, 13.0f, 0xC96BFF, 0x4B286D, 24);
        sl.playSound(null, sp.blockPosition(), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.PLAYERS, 1.0f, 0.85f);
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 180, 1));
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 140, 1));

        List<Mob> hostiles = sl.getEntitiesOfClass(Mob.class, sp.getBoundingBox().inflate(14.0), m -> m instanceof Enemy && m.isAlive());
        if (hostiles.size() >= 2) {
            // Turn up to 2 hostiles berserk against other hostiles!
            int turned = 0;
            for (Mob m : hostiles) {
                if (turned >= 2) break;
                Mob rival = hostiles.get((hostiles.indexOf(m) + 1) % hostiles.size());
                m.setTarget(rival);
                m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 240, 0));
                m.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 240, 1));
                ModNetwork.broadcastVfx(sl, VfxType.TETHER_LINE, sp.getEyePosition(), m.getEyePosition(), 0.22f, 0xC96BFF, 0xFF4FD8, 22);
                turned++;
            }
        } else {
            // Solo target / no rival: Scarlet-Butterfly life-draining maelstrom!
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(12.0), le -> le.isAlive() && le != sp)) {
                e.hurt(sp.damageSources().magic(), 14.0f);
                e.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
                sp.heal(3.0f);
                ModNetwork.broadcastVfx(sl, VfxType.ENERGY_PILLAR, e.position(), Vec3.ZERO, 1.8f, 0xC96BFF, 0x2B1040, 18);
            }
        }
        ModNetwork.sendShake(sp, 3.2f, 10, 0xC96BFF);
    }

    // --- 7. MAYURA (PEACOCK) ---
    private static void peacockFeatherVault(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        Vec3 flat = sp.getLookAngle().multiply(1, 0, 1);
        flat = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
        // Stylish backward/upward vault + forward crescent wave!
        sp.setDeltaMovement(flat.scale(-1.15).add(0, 0.72, 0));
        sp.hurtMarked = true;
        Vec3 wave = sp.position().add(flat.scale(3.4)).add(0, 1.2, 0);
        ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, wave, new Vec3(sp.getYRot(), 0, 0), 4.6f, 0x1CCAD8, 0xFF4FD8, 15);
        ModNetwork.broadcastVfx(sl, VfxType.SWARM_FEATHER, sp.position().add(0, 1.0, 0), Vec3.ZERO, 3.4f, 0x1CCAD8, 0xFF4FD8, 20);
        sl.playSound(null, sp.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.9f, 1.35f);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(wave, wave).inflate(3.8), le -> le.isAlive() && le != sp && !(le instanceof SentimonsterEntity))) {
            e.hurt(sp.damageSources().magic(), 7.5f);
            e.push(flat.x * 0.85, 0.35, flat.z * 0.85);
        }
    }

    private static void peacockAmokBarrage(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        Vec3 eye = sp.getEyePosition();
        Vec3 look = sp.getLookAngle().normalize();
        Vec3 right = new Vec3(-look.z, 0, look.x);
        if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
        else right = right.normalize();
        for (int i = -3; i <= 3; i++) {
            Vec3 dir = look.add(right.scale(i * 0.19));
            sl.addFreshEntity(new FeatherProjectileEntity(sl, sp, eye.add(0, -0.15, 0), dir, -i * 0.018));
        }
        sl.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.PLAYERS, 0.95f, 1.25f);
    }

    private static void peacockAmokize(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        // Release any older Senti-Guardian of this player first so one majestic guardian shines
        for (SentimonsterEntity old : sl.getEntitiesOfClass(SentimonsterEntity.class, sp.getBoundingBox().inflate(48.0), s -> s.isAlliedTo(sp))) {
            old.releaseAmok();
        }
        if (sp.isCrouching()) {
            sp.displayClientMessage(Component.literal("Amok released.").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            return;
        }
        ModNetwork.sendCutscene(sp, MiraculousType.PEACOCK, 18, false, "Receive this Amok!");
        Vec3 spawnPos = sp.position().add(sp.getLookAngle().multiply(1, 0, 1).normalize().scale(3.0));
        SentimonsterEntity.spawn(sl, sp, spawnPos);
        sl.playSound(null, sp.blockPosition(), SoundEvents.ALLAY_ITEM_GIVEN, SoundSource.PLAYERS, 1.0f, 0.85f);
        ModNetwork.sendShake(sp, 2.8f, 10, 0xFF4FD8);
    }

    // --- 8. RYUKO (DRAGON) ---
    private static void dragonElementalSurge(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        DragonStance stance = st.getDragonStance();
        Vec3 look = sp.getLookAngle().normalize();
        switch (stance) {
            case WIND -> {
                st.setWindFormTicks(44); // 2.2s soaring wind-cloud form!
                sl.playSound(null, sp.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.PLAYERS, 0.9f, 1.3f);
                ModNetwork.broadcastVfx(sl, VfxType.TORNADO_VORTEX, sp.position(), Vec3.ZERO, 3.2f, 0xD8F8FF, 0x5CE1E6, 20);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(4.5), le -> le.isAlive() && le != sp)) {
                    e.push(0, 0.82, 0);
                    e.hurt(sp.damageSources().magic(), 6.0f);
                }
            }
            case WATER -> {
                Vec3 flat = new Vec3(look.x, 0, look.z);
                flat = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
                sp.setDeltaMovement(flat.scale(1.65).add(0, 0.22, 0));
                sp.hurtMarked = true;
                sp.clearFire();
                sp.heal(3.0f);
                ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 0.8, 0), Vec3.ZERO, 5.2f, 0x38A3FF, 0x0066CC, 18);
                ModNetwork.broadcastVfx(sl, VfxType.HELIX_RIBBON, sp.position(), Vec3.ZERO, 2.6f, 0x38A3FF, 0xD8F8FF, 18);
                sl.playSound(null, sp.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 1.0f, 1.1f);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class,
                    new AABB(sp.position(), sp.position().add(flat.scale(8.5))).inflate(2.8), le -> le.isAlive() && le != sp)) {
                    e.hurt(sp.damageSources().magic(), 8.0f);
                    e.push(flat.x * 1.15, 0.38, flat.z * 1.15);
                }
            }
            case LIGHTNING -> {
                Vec3 start = sp.position();
                Vec3 end = start.add(look.scale(13.0));
                BlockHitResult hit = sl.clip(new ClipContext(sp.getEyePosition(), end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, sp));
                Vec3 dest = hit.getType() == HitResult.Type.BLOCK ? hit.getLocation().subtract(look.scale(0.8)) : end;
                sp.teleportTo(dest.x, dest.y, dest.z);
                sp.fallDistance = 0f;
                ModNetwork.broadcastVfx(sl, VfxType.LIGHTNING_BOLT, start.add(0, 1.0, 0), dest.add(0, 1.0, 0), 0.36f, 0xFFE866, 0xFFFFFF, 14);
                sl.playSound(null, sp.blockPosition(), SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 0.85f, 1.45f);
                ModNetwork.sendShake(sp, 2.8f, 8, 0xFFE866);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(start, dest).inflate(2.2), le -> le.isAlive() && le != sp)) {
                    e.hurt(sp.damageSources().lightningBolt(), 10.5f);
                }
            }
        }
    }

    private static void dragonShiftStance(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        DragonStance next = st.getDragonStance().next();
        st.setDragonStance(next);
        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 1.0, 0), Vec3.ZERO, 4.8f, next.getPrimaryColor(), next.getSecondaryColor(), 16);
        sl.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.1f + next.getIndex() * 0.25f);
        sp.displayClientMessage(Component.literal(next.getDisplayName() + "!").withStyle(ChatFormatting.GOLD), true);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(4.4), le -> le.isAlive() && le != sp)) {
            e.hurt(sp.damageSources().magic(), 4.0f);
            if (next == DragonStance.WIND) e.push(0, 0.55, 0);
            else if (next == DragonStance.WATER) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
            else e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0));
        }
        if (next == DragonStance.WATER) sp.heal(2.0f);
    }

    private static void dragonTriTempest(ServerPlayer sp, ServerLevel sl, PlayerMiraculousState st) {
        st.setTempestTicks(64); // 3.2s storm (8 waves)
        ModNetwork.sendCutscene(sp, MiraculousType.DRAGON, 20, false, "Wind! Water! Lightning!");
        ModNetwork.broadcastVfx(sl, VfxType.TORNADO_VORTEX, sp.position(), Vec3.ZERO, 6.8f, 0xD8F8FF, 0x38A3FF, 28);
        sl.playSound(null, sp.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 0.7f, 1.15f);
    }
}
