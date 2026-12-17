package com.toonphysics.core;

import com.toonphysics.ToonConfig;
import com.toonphysics.item.GiantMalletItem;
import com.toonphysics.network.CameraKickS2CPacket;
import com.toonphysics.network.ComicPopS2CPacket;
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
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central v2.0 server-side cartoon physics engine:
 *  - Real displacement velocity tracking for ServerPlayers (since MC leaves ServerPlayer deltaMovement at 0)
 *  - Blazing Roadrunner wheel-leg sprint (transient AttributeModifier) + skid-stop
 *  - Automatic Coyote-Time midair run -> YIKES! gulp freeze -> slide-whistle plummet -> rubber bounce!
 *  - Super Boing (1-2-3 rising chain), Midair Meteor Air-Stomp, Goomba head-bounce, Shift+Z squish
 *  - Hammerspace Giant Mallet: Home-Run Pinwheel Whack & Hold-to-Charge GIGA-Mallet Pancake Slam
 *  - Pinball / rubber-bounce / domino-bowling / vertical WALL-SPLAT sticker physics for launched mobs!
 *  - 3D comic word-pops, oriented shockwave rings, smear arcs, and FOV/camera kicks
 */
public final class CartoonPhysicsManager {
    private static final String HAMMERSPACE_TAG = "toonphysics_hammerspace_saved";
    private static final String HAMMERSPACE_SLOT_TAG = "toonphysics_hammerspace_slot";
    private static final String MALLET_POCKET_MARKER = "toonphysics_from_pocket";
    private static final UUID WHEEL_SPEED_UUID = UUID.fromString("9b2c1f40-7d6a-4c9b-8e21-5a4b3c2d1e0f");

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

    public static void sendWord(ServerLevel level, double x, double y, double z, int wordId, float scale) {
        sendFxNear(level, x, y, z, ComicPopS2CPacket.word(x, y, z, wordId, scale));
    }

    public static void sendRing(ServerLevel level, double x, double y, double z,
                                float nx, float ny, float nz, float maxRadius, int argb, int life) {
        sendFxNear(level, x, y, z, ComicPopS2CPacket.ring(x, y, z, nx, ny, nz, maxRadius, argb, life));
    }

    public static void sendSmear(ServerLevel level, double x, double y, double z,
                                 float yawDeg, float radius, boolean horizontal, int argb, int life) {
        sendFxNear(level, x, y, z, ComicPopS2CPacket.smear(x, y, z, yawDeg, radius, horizontal, argb, life));
    }

    private static void sendFxNear(ServerLevel level, double x, double y, double z, ComicPopS2CPacket pkt) {
        ToonNetwork.CHANNEL.send(PacketDistributor.NEAR.with(() ->
                new PacketDistributor.TargetPoint(x, y, z, 64.0, level.dimension())), pkt);
    }

    public static void sendCameraKick(ServerPlayer sp, float intensity, int ticks, float fovPunch, int flashTicks) {
        ToonNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                new CameraKickS2CPacket(intensity, ticks, fovPunch, flashTicks));
    }

    /** Safely pulls the Giant Mallet from thin air or stows it back, restoring the exact previous item. */
    public static boolean togglePocketMallet(ServerPlayer player) {
        CompoundTag pdata = player.getPersistentData();
        ItemStack held = player.getMainHandItem();
        ServerLevel level = player.serverLevel();
        EntityCartoonState st = getState(player);

        if (held.getItem() instanceof GiantMalletItem && held.hasTag() && held.getTag().getBoolean(MALLET_POCKET_MARKER)) {
            ItemStack restored = pdata.contains(HAMMERSPACE_TAG)
                    ? ItemStack.of(pdata.getCompound(HAMMERSPACE_TAG))
                    : ItemStack.EMPTY;
            pdata.remove(HAMMERSPACE_TAG);
            pdata.remove(HAMMERSPACE_SLOT_TAG);
            player.setItemInHand(InteractionHand.MAIN_HAND, restored);
            level.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                    ModSounds.MALLET_POP.get(), SoundSource.PLAYERS, 0.9F, 0.75F);
            level.sendParticles(ModParticles.TOON_DUST.get(),
                    player.getX(), player.getY() + 1.1, player.getZ(), 10, 0.38, 0.3, 0.38, 0.08);
            st.impulseScale(-3.6F, 0.80F);
            syncState(player, st);
            return false;
        }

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
        st.impulseScale(6.2F, 1.48F);
        level.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                ModSounds.MALLET_POP.get(), SoundSource.PLAYERS, 1.1F, 1.25F);
        level.sendParticles(ModParticles.TOON_DUST.get(),
                player.getX(), player.getY() + 1.1, player.getZ(), 12, 0.45, 0.38, 0.45, 0.10);
        level.sendParticles(ModParticles.TOON_STAR.get(),
                player.getX(), player.getY() + 1.5, player.getZ(), 8, 0.38, 0.35, 0.38, 0.14);
        sendWord(level, player.getX(), player.getY() + 2.4, player.getZ(), ComicWord.ZIP, 0.9F);
        sendCameraKick(player, 0.25F, 5, 6.0F, 0);
        syncState(player, st);
        return true;
    }

    public static void restorePocketBackupIfAny(ServerPlayer player) {
        CompoundTag pdata = player.getPersistentData();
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
        AttributeInstance attr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (attr != null) attr.removeModifier(WHEEL_SPEED_UUID);
    }

    /** Left-click HOME-RUN PINWHEEL WHACK! Sends mobs tumbling, bouncing, bowling dominoes & splatting walls! */
    public static void executeMalletHomeRun(ServerLevel level, LivingEntity attacker, LivingEntity target) {
        float dmg = ToonConfig.MALLET_DAMAGE.get().floatValue();
        target.invulnerableTime = 0;
        target.hurt(attacker instanceof Player p
                ? level.damageSources().playerAttack(p)
                : level.damageSources().mobAttack(attacker), dmg);

        Vec3 dir = attacker.getLookAngle().multiply(1, 0, 1);
        if (dir.lengthSqr() < 1e-4) dir = target.position().subtract(attacker.position()).multiply(1, 0, 1);
        if (dir.lengthSqr() < 1e-4) dir = new Vec3(0, 0, 1);
        dir = dir.normalize();

        launchPinwheel(level, target, dir.scale(1.82).add(0, 0.88, 0), 56, 4);

        // Wide horizontal smear crescent + comic POW!/WHAM! pop
        int word = level.random.nextBoolean() ? ComicWord.POW : ComicWord.WHAM;
        sendWord(level, target.getX(), target.getY() + target.getBbHeight() + 0.55, target.getZ(), word, 1.38F);
        sendRing(level, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                (float) -dir.x, 0, (float) -dir.z, 2.2F, 0xFFFFD84D, 10);
        sendSmear(level, attacker.getX(), attacker.getY() + 1.18, attacker.getZ(),
                attacker.getYRot(), 3.2F, true, 0xFFFFC11E, 6);

        level.sendParticles(ModParticles.TOON_STAR.get(),
                target.getX(), target.getY() + 0.9, target.getZ(), 14, 0.45, 0.4, 0.45, 0.22);
        level.sendParticles(ModParticles.TOON_POW.get(),
                target.getX(), target.getY() + 0.9, target.getZ(), 5, 0.3, 0.3, 0.3, 0.10);
        level.playSound(null, target.getX(), target.getY() + 0.8, target.getZ(),
                ModSounds.MALLET_BONK.get(), SoundSource.PLAYERS, 1.35F, 1.12F);
        level.playSound(null, target.getX(), target.getY() + 0.8, target.getZ(),
                ModSounds.PINWHEEL_WHOOSH.get(), SoundSource.PLAYERS, 1.05F, 1.05F);

        EntityCartoonState ast = getState(attacker);
        ast.malletWhackTicks = 8;
        ast.impulseScale(-4.6F, 0.72F);
        syncState(attacker, ast);
        if (attacker instanceof ServerPlayer sp) {
            sendCameraKick(sp, 0.72F, 7, 11.0F, 2);
        }
    }

    /** Launches any living entity into spinning rubber-ball pinwheel flight (bounces & splats on walls!). */
    public static void launchPinwheel(ServerLevel level, LivingEntity target, Vec3 velocity, int ticks, int bounces) {
        EntityCartoonState st = getState(target);
        st.squashedTicks = 0;
        st.wallSplatTicks = 0;
        st.pinwheelTicks = Math.max(st.pinwheelTicks, ticks);
        st.bounceCharges = Math.max(st.bounceCharges, bounces);
        st.spinVelX = 36.0F + level.random.nextFloat() * 18.0F;
        st.spinVelZ = (level.random.nextBoolean() ? 1 : -1) * (20.0F + level.random.nextFloat() * 14.0F);
        st.lastVx = velocity.x;
        st.lastVy = velocity.y;
        st.lastVz = velocity.z;
        st.impulseScale(7.8F, 1.85F);
        target.setDeltaMovement(velocity);
        target.hurtMarked = true;
        target.refreshDimensions();
        syncState(target, st);
    }

    public static void triggerMalletSlam(ServerPlayer player) {
        triggerMalletSlam(player, 1.0F);
    }

    public static void triggerMalletSlam(ServerPlayer player, float rawPower) {
        EntityCartoonState st = getState(player);
        if (st.slamCooldown > 0 || st.malletSlamTicks > 0) return;
        float power = CartoonMath.clamp(rawPower, 1.0F, 2.25F);
        st.malletSlamTicks = 12; // snappy impact fires at tick 6
        st.malletSlamPower = power;
        st.slamCooldown = Math.round(ToonConfig.MALLET_SLAM_COOLDOWN.get() * (0.85F + (power - 1.0F) * 0.45F));
        st.impulseScale(6.2F * power, 1.55F);
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY() + 1.2, player.getZ(),
                ModSounds.MALLET_WHOOSH.get(), SoundSource.PLAYERS, 1.15F, 0.96F - (power - 1.0F) * 0.25F);
        syncState(player, st);
    }

    public static int executeMalletSlamImpact(ServerLevel level, LivingEntity attacker, Vec3 impactCenter) {
        return executeMalletSlamImpact(level, attacker, impactCenter, 1.0F);
    }

    public static int executeMalletSlamImpact(ServerLevel level, LivingEntity attacker, Vec3 impactCenter, float rawPower) {
        float power = CartoonMath.clamp(rawPower, 1.0F, 2.25F);
        double radius = CartoonMath.clamp(ToonConfig.MALLET_SLAM_RADIUS.get() * (0.95F + (power - 1.0F) * 0.55F), 3.0, 7.6);
        float dmg = ToonConfig.MALLET_SLAM_DAMAGE.get().floatValue() * (0.95F + (power - 1.0F) * 0.65F);
        int squashTicks = Math.round(ToonConfig.MALLET_SQUASH_TICKS.get() * (0.95F + (power - 1.0F) * 0.45F));

        AABB area = new AABB(impactCenter, impactCenter).inflate(radius, 3.0, radius);
        int hits = 0;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e.isAlive() && e != attacker && e.position().distanceToSqr(impactCenter) <= radius * radius)) {
            target.invulnerableTime = 0;
            target.hurt(attacker instanceof Player p
                    ? level.damageSources().playerAttack(p)
                    : level.damageSources().mobAttack(attacker), dmg);
            squashEntity(level, target, squashTicks, true);
            Vec3 away = target.position().subtract(impactCenter).multiply(1, 0, 1);
            if (away.lengthSqr() > 1e-4) away = away.normalize().scale(0.55 * power);
            target.setDeltaMovement(away.x, 0.24 * power, away.z);
            target.hurtMarked = true;
            hits++;
        }

        // Launch nearby loose items into a comical hop
        for (Entity item : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, area)) {
            item.setDeltaMovement(item.getDeltaMovement().add(0, 0.48 * power, 0));
            item.hurtMarked = true;
        }

        EntityCartoonState ast = getState(attacker);
        ast.impulseScale(-8.5F * power, 0.46F);
        syncState(attacker, ast);

        // Layered 3D comic impact FX: giant oriented ground shockwave ring, vertical smear, word pop & dust!
        int word = power >= 1.55F ? ComicWord.WHAM : (hits > 0 ? ComicWord.BONK : ComicWord.SPLAT);
        sendWord(level, impactCenter.x, impactCenter.y + 1.55, impactCenter.z, word, 1.15F + power * 0.52F);
        sendRing(level, impactCenter.x, impactCenter.y + 0.12, impactCenter.z, 0, 1, 0, (float) radius * 1.12F, 0xFFFFD84D, 14);
        sendRing(level, impactCenter.x, impactCenter.y + 0.16, impactCenter.z, 0, 1, 0, (float) radius * 0.72F, 0xFFE52B2B, 11);
        sendSmear(level, attacker.getX(), attacker.getY() + 1.3, attacker.getZ(),
                attacker.getYRot(), 2.4F * power, false, 0xFFFF6B35, 6);

        level.sendParticles(ModParticles.TOON_POW.get(), impactCenter.x, impactCenter.y + 0.7, impactCenter.z, (int) (8 * power), 0.65, 0.35, 0.65, 0.14);
        level.sendParticles(ModParticles.TOON_STAR.get(), impactCenter.x, impactCenter.y + 1.0, impactCenter.z, (int) (18 * power), radius * 0.48, 0.55, radius * 0.48, 0.22);
        level.sendParticles(ModParticles.TOON_DUST.get(), impactCenter.x, impactCenter.y + 0.3, impactCenter.z, (int) (24 * power), radius * 0.58, 0.30, radius * 0.58, 0.15);
        level.playSound(null, impactCenter.x, impactCenter.y + 0.5, impactCenter.z,
                ModSounds.MALLET_BONK.get(), SoundSource.PLAYERS, 1.55F, CartoonMath.clamp(0.92F - (power - 1.0F) * 0.28F, 0.48F, 1.2F));

        if (attacker instanceof ServerPlayer sp) {
            sendCameraKick(sp, 0.72F * power, (int) (7 + power * 3), 12.0F * power, power >= 1.4F ? 4 : 2);
        }
        return hits;
    }

    public static void squashEntity(ServerLevel level, LivingEntity target, int durationTicks, boolean spawnStars) {
        EntityCartoonState st = getState(target);
        st.squashedTicks = Math.max(st.squashedTicks, durationTicks);
        st.pinwheelTicks = 0;
        st.wallSplatTicks = 0;
        st.scaleY = 0.08F;
        st.scaleYVel = -6.5F;
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Math.min(durationTicks, 120), 3, false, false));
        target.refreshDimensions();
        if (spawnStars) {
            level.sendParticles(ModParticles.TOON_STAR.get(),
                    target.getX(), target.getY() + 0.55, target.getZ(), 10, 0.45, 0.35, 0.45, 0.16);
            level.sendParticles(ModParticles.TOON_POW.get(),
                    target.getX(), target.getY() + 0.45, target.getZ(), 3, 0.2, 0.15, 0.2, 0.05);
            level.playSound(null, target.getX(), target.getY() + 0.5, target.getZ(),
                    ModSounds.DIZZY_STARS.get(), SoundSource.HOSTILE, 0.75F, 1.08F);
        }
        syncState(target, st);
    }

    /** Sticks a fast-flying entity flat against a vertical wall face like a Looney Tunes sticker! */
    public static void splatAgainstWall(ServerLevel level, LivingEntity target, float nx, float nz) {
        EntityCartoonState st = getState(target);
        st.pinwheelTicks = 0;
        st.bounceCharges = 0;
        st.wallSplatTicks = 30;
        st.wallNormalX = nx;
        st.wallNormalZ = nz;
        st.scaleY = 1.42F;
        target.setDeltaMovement(0.0, -0.02, 0.0);
        target.hurtMarked = true;
        target.hurt(level.damageSources().flyIntoWall(), 4.0F);
        target.refreshDimensions();

        sendWord(level, target.getX() + nx * 0.5, target.getY() + target.getBbHeight() * 0.7, target.getZ() + nz * 0.5,
                ComicWord.SPLAT, 1.35F);
        sendRing(level, target.getX() - nx * 0.18, target.getY() + target.getBbHeight() * 0.5, target.getZ() - nz * 0.18,
                nx, 0, nz, 2.4F, 0xFFFFF2D1, 13);
        level.sendParticles(ModParticles.TOON_DUST.get(),
                target.getX(), target.getY() + 0.8, target.getZ(), 14, 0.4, 0.5, 0.4, 0.12);
        level.sendParticles(ModParticles.TOON_STAR.get(),
                target.getX(), target.getY() + 0.9, target.getZ(), 8, 0.4, 0.4, 0.4, 0.15);
        level.playSound(null, target.getX(), target.getY() + 0.8, target.getZ(),
                ModSounds.WALL_SPLAT.get(), SoundSource.HOSTILE, 1.25F, 1.02F);
        syncState(target, st);
    }

    /** Z ability: On ground = Rising Super Boing (1-2-3 chain!); In midair = Meteor Air-Stomp; Shift+Z = Pancake squish! */
    public static void triggerZAbility(ServerPlayer player) {
        EntityCartoonState st = getState(player);
        ServerLevel level = player.serverLevel();

        if (player.isCrouching() && player.onGround()) {
            if (st.selfSquashTicks > 0) {
                st.selfSquashTicks = 0;
                st.impulseScale(7.0F, 1.48F);
                level.playSound(null, player.getX(), player.getY() + 0.6, player.getZ(),
                        ModSounds.SQUASH_INFLATE.get(), SoundSource.PLAYERS, 0.95F, 1.22F);
            } else {
                st.selfSquashTicks = 100;
                st.scaleY = 0.09F;
                sendWord(level, player.getX(), player.getY() + 0.9, player.getZ(), ComicWord.SPLAT, 0.95F);
                level.playSound(null, player.getX(), player.getY() + 0.6, player.getZ(),
                        ModSounds.WALL_SPLAT.get(), SoundSource.PLAYERS, 0.85F, 1.4F);
            }
            player.refreshDimensions();
            syncState(player, st);
            return;
        }

        if (player.onGround() || st.groundCoyoteGrace > 0 || st.isSuspended()) {
            if (st.boingCooldown > 0) return;
            st.boingCooldown = ToonConfig.BOING_COOLDOWN.get();
            st.coyoteTicksLeft = 0;
            st.coyoteGulpTicks = 0;
            st.selfSquashTicks = 0;
            st.boingChain = (st.boingChainWindow > 0 && st.boingChain < 3) ? (st.boingChain + 1) : 1;
            st.boingChainWindow = 0;
            double vy = CartoonMath.computeBoingVy(st.boingChain, st.activePocketMode.jumpScale);
            Vec3 look = player.getLookAngle().multiply(1, 0, 1);
            if (look.lengthSqr() > 1e-4) look = look.normalize().scale(0.32 + (st.boingChain - 1) * 0.14);
            Vec3 base = new Vec3(st.lastVx * 1.15 + look.x, vy, st.lastVz * 1.15 + look.z);
            player.setDeltaMovement(base);
            player.hurtMarked = true;
            player.fallDistance = 0.0F;
            st.impulseScale(10.5F, 2.25F);

            float pitch = 0.95F + (st.boingChain - 1) * 0.22F;
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.BOING.get(), SoundSource.PLAYERS, 1.25F, pitch);
            sendRing(level, player.getX(), player.getY() + 0.12, player.getZ(), 0, 1, 0,
                    2.1F + st.boingChain * 0.75F, st.boingChain == 3 ? 0xFFFF6B35 : 0xFF38BDF8, 13);
            sendWord(level, player.getX(), player.getY() + 1.2, player.getZ(), ComicWord.BOING, 0.95F + st.boingChain * 0.24F);
            level.sendParticles(ModParticles.TOON_DUST.get(), player.getX(), player.getY() + 0.2, player.getZ(), 12, 0.45, 0.12, 0.45, 0.12);
            sendCameraKick(player, 0.28F + st.boingChain * 0.10F, 6, 10.0F + st.boingChain * 4.0F, 0);
            syncState(player, st);
        } else if (st.airStompTicks == 0 && !player.isInWater() && !player.getAbilities().flying) {
            // Midair METEOR AIR-STOMP! 4-tick cartoon hang-tuck -> rocket slam!
            st.coyoteTicksLeft = 0;
            st.coyoteGulpTicks = 0;
            st.airStompTicks = -4;
            st.impulseScale(6.0F, 1.5F);
            player.setDeltaMovement(0, 0.18, 0);
            player.hurtMarked = true;
            player.fallDistance = 0.0F;
            level.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                    ModSounds.PINWHEEL_WHOOSH.get(), SoundSource.PLAYERS, 1.0F, 1.45F);
            sendWord(level, player.getX(), player.getY() + 1.8, player.getZ(), ComicWord.ZIP, 1.05F);
            sendCameraKick(player, 0.22F, 4, -8.0F, 0);
            syncState(player, st);
        }
    }

    /** Called by client the exact frame the player walks off a ledge for zero-latency coyote-time. */
    public static void requestClientCoyoteHang(ServerPlayer player) {
        if (player.isSpectator() || player.getAbilities().flying || player.isInWater() || player.onClimbable() || player.isCrouching()) return;
        EntityCartoonState st = getState(player);
        if (st.coyoteTriggered || st.isSuspended() || st.airStompTicks != 0) return;
        if (!hasDropBelow(player.serverLevel(), player.blockPosition(), 2)) return;
        int hang = ToonConfig.COYOTE_HANG_TICKS.get() + st.activePocketMode.extraCoyoteTicks;
        if (hang <= 0) return;
        st.coyoteTicksLeft = hang;
        st.coyoteTriggered = true;
        st.wheelSpinTicks = Math.max(st.wheelSpinTicks, hang + 4);
        player.fallDistance = 0.0F;
        player.serverLevel().sendParticles(ModParticles.TOON_SWEAT.get(),
                player.getX(), player.getY() + 2.1, player.getZ(), 3, 0.25, 0.15, 0.25, 0.06);
        syncState(player, st);
    }

    public static void triggerRugPullAbility(ServerPlayer player, boolean restoreInstead) {
        ServerLevel level = player.serverLevel();
        if (restoreInstead) {
            int restored = RugPullManager.restoreLatest(level);
            player.displayClientMessage(Component.literal(
                    restored > 0 ? "Snapped back " + restored + " blocks!" : "No recent rug pull to restore."), true);
            return;
        }
        EntityCartoonState st = getState(player);
        if (st.rugPullCooldown > 0) return;
        st.rugPullCooldown = ToonConfig.RUG_PULL_COOLDOWN.get();
        st.rugPullTicks = 12;
        st.impulseScale(-6.2F, 0.62F);
        Direction forward = player.getDirection();
        BlockPos start = player.blockPosition().below().relative(forward, 1);
        if (level.getBlockState(start).isAir()) start = start.below();
        RugPullManager.startRugPull(level, player, start, forward);
        sendWord(level, start.getX() + 0.5, start.getY() + 1.8, start.getZ() + 0.5, ComicWord.ZIP, 1.35F);
        sendCameraKick(player, 0.65F, 8, -9.0F, 2);
        syncState(player, st);
    }

    public static void tickServerPlayer(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) return;
        ServerLevel level = player.serverLevel();
        EntityCartoonState st = getState(player);
        boolean dirty = false;

        // Track real displacement velocity (vanilla ServerPlayer.getDeltaMovement() stays 0,0,0)
        double realVx = st.hasPrevPos ? (player.getX() - st.prevX) : 0.0;
        double realVy = st.hasPrevPos ? (player.getY() - st.prevY) : 0.0;
        double realVz = st.hasPrevPos ? (player.getZ() - st.prevZ) : 0.0;
        st.prevX = player.getX();
        st.prevY = player.getY();
        st.prevZ = player.getZ();
        st.hasPrevPos = true;

        boolean hadCd = (st.boingCooldown > 0 || st.rugPullCooldown > 0 || st.slamCooldown > 0);
        if (st.boingCooldown > 0) st.boingCooldown--;
        if (st.rugPullCooldown > 0) st.rugPullCooldown--;
        if (st.slamCooldown > 0) st.slamCooldown--;
        if (hadCd && player.tickCount % 4 == 0) dirty = true;
        if (st.boingChainWindow > 0) {
            st.boingChainWindow--;
            if (st.boingChainWindow == 0) { st.boingChain = 0; dirty = true; }
        }
        if (st.stompImmunityTicks > 0) st.stompImmunityTicks--;
        if (st.groundCoyoteGrace > 0) st.groundCoyoteGrace--;
        if (st.malletPopTicks > 0) { st.malletPopTicks--; if (st.malletPopTicks == 0) dirty = true; }
        if (st.malletWhackTicks > 0) { st.malletWhackTicks--; if (st.malletWhackTicks == 0) dirty = true; }
        if (st.rugPullTicks > 0) { st.rugPullTicks--; if (st.rugPullTicks == 0) dirty = true; }
        if (st.skidTicks > 0) { st.skidTicks--; if (st.skidTicks == 0) dirty = true; }

        // Mallet slam impact fires cleanly at tick 6
        if (st.malletSlamTicks > 0) {
            st.malletSlamTicks--;
            if (st.malletSlamTicks == 6) {
                Vec3 look = player.getLookAngle().multiply(1, 0, 1);
                if (look.lengthSqr() < 1e-4) look = new Vec3(0, 0, 1);
                Vec3 impact = player.position().add(look.normalize().scale(2.55));
                executeMalletSlamImpact(level, player, impact, st.malletSlamPower);
            }
            if (st.malletSlamTicks == 0) dirty = true;
        }

        // Meteor Air-Stomp state machine
        if (st.airStompTicks < 0) {
            st.airStompTicks++;
            player.setDeltaMovement(0, 0.02, 0);
            player.fallDistance = 0.0F;
            if (st.airStompTicks == 0) {
                st.airStompTicks = 40;
                player.setDeltaMovement(0, -1.75, 0);
                player.hurtMarked = true;
                level.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                        ModSounds.SLIDE_WHISTLE_DOWN.get(), SoundSource.PLAYERS, 1.15F, 1.25F);
                sendCameraKick(player, 0.25F, 6, 16.0F, 0);
                dirty = true;
            }
        } else if (st.airStompTicks > 0) {
            st.airStompTicks--;
            player.fallDistance = 0.0F;
            if (player.onGround() || player.isInWater()) {
                st.airStompTicks = 0;
                if (!player.isInWater()) {
                    executeAirStompImpact(level, player);
                }
                dirty = true;
            } else if (player.tickCount % 2 == 0) {
                level.sendParticles(ModParticles.TOON_DUST.get(),
                        player.getX(), player.getY() + 0.8, player.getZ(), 2, 0.25, 0.25, 0.25, 0.05);
            }
        }

        // Goomba head-bounce when falling onto any mob!
        if (!player.onGround() && realVy < -0.22 && st.stompImmunityTicks == 0 && st.airStompTicks == 0) {
            AABB feet = new AABB(player.getX() - 0.55, player.getY() - 0.45, player.getZ() - 0.55,
                    player.getX() + 0.55, player.getY() + 0.25, player.getZ() + 0.55);
            for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, feet,
                    e -> e.isAlive() && e != player && !(e instanceof Player))) {
                mob.hurt(level.damageSources().playerAttack(player), 6.0F);
                squashEntity(level, mob, 90, true);
                player.setDeltaMovement(realVx * 1.1, 0.82, realVz * 1.1);
                player.hurtMarked = true;
                player.fallDistance = 0.0F;
                st.stompImmunityTicks = 8;
                st.impulseScale(8.0F, 1.85F);
                sendWord(level, mob.getX(), mob.getY() + 1.1, mob.getZ(), ComicWord.BONK, 1.15F);
                sendRing(level, mob.getX(), mob.getY() + 0.25, mob.getZ(), 0, 1, 0, 2.0F, 0xFFFFD84D, 10);
                level.playSound(null, mob.getX(), mob.getY() + 0.6, mob.getZ(),
                        ModSounds.BOING.get(), SoundSource.PLAYERS, 1.1F, 1.25F);
                sendCameraKick(player, 0.35F, 5, 9.0F, 1);
                dirty = true;
                break;
            }
        }

        // Active Cartoon Pocket Studio custom physics
        PocketPhysicsMode zone = ToonStudioSavedData.get(level.getServer())
                .physicsModeAt(level.dimension().location().toString(), player.getX(), player.getY() + 0.5, player.getZ());
        if (zone != st.activePocketMode) {
            st.activePocketMode = zone;
            dirty = true;
            if (zone != PocketPhysicsMode.NORMAL) {
                player.displayClientMessage(Component.literal("Cartoon Studio: " + zone.label + " (Sneak+Right-Click exit door to switch!)"), true);
            }
        }
        applyPocketPhysics(level, player, st, zone);

        // Coyote-Time server authority (never clobbers client horizontal run velocity!)
        dirty |= tickPlayerCoyote(level, player, st, realVy);

        // Blazing Roadrunner Wheel-Leg sprint via transient AttributeModifier (smooth, zero rubberband!)
        boolean sprintingFast = ToonConfig.WHEEL_LEGS_ENABLED.get()
                && player.isSprinting() && !player.isInWater() && !player.getAbilities().flying;
        AttributeInstance speedAttr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttr != null) {
            double boost = ToonConfig.WHEEL_SPEED_BOOST.get() * (st.activePocketMode != PocketPhysicsMode.NORMAL ? 1.25 : 1.0);
            boolean hasMod = speedAttr.getModifier(WHEEL_SPEED_UUID) != null;
            if (sprintingFast && !hasMod && boost > 0.01) {
                speedAttr.addTransientModifier(new AttributeModifier(WHEEL_SPEED_UUID, "toon_wheel_legs", boost, AttributeModifier.Operation.MULTIPLY_TOTAL));
            } else if (!sprintingFast && hasMod) {
                speedAttr.removeModifier(WHEEL_SPEED_UUID);
            }
        }

        if (sprintingFast && !st.wasSprinting && player.onGround()) {
            st.peelOutTicks = 4;
            st.impulseScale(-3.6F, 0.76F);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.WHEEL_SPIN.get(), SoundSource.PLAYERS, 0.9F, 1.18F);
            level.sendParticles(ModParticles.TOON_DUST.get(),
                    player.getX(), player.getY() + 0.25, player.getZ(), 12, 0.45, 0.15, 0.45, 0.12);
            sendRing(level, player.getX(), player.getY() + 0.15, player.getZ(), 0, 1, 0, 1.5F, 0xFFFFF2D1, 9);
            sendCameraKick(player, 0.18F, 4, 8.0F, 0);
            dirty = true;
        } else if (!sprintingFast && st.wasSprinting && player.onGround() && (realVx * realVx + realVz * realVz) > 0.03) {
            // Dramatic cartoon skid-stop!
            st.skidTicks = 8;
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.SKID_SCREECH.get(), SoundSource.PLAYERS, 0.75F, 1.15F);
            level.sendParticles(ModParticles.TOON_DUST.get(),
                    player.getX(), player.getY() + 0.18, player.getZ(), 10, 0.35, 0.1, 0.35, 0.09);
            level.sendParticles(ModParticles.TOON_STAR.get(),
                    player.getX(), player.getY() + 0.15, player.getZ(), 4, 0.25, 0.1, 0.25, 0.10);
            dirty = true;
        }
        st.wasSprinting = sprintingFast;

        if (sprintingFast) {
            st.wheelSpinTicks = 6;
            if (player.onGround() && player.tickCount % 2 == 0) {
                Vec3 back = player.getLookAngle().multiply(-0.52, 0, -0.52);
                level.sendParticles(ModParticles.TOON_DUST.get(),
                        player.getX() + back.x, player.getY() + 0.22, player.getZ() + back.z,
                        2, 0.18, 0.10, 0.18, 0.03);
            }
            if (player.tickCount % 8 == 0) dirty = true;
        } else if (st.wheelSpinTicks > 0) {
            st.wheelSpinTicks--;
            if (st.wheelSpinTicks == 0) dirty = true;
        }
        if (st.peelOutTicks > 0) st.peelOutTicks--;

        dirty |= tickSquashTimers(level, player, st);
        dirty |= tickPlayerLandingBounce(level, player, st, realVx, realVz);

        if (player.onGround()) {
            st.groundCoyoteGrace = 4;
        }

        st.stepSpring(250.0F, 7.2F, 0.05F);
        st.wasOnGround = player.onGround();
        st.lastVx = realVx;
        st.lastVy = realVy;
        st.lastVz = realVz;

        if (dirty || (player.tickCount % 20 == 0 && (st.isPancaked() || st.isSuspended() || st.wheelSpinTicks > 0))) {
            syncState(player, st);
        }
    }

    private static void executeAirStompImpact(ServerLevel level, ServerPlayer player) {
        Vec3 c = player.position();
        double radius = 5.2;
        AABB area = new AABB(c, c).inflate(radius, 2.8, radius);
        for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e.isAlive() && e != player && e.position().distanceToSqr(c) <= radius * radius)) {
            mob.hurt(level.damageSources().playerAttack(player), 12.0F);
            squashEntity(level, mob, 130, true);
            Vec3 away = mob.position().subtract(c).multiply(1, 0, 1);
            if (away.lengthSqr() > 1e-4) away = away.normalize().scale(0.65);
            mob.setDeltaMovement(away.x, 0.42, away.z);
            mob.hurtMarked = true;
        }
        // Cheerful elastic rebound hop!
        player.setDeltaMovement(player.getDeltaMovement().x * 0.5, 0.58, player.getDeltaMovement().z * 0.5);
        player.hurtMarked = true;
        player.fallDistance = 0.0F;
        EntityCartoonState st = getState(player);
        st.boingChainWindow = 16;
        st.impulseScale(-9.5F, 0.36F);
        sendWord(level, c.x, c.y + 1.8, c.z, ComicWord.WHAM, 1.85F);
        sendRing(level, c.x, c.y + 0.12, c.z, 0, 1, 0, (float) radius * 1.2F, 0xFFFFD84D, 15);
        sendRing(level, c.x, c.y + 0.16, c.z, 0, 1, 0, (float) radius * 0.78F, 0xFF38BDF8, 12);
        level.sendParticles(ModParticles.TOON_DUST.get(), c.x, c.y + 0.25, c.z, 28, radius * 0.55, 0.25, radius * 0.55, 0.16);
        level.sendParticles(ModParticles.TOON_STAR.get(), c.x, c.y + 0.85, c.z, 18, radius * 0.48, 0.5, radius * 0.48, 0.22);
        level.playSound(null, c.x, c.y + 0.4, c.z, ModSounds.AIR_STOMP.get(), SoundSource.PLAYERS, 1.55F, 0.92F);
        sendCameraKick(player, 1.05F, 10, 16.0F, 3);
    }

    private static boolean tickPlayerCoyote(ServerLevel level, ServerPlayer player, EntityCartoonState st, double realVy) {
        boolean dirty = false;
        if (player.onGround() || player.isInWater() || player.onClimbable() || player.getAbilities().flying) {
            if (st.coyoteTicksLeft > 0 || st.coyoteGulpTicks > 0) {
                st.coyoteTicksLeft = 0;
                st.coyoteGulpTicks = 0;
                dirty = true;
            }
            st.coyoteTriggered = false;
            return dirty;
        }
        // Fallback server-side trigger if player didn't send COYOTE_START
        if (st.wasOnGround && !st.coyoteTriggered && realVy <= 0.04 && !player.isCrouching()
                && hasDropBelow(level, player.blockPosition(), 2)) {
            requestClientCoyoteHang(player);
            dirty = true;
        }
        if (st.coyoteTicksLeft > 0) {
            st.coyoteTicksLeft--;
            player.fallDistance = 0.0F;
            boolean lookedDown = player.getXRot() > 56.0F || player.isCrouching();
            if (player.tickCount % 3 == 0) {
                level.sendParticles(ModParticles.TOON_DUST.get(),
                        player.getX(), player.getY() + 0.1, player.getZ(), 2, 0.24, 0.06, 0.24, 0.02);
            }
            if (st.coyoteTicksLeft == 0 || lookedDown) {
                st.coyoteTicksLeft = 0;
                st.coyoteGulpTicks = ToonConfig.COYOTE_GULP_TICKS.get();
                st.impulseScale(6.8F, 1.78F);
                sendWord(level, player.getX(), player.getY() + 2.35, player.getZ(), ComicWord.YIKES, 1.18F);
                level.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                        ModSounds.COYOTE_GULP.get(), SoundSource.PLAYERS, 1.05F, 1.22F);
                level.sendParticles(ModParticles.TOON_SWEAT.get(),
                        player.getX(), player.getY() + 2.2, player.getZ(), 5, 0.32, 0.2, 0.32, 0.09);
                sendCameraKick(player, 0.22F, 6, -11.0F, 0);
                dirty = true;
            }
        } else if (st.coyoteGulpTicks > 0) {
            st.coyoteGulpTicks--;
            player.setDeltaMovement(0, 0, 0);
            player.fallDistance = 0.0F;
            player.hurtMarked = true;
            if (st.coyoteGulpTicks == 0) {
                player.setDeltaMovement(0, -1.25, 0);
                player.hurtMarked = true;
                level.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                        ModSounds.SLIDE_WHISTLE_DOWN.get(), SoundSource.PLAYERS, 1.15F, 1.05F);
                sendCameraKick(player, 0.20F, 5, 14.0F, 0);
                dirty = true;
            }
        }
        return dirty;
    }

    private static boolean tickPlayerLandingBounce(ServerLevel level, ServerPlayer player, EntityCartoonState st,
                                                   double realVx, double realVz) {
        if (!st.wasOnGround && player.onGround() && st.lastVy < -0.32) {
            float impact = CartoonMath.clamp((float) -st.lastVy, 0.32F, 2.2F);
            st.impulseScale(-impact * 6.8F, CartoonMath.clamp(1.0F - impact * 0.45F, 0.28F, 0.80F));
            st.boingChainWindow = 16;

            float restitution = st.activePocketMode.restitution > 0.2F
                    ? st.activePocketMode.restitution
                    : (ToonConfig.CARTOON_FALL_BOUNCE.get() && impact > 0.68F ? 0.64F : 0.0F);
            if (restitution > 0.1F && !player.isCrouching()) {
                double bounceVy = CartoonMath.computeReboundVy(st.lastVy, restitution, 0.42, 1.28);
                player.setDeltaMovement(realVx * 1.12, bounceVy, realVz * 1.12);
                player.hurtMarked = true;
                player.fallDistance = 0.0F;
                sendRing(level, player.getX(), player.getY() + 0.12, player.getZ(), 0, 1, 0,
                        1.4F + impact * 1.2F, 0xFFFFF2D1, 11);
                if (impact > 0.72F) {
                    sendWord(level, player.getX(), player.getY() + 1.0, player.getZ(), ComicWord.BOING, 1.05F);
                }
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        ModSounds.BOING.get(), SoundSource.PLAYERS, 1.05F, 1.08F);
                level.sendParticles(ModParticles.TOON_DUST.get(),
                        player.getX(), player.getY() + 0.15, player.getZ(), 12, 0.55, 0.12, 0.55, 0.12);
                sendCameraKick(player, 0.35F, 5, 8.0F, 0);
            } else if (impact > 0.72F) {
                level.sendParticles(ModParticles.TOON_DUST.get(),
                        player.getX(), player.getY() + 0.15, player.getZ(), 10, 0.5, 0.1, 0.5, 0.1);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        ModSounds.WALL_SPLAT.get(), SoundSource.PLAYERS, 0.85F, 0.85F);
            }
            return true;
        }
        return false;
    }

    public static void tickTrackedLivingEntities(ServerLevel level) {
        Iterator<Map.Entry<Integer, EntityCartoonState>> it = STATES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, EntityCartoonState> e = it.next();
            Entity ent = level.getEntity(e.getKey());
            if (ent == null || ent instanceof Player) continue;
            if (!ent.isAlive() || !(ent instanceof LivingEntity living)) {
                it.remove();
                continue;
            }
            EntityCartoonState st = e.getValue();
            boolean dirty = false;

            // 1. Wall-splat sticker slide-down & peel-off!
            if (st.wallSplatTicks > 0) {
                st.wallSplatTicks--;
                living.setDeltaMovement(0.0, -0.025, 0.0);
                living.fallDistance = 0.0F;
                living.hurtMarked = true;
                if (living.tickCount % 4 == 0) {
                    level.sendParticles(ModParticles.TOON_DUST.get(),
                            living.getX(), living.getY() + 0.4, living.getZ(), 1, 0.15, 0.15, 0.15, 0.02);
                }
                if (st.wallSplatTicks == 0) {
                    // Peel-pop off the wall!
                    living.setDeltaMovement(st.wallNormalX * 0.48, 0.42, st.wallNormalZ * 0.48);
                    living.hurtMarked = true;
                    st.impulseScale(6.2F, 1.55F);
                    level.playSound(null, living.getX(), living.getY() + 0.5, living.getZ(),
                            ModSounds.SQUASH_INFLATE.get(), SoundSource.HOSTILE, 0.9F, 1.18F);
                    dirty = true;
                }
            }
            // 2. Pinball / Pinwheel home-run flight (wall-splat, ground bounce, domino bowling!)
            else if (st.pinwheelTicks > 0) {
                st.pinwheelTicks--;
                Vec3 v = living.getDeltaMovement();
                double prevHSpd = Math.hypot(st.lastVx, st.lastVz);
                if (living.tickCount % 2 == 0) {
                    level.sendParticles(ModParticles.TOON_STAR.get(),
                            living.getX(), living.getY() + 0.7, living.getZ(), 1, 0.18, 0.18, 0.18, 0.04);
                }

                // Check wall collision for hilarious WALL SPLAT!
                Direction hitWall = findHitWall(level, living, st.lastVx, st.lastVz);
                if ((living.horizontalCollision || hitWall != null) && prevHSpd > 0.36) {
                    float nx, nz;
                    if (hitWall != null) {
                        nx = hitWall.getStepX();
                        nz = hitWall.getStepZ();
                    } else {
                        nx = (float) (-st.lastVx / prevHSpd);
                        nz = (float) (-st.lastVz / prevHSpd);
                    }
                    splatAgainstWall(level, living, nx, nz);
                    dirty = true;
                }
                // Check rubber-ball floor bounce!
                else if (living.onGround() && st.lastVy < -0.25 && st.bounceCharges > 0) {
                    st.bounceCharges--;
                    double bvy = CartoonMath.computeReboundVy(st.lastVy, 0.76F, 0.48, 1.38);
                    living.setDeltaMovement(st.lastVx * 0.86, bvy, st.lastVz * 0.86);
                    living.hurtMarked = true;
                    living.fallDistance = 0.0F;
                    st.impulseScale(-7.5F, 0.32F);
                    sendRing(level, living.getX(), living.getY() + 0.1, living.getZ(), 0, 1, 0, 1.9F, 0xFFFFD84D, 10);
                    sendWord(level, living.getX(), living.getY() + 1.0, living.getZ(), ComicWord.BOING, 0.95F);
                    level.playSound(null, living.getX(), living.getY() + 0.3, living.getZ(),
                            ModSounds.BOING.get(), SoundSource.HOSTILE, 0.95F, 1.15F + (3 - st.bounceCharges) * 0.1F);
                    dirty = true;
                }
                // Domino bowling into nearby mobs!
                else if (prevHSpd > 0.42) {
                    AABB hit = living.getBoundingBox().inflate(0.55);
                    for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, hit,
                            o -> o.isAlive() && o != living && !(o instanceof Player) && getState(o).pinwheelTicks == 0)) {
                        Vec3 push = other.position().subtract(living.position()).multiply(1, 0, 1);
                        if (push.lengthSqr() < 1e-4) push = new Vec3(st.lastVx, 0, st.lastVz);
                        if (push.lengthSqr() > 1e-4) push = push.normalize();
                        other.hurt(level.damageSources().flyIntoWall(), 5.0F);
                        launchPinwheel(level, other, push.scale(1.15).add(0, 0.65, 0), 34, 2);
                        sendWord(level, other.getX(), other.getY() + 1.2, other.getZ(), ComicWord.POW, 1.0F);
                        level.playSound(null, other.getX(), other.getY() + 0.6, other.getZ(),
                                ModSounds.MALLET_BONK.get(), SoundSource.HOSTILE, 0.95F, 1.35F);
                    }
                }
                if (st.pinwheelTicks == 0) dirty = true;
            } else {
                dirty |= tickMobCoyoteTime(level, living, st);
            }

            dirty |= tickSquashTimers(level, living, st);
            st.stepSpring(250.0F, 7.2F, 0.05F);
            st.wasOnGround = living.onGround();
            Vec3 curV = living.getDeltaMovement();
            st.lastVx = curV.x;
            st.lastVy = curV.y;
            st.lastVz = curV.z;

            if (dirty) syncState(living, st);
            if (!st.isPancaked() && !st.isSuspended() && st.pinwheelTicks == 0 && st.wallSplatTicks == 0
                    && Math.abs(st.scaleY - 1.0F) < 0.02F && Math.abs(st.scaleYVel) < 0.02F) {
                it.remove();
            }
        }
    }

    /** Returns the outward wall normal Direction if a solid block sits directly ahead along (vx, vz). */
    private static Direction findHitWall(ServerLevel level, LivingEntity entity, double vx, double vz) {
        double spd = Math.hypot(vx, vz);
        if (spd < 0.1) return null;
        double dx = vx / spd;
        double dz = vz / spd;
        double reach = entity.getBbWidth() * 0.5 + Math.min(0.65, spd * 0.75);
        BlockPos probe = BlockPos.containing(entity.getX() + dx * reach, entity.getY() + entity.getBbHeight() * 0.5, entity.getZ() + dz * reach);
        if (!level.getBlockState(probe).getCollisionShape(level, probe).isEmpty()) {
            if (Math.abs(dx) >= Math.abs(dz)) {
                return dx > 0 ? Direction.WEST : Direction.EAST;
            }
            return dz > 0 ? Direction.NORTH : Direction.SOUTH;
        }
        return null;
    }

    private static boolean tickMobCoyoteTime(ServerLevel level, LivingEntity entity, EntityCartoonState st) {
        boolean dirty = false;
        if (entity.onGround() || entity.isInWater() || entity.onClimbable()) {
            if (st.coyoteTicksLeft > 0 || st.coyoteGulpTicks > 0) {
                st.coyoteTicksLeft = 0; st.coyoteGulpTicks = 0; dirty = true;
            }
            st.coyoteTriggered = false;
            return dirty;
        }
        if (st.wasOnGround && !st.coyoteTriggered && entity.getDeltaMovement().y <= 0.05
                && hasDropBelow(level, entity.blockPosition(), 3)) {
            st.coyoteTicksLeft = ToonConfig.COYOTE_HANG_TICKS.get();
            st.coyoteTriggered = true;
            level.sendParticles(ModParticles.TOON_SWEAT.get(),
                    entity.getX(), entity.getY() + entity.getBbHeight() + 0.3, entity.getZ(), 3, 0.25, 0.15, 0.25, 0.05);
            dirty = true;
        }
        if (st.coyoteTicksLeft > 0) {
            st.coyoteTicksLeft--;
            Vec3 v = entity.getDeltaMovement();
            entity.setDeltaMovement(v.x * 0.9, Math.sin(entity.tickCount * 1.1) * 0.02, v.z * 0.9);
            entity.fallDistance = 0.0F;
            entity.hurtMarked = true;
            if (st.coyoteTicksLeft == 0) {
                st.coyoteGulpTicks = ToonConfig.COYOTE_GULP_TICKS.get();
                st.impulseScale(6.0F, 1.72F);
                sendWord(level, entity.getX(), entity.getY() + entity.getBbHeight() + 0.5, entity.getZ(), ComicWord.YIKES, 0.95F);
                dirty = true;
            }
        } else if (st.coyoteGulpTicks > 0) {
            st.coyoteGulpTicks--;
            entity.setDeltaMovement(0, 0, 0);
            entity.fallDistance = 0.0F;
            entity.hurtMarked = true;
            if (st.coyoteGulpTicks == 0) {
                entity.setDeltaMovement(0, -1.05, 0);
                entity.hurtMarked = true;
                level.playSound(null, entity.getX(), entity.getY() + 1.0, entity.getZ(),
                        ModSounds.SLIDE_WHISTLE_DOWN.get(), SoundSource.HOSTILE, 0.9F, 1.15F);
                dirty = true;
            }
        }
        return dirty;
    }

    public static boolean hasDropBelow(ServerLevel level, BlockPos pos, int minBlocks) {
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
            if (entity.tickCount % 7 == 0) {
                double ang = entity.tickCount * 0.6;
                level.sendParticles(ModParticles.TOON_STAR.get(),
                        entity.getX() + Math.cos(ang) * 0.65, entity.getY() + 0.52, entity.getZ() + Math.sin(ang) * 0.65,
                        1, 0.02, 0.02, 0.02, 0.01);
            }
            if (st.squashedTicks == 0) {
                // Accordion-pop re-inflate launch!
                st.scaleY = 1.65F;
                st.scaleYVel = 8.2F;
                entity.refreshDimensions();
                entity.setDeltaMovement(entity.getDeltaMovement().x, 0.54, entity.getDeltaMovement().z);
                entity.hurtMarked = true;
                level.playSound(null, entity.getX(), entity.getY() + 0.5, entity.getZ(),
                        ModSounds.SQUASH_INFLATE.get(), SoundSource.NEUTRAL, 0.95F, 1.18F);
                dirty = true;
            }
        }
        if (st.selfSquashTicks > 0) {
            st.selfSquashTicks--;
            if (st.selfSquashTicks == 0) {
                st.scaleY = 1.0F;
                st.scaleYVel = 6.8F;
                entity.refreshDimensions();
                dirty = true;
            }
        }
        return dirty;
    }

    private static void applyPocketPhysics(ServerLevel level, ServerPlayer player, EntityCartoonState st, PocketPhysicsMode mode) {
        if (mode == PocketPhysicsMode.NORMAL || player.getAbilities().flying) return;
        if (!player.onGround() && !st.isSuspended()) {
            double counter = 0.08 * (1.0 - mode.gravityScale);
            player.setDeltaMovement(player.getDeltaMovement().add(0, counter, 0));
            player.fallDistance = 0.0F;
        }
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
                entity.getId(),
                st.scaleY, st.scaleYVel,
                st.coyoteTicksLeft, st.coyoteGulpTicks,
                st.squashedTicks, st.selfSquashTicks,
                st.wheelSpinTicks, st.peelOutTicks, st.skidTicks,
                st.malletPopTicks, st.malletSlamTicks, st.malletSlamPower, st.malletWhackTicks,
                st.rugPullTicks,
                st.pinwheelTicks, st.spinVelX, st.spinVelZ,
                st.wallSplatTicks, st.wallNormalX, st.wallNormalZ,
                st.airStompTicks, st.boingChain,
                st.boingCooldown, st.rugPullCooldown, st.slamCooldown,
                st.activePocketMode.ordinal()
        );
        ToonNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), pkt);
    }
}
