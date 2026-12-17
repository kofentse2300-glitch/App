package com.toonphysics.core;

import com.toonphysics.ToonConfig;
import com.toonphysics.item.GiantMalletItem;
import com.toonphysics.network.CameraKickS2CPacket;
import com.toonphysics.network.SyncCartoonStateS2CPacket;
import com.toonphysics.network.ToonNetwork;
import com.toonphysics.registry.ModItems;
import com.toonphysics.registry.ModParticles;
import com.toonphysics.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central server-side cartoon physics engine:
 *  - Volume-preserving squash & stretch impulses
 *  - Midair Coyote-Time suspension (walk off ledge -> hang -> gulp -> slide-whistle fall)
 *  - Spinning wheel-leg sprint peel-out & dust clouds
 *  - Hammerspace pocket mallet pull/stow (safe NBT backup so items are never lost)
 *  - Giant mallet overhead slam & pancake mob squashing with orbiting dizzy stars
 *  - Custom Cartoon Pocket Studio gravity/bounce/speed physics
 */
public final class CartoonPhysicsManager {
    private static final String HAMMERSPACE_TAG = "toonphysics_hammerspace_saved";
    private static final String HAMMERSPACE_SLOT_TAG = "toonphysics_hammerspace_slot";
    private static final String MALLET_POCKET_MARKER = "toonphysics_from_pocket";

    private static final Map<Integer, EntityCartoonState> STATES = new ConcurrentHashMap<>();

    private CartoonPhysicsManager() {}

    public static EntityCartoonState getState(Entity entity) {
        return STATES.computeIfAbsent(entity.getId(), k -> new EntityCartoonState());
    }

    public static EntityCartoonState peekState(int entityId) {
        return STATES.get(entityId);
    }

    public static void remove(int entityId) {
        STATES.remove(entityId);
    }

    public static void clearAll() {
        STATES.clear();
    }

    /** Safely pulls the Giant Mallet from thin air or stows it back, restoring the exact previous item. */
    public static boolean togglePocketMallet(ServerPlayer player) {
        CompoundTag pdata = player.getPersistentData();
        ItemStack held = player.getMainHandItem();
        ServerLevel level = player.serverLevel();
        EntityCartoonState st = getState(player);

        // If currently holding a pocket-pulled mallet -> stow it and restore exact saved stack
        if (held.getItem() instanceof GiantMalletItem && held.hasTag() && held.getTag().getBoolean(MALLET_POCKET_MARKER)) {
            ItemStack restored = pdata.contains(HAMMERSPACE_TAG)
                    ? ItemStack.of(pdata.getCompound(HAMMERSPACE_TAG))
                    : ItemStack.EMPTY;
            pdata.remove(HAMMERSPACE_TAG);
            pdata.remove(HAMMERSPACE_SLOT_TAG);
            player.setItemInHand(InteractionHand.MAIN_HAND, restored);
            level.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                    ModSounds.MALLET_POP.get(), SoundSource.PLAYERS, 0.85F, 0.78F);
            level.sendParticles(ModParticles.TOON_DUST.get(),
                    player.getX(), player.getY() + 1.1, player.getZ(), 6, 0.3, 0.25, 0.3, 0.06);
            st.impulseScale(-2.4F, 0.88F);
            syncState(player, st);
            return false;
        }

        // Save current main-hand item (unless a leftover pocket backup exists — return leftover first)
        if (pdata.contains(HAMMERSPACE_TAG)) {
            ItemStack old = ItemStack.of(pdata.getCompound(HAMMERSPACE_TAG));
            if (!old.isEmpty()) {
                player.getInventory().placeItemBackInInventory(old);
            }
            pdata.remove(HAMMERSPACE_TAG);
        }
        if (!held.isEmpty()) {
            pdata.put(HAMMERSPACE_TAG, held.save(new CompoundTag()));
            pdata.putInt(HAMMERSPACE_SLOT_TAG, player.getInventory().selected);
        }

        ItemStack mallet = new ItemStack(ModItems.GIANT_MALLET.get());
        mallet.getOrCreateTag().putBoolean(MALLET_POCKET_MARKER, true);
        player.setItemInHand(InteractionHand.MAIN_HAND, mallet);

        st.malletPopTicks = 12;
        st.impulseScale(4.6F, 1.32F);
        level.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                ModSounds.MALLET_POP.get(), SoundSource.PLAYERS, 1.0F, 1.18F);
        level.sendParticles(ModParticles.TOON_DUST.get(),
                player.getX(), player.getY() + 1.1, player.getZ(), 8, 0.4, 0.35, 0.4, 0.08);
        level.sendParticles(ModParticles.TOON_STAR.get(),
                player.getX(), player.getY() + 1.4, player.getZ(), 4, 0.3, 0.3, 0.3, 0.1);
        syncState(player, st);
        return true;
    }

    /** Restores any tucked hammerspace item on logout/death so nothing is ever lost. */
    public static void restorePocketBackupIfAny(ServerPlayer player) {
        CompoundTag pdata = player.getPersistentData();
        // Remove any pocket-marker mallets in inventory first
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.getItem() instanceof GiantMalletItem && s.hasTag() && s.getTag().getBoolean(MALLET_POCKET_MARKER)) {
                player.getInventory().setItem(i, ItemStack.EMPTY);
            }
        }
        if (pdata.contains(HAMMERSPACE_TAG)) {
            ItemStack saved = ItemStack.of(pdata.getCompound(HAMMERSPACE_TAG));
            pdata.remove(HAMMERSPACE_TAG);
            pdata.remove(HAMMERSPACE_SLOT_TAG);
            if (!saved.isEmpty()) {
                player.getInventory().placeItemBackInInventory(saved);
            }
        }
    }

    public static void triggerMalletSlam(ServerPlayer player) {
        EntityCartoonState st = getState(player);
        if (st.slamCooldown > 0 || st.malletSlamTicks > 0) return;
        st.malletSlamTicks = 14; // impact fires at tick 6
        st.slamCooldown = ToonConfig.MALLET_SLAM_COOLDOWN.get();
        st.impulseScale(4.2F, 1.38F);
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY() + 1.2, player.getZ(),
                ModSounds.MALLET_WHOOSH.get(), SoundSource.PLAYERS, 1.0F, 0.85F);
        syncState(player, st);
    }

    public static int executeMalletSlamImpact(ServerLevel level, LivingEntity attacker, Vec3 impactCenter) {
        double radius = ToonConfig.MALLET_SLAM_RADIUS.get();
        float dmg = ToonConfig.MALLET_SLAM_DAMAGE.get().floatValue();
        int squashTicks = ToonConfig.MALLET_SQUASH_TICKS.get();

        AABB area = new AABB(impactCenter, impactCenter).inflate(radius, 2.2, radius);
        int hits = 0;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e.isAlive() && e != attacker && e.position().distanceToSqr(impactCenter) <= radius * radius)) {
            target.hurt(attacker instanceof Player p
                    ? level.damageSources().playerAttack(p)
                    : level.damageSources().mobAttack(attacker), dmg);
            squashEntity(level, target, squashTicks, true);
            Vec3 away = target.position().subtract(impactCenter).multiply(1, 0, 1);
            if (away.lengthSqr() > 1e-4) away = away.normalize().scale(0.55);
            target.setDeltaMovement(away.x, 0.14, away.z);
            target.hurtMarked = true;
            hits++;
        }

        EntityCartoonState ast = getState(attacker);
        ast.impulseScale(-6.2F, 0.58F);
        syncState(attacker, ast);

        // Layered comic VFX: flash POW + ring + stars + billowy dust
        level.sendParticles(ModParticles.TOON_POW.get(), impactCenter.x, impactCenter.y + 0.6, impactCenter.z, 6, 0.45, 0.25, 0.45, 0.12);
        level.sendParticles(ModParticles.TOON_RING.get(), impactCenter.x, impactCenter.y + 0.2, impactCenter.z, 3, 0.2, 0.05, 0.2, 0.02);
        level.sendParticles(ModParticles.TOON_STAR.get(), impactCenter.x, impactCenter.y + 0.9, impactCenter.z, 14, radius * 0.45, 0.5, radius * 0.45, 0.18);
        level.sendParticles(ModParticles.TOON_DUST.get(), impactCenter.x, impactCenter.y + 0.3, impactCenter.z, 18, radius * 0.55, 0.25, radius * 0.55, 0.12);
        level.playSound(null, impactCenter.x, impactCenter.y + 0.5, impactCenter.z,
                ModSounds.MALLET_BONK.get(), SoundSource.PLAYERS, 1.35F, 0.88F);

        if (attacker instanceof ServerPlayer sp) {
            ToonNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new CameraKickS2CPacket(0.65F, 7));
        }
        return hits;
    }

    public static void squashEntity(ServerLevel level, LivingEntity target, int durationTicks, boolean spawnStars) {
        EntityCartoonState st = getState(target);
        st.squashedTicks = Math.max(st.squashedTicks, durationTicks);
        st.scaleY = 0.14F;
        st.scaleYVel = -4.5F;
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Math.min(durationTicks, 80), 2, false, false));
        target.refreshDimensions();
        if (spawnStars) {
            level.sendParticles(ModParticles.TOON_STAR.get(),
                    target.getX(), target.getY() + 0.65, target.getZ(), 10, 0.45, 0.35, 0.45, 0.14);
            level.sendParticles(ModParticles.TOON_POW.get(),
                    target.getX(), target.getY() + 0.5, target.getZ(), 3, 0.2, 0.15, 0.2, 0.05);
            level.playSound(null, target.getX(), target.getY() + 0.5, target.getZ(),
                    ModSounds.DIZZY_STARS.get(), SoundSource.HOSTILE, 0.8F, 1.05F);
        }
        syncState(target, st);
    }

    public static void triggerZAbility(ServerPlayer player) {
        EntityCartoonState st = getState(player);
        ServerLevel level = player.serverLevel();
        if (player.isCrouching()) {
            // Voluntary pancake squash dodge (lets you slip under 1-block gaps!)
            if (st.selfSquashTicks > 0) {
                st.selfSquashTicks = 0;
                st.impulseScale(5.5F, 1.32F);
                level.playSound(null, player.getX(), player.getY() + 0.6, player.getZ(),
                        ModSounds.SQUASH_INFLATE.get(), SoundSource.PLAYERS, 0.9F, 1.2F);
            } else {
                st.selfSquashTicks = 90;
                st.scaleY = 0.16F;
                level.playSound(null, player.getX(), player.getY() + 0.6, player.getZ(),
                        ModSounds.MALLET_BONK.get(), SoundSource.PLAYERS, 0.65F, 1.45F);
            }
            player.refreshDimensions();
            syncState(player, st);
            return;
        }
        if (player.onGround()) {
            // Elastic cartoon Boing super-jump!
            if (st.boingCooldown > 0) return;
            st.boingCooldown = ToonConfig.BOING_COOLDOWN.get();
            float jumpMult = st.activePocketMode.jumpScale;
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x * 1.22, 0.86 * jumpMult, v.z * 1.22);
            player.hurtMarked = true;
            st.impulseScale(7.5F, 1.65F);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.BOING.get(), SoundSource.PLAYERS, 1.05F, 1.05F);
            level.sendParticles(ModParticles.TOON_RING.get(), player.getX(), player.getY() + 0.15, player.getZ(), 2, 0.1, 0.02, 0.1, 0.01);
            level.sendParticles(ModParticles.TOON_DUST.get(), player.getX(), player.getY() + 0.2, player.getZ(), 8, 0.4, 0.1, 0.4, 0.08);
            syncState(player, st);
        } else {
            // Manual midair Coyote-Time suspension (once per jump!)
            if (st.coyoteTriggered || st.isSuspended()) return;
            st.coyoteTriggered = true;
            st.coyoteTicksLeft = ToonConfig.COYOTE_HANG_TICKS.get() + st.activePocketMode.extraCoyoteTicks;
            st.wheelSpinTicks = Math.max(st.wheelSpinTicks, st.coyoteTicksLeft);
            st.impulseScale(2.2F, 1.15F);
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x, 0.02, v.z);
            player.fallDistance = 0.0F;
            player.hurtMarked = true;
            level.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                    ModSounds.COYOTE_GULP.get(), SoundSource.PLAYERS, 0.85F, 1.15F);
            level.sendParticles(ModParticles.TOON_SWEAT.get(), player.getX(), player.getY() + 2.0, player.getZ(), 2, 0.3, 0.15, 0.3, 0.05);
            syncState(player, st);
        }
    }

    public static void triggerRugPullAbility(ServerPlayer player, boolean restoreInstead) {
        ServerLevel level = player.serverLevel();
        if (restoreInstead) {
            int restored = RugPullManager.restoreLatest(level);
            player.displayClientMessage(Component.literal(
                    restored > 0 ? "Snapped back " + restored + " pulled blocks!" : "No recent rug pull to restore."), true);
            return;
        }
        EntityCartoonState st = getState(player);
        if (st.rugPullCooldown > 0) return;
        st.rugPullCooldown = ToonConfig.RUG_PULL_COOLDOWN.get();
        st.rugPullTicks = 12;
        st.impulseScale(-4.2F, 0.72F);
        Direction forward = player.getDirection();
        BlockPos start = player.blockPosition().below().relative(forward, 1);
        if (level.getBlockState(start).isAir()) {
            start = start.below();
        }
        RugPullManager.startRugPull(level, player, start, forward);
        ToonNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new CameraKickS2CPacket(0.42F, 6));
        syncState(player, st);
    }

    public static void tickServerPlayer(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) return;
        ServerLevel level = player.serverLevel();
        EntityCartoonState st = getState(player);
        boolean dirty = false;

        if (st.boingCooldown > 0) st.boingCooldown--;
        if (st.rugPullCooldown > 0) st.rugPullCooldown--;
        if (st.slamCooldown > 0) st.slamCooldown--;
        if (st.malletPopTicks > 0) { st.malletPopTicks--; dirty = true; }
        if (st.rugPullTicks > 0) { st.rugPullTicks--; dirty = true; }

        // Mallet slam impact fires exactly on wind-up snap tick 6
        if (st.malletSlamTicks > 0) {
            st.malletSlamTicks--;
            if (st.malletSlamTicks == 6) {
                Vec3 look = player.getLookAngle().multiply(1, 0, 1);
                if (look.lengthSqr() < 1e-4) look = new Vec3(0, 0, 1);
                Vec3 impact = player.position().add(look.normalize().scale(2.45));
                executeMalletSlamImpact(level, player, impact);
            }
            dirty = true;
        }

        // Active Cartoon Pocket Studio custom physics
        PocketPhysicsMode zone = ToonStudioSavedData.get(level.getServer())
                .physicsModeAt(level.dimension().location().toString(), player.getX(), player.getY() + 0.5, player.getZ());
        if (zone != st.activePocketMode) {
            st.activePocketMode = zone;
            dirty = true;
            if (zone != PocketPhysicsMode.NORMAL) {
                player.displayClientMessage(Component.literal("Entered Cartoon Studio: " + zone.label), true);
            }
        }
        applyPocketPhysics(level, player, st, zone);

        // Coyote-Time suspension when walking off a ledge (not flying, not swimming, not jumping upward)
        dirty |= tickCoyoteTime(level, player, st, player.getAbilities().flying);

        // Wheel-leg sprinting peel-out & dust clouds
        boolean sprintingFast = ToonConfig.WHEEL_LEGS_ENABLED.get()
                && player.isSprinting() && !player.isInWater() && !player.getAbilities().flying;
        if (sprintingFast && !st.wasSprinting && player.onGround()) {
            st.peelOutTicks = 4;
            st.impulseScale(-2.0F, 0.86F);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.WHEEL_SPIN.get(), SoundSource.PLAYERS, 0.65F, 1.15F);
            level.sendParticles(ModParticles.TOON_DUST.get(),
                    player.getX(), player.getY() + 0.25, player.getZ(), 7, 0.35, 0.12, 0.35, 0.08);
            dirty = true;
        }
        st.wasSprinting = sprintingFast;
        if (sprintingFast) {
            st.wheelSpinTicks = 6;
            if (player.onGround()) {
                double boost = ToonConfig.WHEEL_SPEED_BOOST.get() * (st.peelOutTicks > 0 ? 1.8 : 1.0);
                Vec3 fwd = player.getLookAngle().multiply(1, 0, 1);
                if (fwd.lengthSqr() > 1e-4 && boost > 0) {
                    player.setDeltaMovement(player.getDeltaMovement().add(fwd.normalize().scale(boost)));
                }
                if (player.tickCount % 3 == 0) {
                    Vec3 back = player.getLookAngle().multiply(-0.45, 0, -0.45);
                    level.sendParticles(ModParticles.TOON_DUST.get(),
                            player.getX() + back.x, player.getY() + 0.2, player.getZ() + back.z,
                            1, 0.12, 0.08, 0.12, 0.02);
                }
            }
            if (player.tickCount % 4 == 0) dirty = true;
        } else if (st.wheelSpinTicks > 0) {
            st.wheelSpinTicks--;
            if (st.wheelSpinTicks == 0) dirty = true;
        }
        if (st.peelOutTicks > 0) st.peelOutTicks--;

        dirty |= tickSquashTimers(level, player, st);
        dirty |= tickLandingSquash(level, player, st);

        st.stepSpring(210.0F, 10.5F, 0.05F);
        st.wasOnGround = player.onGround();
        st.lastVy = player.getDeltaMovement().y;

        if (dirty || (player.tickCount % 15 == 0 && (st.isPancaked() || st.isSuspended() || st.wheelSpinTicks > 0))) {
            syncState(player, st);
        }
    }

    public static void tickTrackedLivingEntities(ServerLevel level) {
        Iterator<Map.Entry<Integer, EntityCartoonState>> it = STATES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, EntityCartoonState> e = it.next();
            Entity ent = level.getEntity(e.getKey());
            if (ent == null || ent instanceof Player) continue;
            if (!ent.isAlive() || !(ent instanceof LivingEntity living)) {
                if (ent != null && !ent.isAlive()) it.remove();
                continue;
            }
            EntityCartoonState st = e.getValue();
            boolean dirty = tickCoyoteTime(level, living, st, false);
            dirty |= tickSquashTimers(level, living, st);
            st.stepSpring(210.0F, 10.5F, 0.05F);
            st.wasOnGround = living.onGround();
            st.lastVy = living.getDeltaMovement().y;

            if (dirty) syncState(living, st);
            if (!st.isPancaked() && !st.isSuspended() && Math.abs(st.scaleY - 1.0F) < 0.02F && Math.abs(st.scaleYVel) < 0.02F) {
                it.remove();
            }
        }
    }

    private static boolean tickCoyoteTime(ServerLevel level, LivingEntity entity, EntityCartoonState st, boolean isFlying) {
        boolean dirty = false;
        if (entity.onGround() || entity.isInWater() || entity.onClimbable() || isFlying) {
            if (st.coyoteTicksLeft > 0 || st.coyoteGulpTicks > 0) {
                st.coyoteTicksLeft = 0;
                st.coyoteGulpTicks = 0;
                dirty = true;
            }
            st.coyoteTriggered = false;
            return dirty;
        }

        // Just walked/ran horizontally off a ledge (not jumping strongly upward)
        if (st.wasOnGround && !st.coyoteTriggered && entity.getDeltaMovement().y <= 0.05
                && !entity.isCrouching() && hasDropBelow(level, entity.blockPosition(), 3)) {
            int hang = ToonConfig.COYOTE_HANG_TICKS.get() + st.activePocketMode.extraCoyoteTicks;
            if (hang > 0) {
                st.coyoteTicksLeft = hang;
                st.coyoteTriggered = true;
                st.wheelSpinTicks = Math.max(st.wheelSpinTicks, hang);
                level.sendParticles(ModParticles.TOON_SWEAT.get(),
                        entity.getX(), entity.getY() + entity.getBbHeight() + 0.25, entity.getZ(),
                        2, 0.25, 0.15, 0.25, 0.04);
                dirty = true;
            }
        }

        if (st.coyoteTicksLeft > 0) {
            st.coyoteTicksLeft--;
            // Cancel immediately if player looks straight down ("notices the drop!") or crouches
            boolean lookedDown = entity instanceof Player && (entity.getXRot() > 62.0F || entity.isCrouching());
            Vec3 v = entity.getDeltaMovement();
            double hover = Math.sin(entity.tickCount * 0.9) * 0.012;
            entity.setDeltaMovement(v.x, hover, v.z);
            entity.fallDistance = 0.0F;
            entity.hurtMarked = true;
            if (entity.tickCount % 4 == 0) {
                level.sendParticles(ModParticles.TOON_DUST.get(),
                        entity.getX(), entity.getY() + 0.1, entity.getZ(), 1, 0.2, 0.05, 0.2, 0.01);
            }
            if (st.coyoteTicksLeft == 0 || lookedDown) {
                st.coyoteTicksLeft = 0;
                st.coyoteGulpTicks = ToonConfig.COYOTE_GULP_TICKS.get();
                st.impulseScale(5.0F, 1.48F);
                level.playSound(null, entity.getX(), entity.getY() + 1.0, entity.getZ(),
                        ModSounds.COYOTE_GULP.get(), SoundSource.PLAYERS, 0.9F, 1.25F);
                level.sendParticles(ModParticles.TOON_SWEAT.get(),
                        entity.getX(), entity.getY() + entity.getBbHeight() + 0.35, entity.getZ(),
                        4, 0.3, 0.2, 0.3, 0.08);
                dirty = true;
            }
        } else if (st.coyoteGulpTicks > 0) {
            st.coyoteGulpTicks--;
            entity.setDeltaMovement(0.0, 0.0, 0.0);
            entity.fallDistance = 0.0F;
            entity.hurtMarked = true;
            if (st.coyoteGulpTicks == 0) {
                // Plummet with classic slide whistle!
                entity.setDeltaMovement(0.0, -0.52, 0.0);
                entity.hurtMarked = true;
                level.playSound(null, entity.getX(), entity.getY() + 1.0, entity.getZ(),
                        ModSounds.SLIDE_WHISTLE_DOWN.get(), SoundSource.PLAYERS, 0.95F, 1.05F);
                dirty = true;
            }
        }
        return dirty;
    }

    private static boolean hasDropBelow(ServerLevel level, BlockPos pos, int minBlocks) {
        for (int i = 1; i <= minBlocks; i++) {
            if (!level.getBlockState(pos.below(i)).getCollisionShape(level, pos.below(i)).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static boolean tickSquashTimers(ServerLevel level, LivingEntity entity, EntityCartoonState st) {
        boolean dirty = false;
        if (st.squashedTicks > 0) {
            st.squashedTicks--;
            if (entity.tickCount % 6 == 0) {
                double ang = entity.tickCount * 0.55;
                level.sendParticles(ModParticles.TOON_STAR.get(),
                        entity.getX() + Math.cos(ang) * 0.65,
                        entity.getY() + 0.72,
                        entity.getZ() + Math.sin(ang) * 0.65,
                        1, 0.02, 0.02, 0.02, 0.01);
            }
            if (st.squashedTicks == 0) {
                st.scaleY = 1.0F;
                st.scaleYVel = 6.2F;
                entity.refreshDimensions();
                level.playSound(null, entity.getX(), entity.getY() + 0.5, entity.getZ(),
                        ModSounds.SQUASH_INFLATE.get(), SoundSource.NEUTRAL, 0.85F, 1.15F);
                dirty = true;
            }
        }
        if (st.selfSquashTicks > 0) {
            st.selfSquashTicks--;
            if (st.selfSquashTicks == 0) {
                st.scaleY = 1.0F;
                st.scaleYVel = 5.5F;
                entity.refreshDimensions();
                dirty = true;
            }
        }
        return dirty;
    }

    private static boolean tickLandingSquash(ServerLevel level, ServerPlayer player, EntityCartoonState st) {
        if (!st.wasOnGround && player.onGround() && st.lastVy < -0.35) {
            float impact = CartoonMath.clamp((float) -st.lastVy, 0.35F, 1.6F);
            st.impulseScale(-impact * 5.2F, CartoonMath.clamp(1.0F - impact * 0.42F, 0.32F, 0.85F));
            if (impact > 0.78F) {
                level.sendParticles(ModParticles.TOON_DUST.get(),
                        player.getX(), player.getY() + 0.15, player.getZ(), 10, 0.5, 0.1, 0.5, 0.1);
                level.sendParticles(ModParticles.TOON_STAR.get(),
                        player.getX(), player.getY() + 0.5, player.getZ(), 5, 0.4, 0.25, 0.4, 0.12);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        ModSounds.MALLET_BONK.get(), SoundSource.PLAYERS, 0.75F, 0.72F);
                // Rebound bounce in bouncy pocket studio
                if (st.activePocketMode.restitution > 0.2F && !player.isCrouching()) {
                    double bounceVy = Math.min(1.15, -st.lastVy * st.activePocketMode.restitution);
                    player.setDeltaMovement(player.getDeltaMovement().x, bounceVy, player.getDeltaMovement().z);
                    player.hurtMarked = true;
                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            ModSounds.BOING.get(), SoundSource.PLAYERS, 0.9F, 1.15F);
                }
            }
            return true;
        }
        return false;
    }

    private static void applyPocketPhysics(ServerLevel level, ServerPlayer player, EntityCartoonState st, PocketPhysicsMode mode) {
        if (mode == PocketPhysicsMode.NORMAL || player.getAbilities().flying) return;
        Vec3 v = player.getDeltaMovement();
        // Counteract fraction of vanilla 0.08 gravity per tick while airborne
        if (!player.onGround() && !st.isSuspended()) {
            double counter = 0.08 * (1.0 - mode.gravityScale);
            player.setDeltaMovement(v.x, v.y + counter, v.z);
            player.fallDistance = 0.0F;
        }
        // Subtle floating ink motes inside the studio
        if (player.tickCount % 6 == 0) {
            level.sendParticles(ModParticles.TOON_INK.get(),
                    player.getX() + (level.random.nextDouble() - 0.5) * 6.0,
                    player.getY() + 1.0 + level.random.nextDouble() * 3.0,
                    player.getZ() + (level.random.nextDouble() - 0.5) * 6.0,
                    1, 0.02, 0.03, 0.02, 0.01);
        }
    }

    public static void syncState(LivingEntity entity, EntityCartoonState st) {
        if (entity.level().isClientSide) return;
        SyncCartoonStateS2CPacket pkt = new SyncCartoonStateS2CPacket(
                entity.getId(), st.scaleY, st.scaleYVel,
                st.coyoteTicksLeft, st.coyoteGulpTicks,
                st.squashedTicks, st.selfSquashTicks,
                st.wheelSpinTicks, st.malletPopTicks, st.malletSlamTicks, st.rugPullTicks,
                st.activePocketMode.ordinal()
        );
        ToonNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), pkt);
    }
}
