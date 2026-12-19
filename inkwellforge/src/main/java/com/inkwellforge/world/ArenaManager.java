package com.inkwellforge.world;

import com.inkwellforge.InkwellForgeMod;
import com.inkwellforge.core.BossType;
import com.inkwellforge.core.ParryEvaluator;
import com.inkwellforge.core.SuperArtType;
import com.inkwellforge.core.SuperMeterEngine;
import com.inkwellforge.core.WeaponType;
import com.inkwellforge.entity.boss.AbstractCupBossEntity;
import com.inkwellforge.entity.projectile.BossAttackProjectile;
import com.inkwellforge.entity.projectile.InkShotProjectile;
import com.inkwellforge.network.InkwellNetwork;
import com.inkwellforge.network.S2CArenaStatePacket;
import com.inkwellforge.network.S2CPlayerAnimPacket;
import com.inkwellforge.network.S2CVfxPopupPacket;
import com.inkwellforge.registry.InkwellBlocks;
import com.inkwellforge.registry.InkwellEntities;
import com.inkwellforge.registry.InkwellItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import org.joml.Vector3f;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ArenaManager {
    public static final ResourceKey<Level> ARENA_DIMENSION = ResourceKey.create(
            Registries.DIMENSION, new ResourceLocation(InkwellForgeMod.MOD_ID, "inkwell_arena"));
    public static final int STAGE_Y = 80;
    public static final int STAGE_HALF_WIDTH = 16;
    public static final int STAGE_Z = 0;

    public static final class PlayerState {
        public final SuperMeterEngine meter = new SuperMeterEngine();
        public SuperArtType superArt = SuperArtType.ENERGY_BEAM;
        public WeaponType weapon = WeaponType.PEASHOOTER;
        public boolean inArena = false;
        public boolean autoFire = false;
        public boolean facingRight = true;
        public BossType activeBoss = null;
        public UUID bossEntityUuid = null;
        public ResourceKey<Level> returnDim = Level.OVERWORLD;
        public Vec3 returnPos = null;
        public int invulnTicks = 0;
        public int dashCooldown = 0;
        public int shotCooldown = 0;
        public int doubleJumpCooldown = 0;
        public int syncTicks = 0;
        public int arenaTimerTicks = 0;
        public double stageZ = STAGE_Z + 0.5;
        public double stageMinX = -STAGE_HALF_WIDTH + 1.0;
        public double stageMaxX = STAGE_HALF_WIDTH - 1.0;
    }

    private static final Map<UUID, PlayerState> STATES = new ConcurrentHashMap<>();

    public static PlayerState getOrCreate(UUID id) {
        return STATES.computeIfAbsent(id, k -> new PlayerState());
    }

    public static void clearPlayer(UUID id) {
        STATES.remove(id);
    }

    public static boolean isPlayerInvulnerable(Player player) {
        PlayerState st = STATES.get(player.getUUID());
        return st != null && st.invulnTicks > 0;
    }

    public static void setFacing(ServerPlayer player, boolean right) {
        PlayerState st = getOrCreate(player.getUUID());
        st.facingRight = right;
    }

    public static boolean toggleAutoFire(ServerPlayer player) {
        PlayerState st = getOrCreate(player.getUUID());
        st.autoFire = !st.autoFire;
        sendPopup(player, st.autoFire ? "AUTO-FIRE: ON" : "AUTO-FIRE: OFF",
                st.autoFire ? st.weapon.getColorHex() : 0xB8C7D6, 18);
        player.level().playSound(null, player.blockPosition(),
                SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.55f, st.autoFire ? 1.45f : 0.9f);
        syncState(player, st, findActiveBoss(player, st));
        return st.autoFire;
    }

    public static boolean enterBossArena(ServerPlayer player, BossType bossType, BlockPos originSignPos) {
        MinecraftServer server = player.getServer();
        if (server == null) return false;
        ServerLevel arena = server.getLevel(ARENA_DIMENSION);
        if (arena == null) return false;

        PlayerState st = getOrCreate(player.getUUID());
        if (!st.inArena) {
            st.returnDim = player.level().dimension();
            st.returnPos = player.position();
        }

        int centerX = bossType.getArenaOffsetX();
        buildArenaStage(arena, centerX, STAGE_Y, STAGE_Z);

        AABB clearBox = new AABB(centerX - 30, STAGE_Y - 6, STAGE_Z - 12, centerX + 30, STAGE_Y + 24, STAGE_Z + 12);
        for (AbstractCupBossEntity old : arena.getEntitiesOfClass(AbstractCupBossEntity.class, clearBox)) {
            old.discard();
        }
        for (BossAttackProjectile oldP : arena.getEntitiesOfClass(BossAttackProjectile.class, clearBox)) {
            oldP.discard();
        }

        AbstractCupBossEntity boss = switch (bossType) {
            case BARON_ROOT -> InkwellEntities.BARON_ROOT.get().create(arena);
            case BRASS_AUTOMATON -> InkwellEntities.BRASS_AUTOMATON.get().create(arena);
            case KING_ROLLER -> InkwellEntities.KING_ROLLER.get().create(arena);
        };
        if (boss == null) return false;
        double bx = centerX + 8.5;
        double by = STAGE_Y + 1.5;
        double bz = STAGE_Z + 0.5;
        boss.setPos(bx, by, bz);
        boss.anchorToStage(bx, by, bz);
        arena.addFreshEntity(boss);

        st.inArena = true;
        st.activeBoss = bossType;
        st.bossEntityUuid = boss.getUUID();
        st.stageZ = STAGE_Z + 0.5;
        st.stageMinX = centerX - STAGE_HALF_WIDTH + 1.5;
        st.stageMaxX = centerX + STAGE_HALF_WIDTH - 1.5;
        st.arenaTimerTicks = 0;
        st.invulnTicks = 30;
        st.facingRight = true;
        st.autoFire = false;

        player.teleportTo(arena, centerX - 9.5, STAGE_Y + 1.0, STAGE_Z + 0.5, -90.0f, 0.0f);
        player.setDeltaMovement(Vec3.ZERO);
        player.setHealth(player.getMaxHealth());

        arena.playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                SoundSource.PLAYERS, 0.9f, 1.05f);
        sendPopup(player, "WALLOP!", bossType.getTrimColor(), 42);
        sendPlayerAnim(player, "cup_victory", 4);
        syncState(player, st, boss);
        return true;
    }

    public static void buildArenaStage(ServerLevel arena, int cx, int y, int z) {
        BlockState floor = InkwellBlocks.STAGE_FLOOR.get().defaultBlockState();
        BlockState trim = InkwellBlocks.STAGE_TRIM.get().defaultBlockState();
        BlockState plat = InkwellBlocks.STAGE_PLATFORM.get().defaultBlockState();

        for (int dx = -STAGE_HALF_WIDTH; dx <= STAGE_HALF_WIDTH; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                arena.setBlockAndUpdate(new BlockPos(cx + dx, y, z + dz),
                        (dx == -STAGE_HALF_WIDTH || dx == STAGE_HALF_WIDTH || dz == -2 || dz == 2) ? trim : floor);
            }
            for (int dy = 1; dy <= 16; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos p = new BlockPos(cx + dx, y + dy, z + dz);
                    if (!arena.getBlockState(p).isAir()) {
                        arena.removeBlock(p, false);
                    }
                }
            }
        }

        // Raised theatrical footlight pillars on left & right wings
        for (int dy = 1; dy <= 10; dy++) {
            arena.setBlockAndUpdate(new BlockPos(cx - STAGE_HALF_WIDTH, y + dy, z - 2), trim);
            arena.setBlockAndUpdate(new BlockPos(cx + STAGE_HALF_WIDTH, y + dy, z - 2), trim);
        }

        // Three iconic elevated Cuphead jump platforms
        for (int dx = -9; dx <= -5; dx++) {
            arena.setBlockAndUpdate(new BlockPos(cx + dx, y + 3, z), plat);
        }
        for (int dx = -2; dx <= 2; dx++) {
            arena.setBlockAndUpdate(new BlockPos(cx + dx, y + 5, z), plat);
        }
        for (int dx = 4; dx <= 8; dx++) {
            arena.setBlockAndUpdate(new BlockPos(cx + dx, y + 3, z), plat);
        }

        arena.setBlockAndUpdate(new BlockPos(cx - STAGE_HALF_WIDTH + 1, y + 1, z - 1),
                InkwellBlocks.ARENA_EXIT_SIGN.get().defaultBlockState());
    }

    public static void leaveArena(ServerPlayer player, boolean victory) {
        MinecraftServer server = player.getServer();
        PlayerState st = STATES.get(player.getUUID());
        if (st == null || server == null) return;

        st.inArena = false;
        st.autoFire = false;
        st.activeBoss = null;
        st.bossEntityUuid = null;
        st.invulnTicks = 25;

        ServerLevel targetLevel = server.getLevel(st.returnDim);
        if (targetLevel == null) targetLevel = server.overworld();
        Vec3 pos = st.returnPos != null ? st.returnPos : Vec3.atCenterOf(targetLevel.getSharedSpawnPos());
        player.teleportTo(targetLevel, pos.x, pos.y + 0.2, pos.z, player.getYRot(), player.getXRot());
        sendPopup(player, victory ? "A KNOCKOUT!" : "STAGE EXIT", victory ? 0xFFD452 : 0xB8C7D6, 36);
        syncState(player, st, null);
    }

    public static void onEntityDeath(LivingEntity entity) {
        if (entity instanceof AbstractCupBossEntity boss && entity.level() instanceof ServerLevel sl) {
            ItemEntity drop = new ItemEntity(sl, boss.getX(), boss.getY() + 1.0, boss.getZ(),
                    new ItemStack(InkwellItems.SOUL_CONTRACT.get()));
            sl.addFreshEntity(drop);
            sl.playSound(null, boss.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                    SoundSource.HOSTILE, 1.0f, 1.0f);
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, boss.getX(), boss.getY() + 2.0, boss.getZ(), 3, 0.7, 0.7, 0.5, 0);
            for (ServerPlayer sp : sl.players()) {
                PlayerState st = STATES.get(sp.getUUID());
                if (st != null && boss.getUUID().equals(st.bossEntityUuid)) {
                    st.bossEntityUuid = null;
                    st.autoFire = false;
                    sendPopup(sp, "KNOCKOUT!", 0xFFD452, 54);
                    sendPlayerAnim(sp, "cup_victory", 4);
                    sp.displayClientMessage(Component.literal("KNOCKOUT! Grab your Soul Contract or right-click the Exit Sign!")
                            .withStyle(ChatFormatting.GOLD), true);
                    syncState(sp, st, null);
                }
            }
        }
    }

    public static void tickServerPlayer(Player rawPlayer) {
        if (!(rawPlayer instanceof ServerPlayer player)) return;
        PlayerState st = STATES.get(player.getUUID());
        if (st == null) return;

        if (st.invulnTicks > 0) st.invulnTicks--;
        if (st.dashCooldown > 0) st.dashCooldown--;
        if (st.shotCooldown > 0) st.shotCooldown--;
        if (st.doubleJumpCooldown > 0) st.doubleJumpCooldown--;

        // Built-in toggleable hand-fired ability shooter!
        if (st.autoFire && st.shotCooldown <= 0) {
            fireWeapon(player, st.weapon, false);
        }

        if (st.inArena) {
            st.arenaTimerTicks++;
            double clampedX = Math.max(st.stageMinX, Math.min(st.stageMaxX, player.getX()));
            double zDiff = st.stageZ - player.getZ();
            if (Math.abs(zDiff) > 0.2 || clampedX != player.getX()) {
                player.setPos(clampedX, player.getY(), st.stageZ);
            }
            if (player.getY() < STAGE_Y - 4) {
                player.teleportTo(player.serverLevel(), clampedX, STAGE_Y + 2.0, st.stageZ, player.getYRot(), 0.0f);
                player.setDeltaMovement(Vec3.ZERO);
            }
            if (!player.level().dimension().equals(ARENA_DIMENSION)) {
                st.inArena = false;
                st.autoFire = false;
                st.activeBoss = null;
                st.bossEntityUuid = null;
            }
        }

        st.syncTicks++;
        if (st.syncTicks >= 2) {
            st.syncTicks = 0;
            syncState(player, st, findActiveBoss(player, st));
        }
    }

    private static AbstractCupBossEntity findActiveBoss(ServerPlayer player, PlayerState st) {
        if (!st.inArena || st.bossEntityUuid == null) return null;
        if (player.level() instanceof ServerLevel sl) {
            var e = sl.getEntity(st.bossEntityUuid);
            if (e instanceof AbstractCupBossEntity boss && boss.isAlive()) {
                return boss;
            }
        }
        return null;
    }

    public static void addHitCharge(ServerPlayer player, float damage) {
        PlayerState st = getOrCreate(player.getUUID());
        int prevCards = st.meter.getFullCards();
        st.meter.addHitCharge(damage);
        if (st.meter.getFullCards() > prevCards) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                    SoundSource.PLAYERS, 0.55f, 1.35f + st.meter.getFullCards() * 0.08f);
        }
    }

    public static boolean fireWeapon(ServerPlayer player, WeaponType weapon, boolean isEx) {
        PlayerState st = getOrCreate(player.getUUID());
        st.weapon = weapon;
        if (!isEx && st.shotCooldown > 0) return false;
        if (isEx && !st.meter.consumeEx()) {
            player.displayClientMessage(Component.literal("Need 1 Super Card for EX Shot!").withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        if (!isEx) {
            st.shotCooldown = weapon.getCooldownTicks();
        }

        Vec3 shootDir;
        Vec3 handOrigin;
        if (st.inArena) {
            double dirX = st.facingRight ? 1.0 : -1.0;
            shootDir = new Vec3(dirX, 0.0, 0.0);
            // Spawns directly out of the player outstretched right hand / finger-gun!
            handOrigin = new Vec3(player.getX() + dirX * 0.92, player.getY() + 1.18, st.stageZ);
        } else {
            shootDir = player.getLookAngle().normalize();
            Vec3 side = shootDir.cross(new Vec3(0, 1, 0)).normalize().scale(0.32);
            handOrigin = player.getEyePosition().add(shootDir.scale(0.85)).add(side).add(0, -0.22, 0);
        }

        // Bright fingertip muzzle flash particle!
        if (player.level() instanceof ServerLevel sl) {
            int hex = weapon.getColorHex();
            float r = ((hex >> 16) & 0xFF) / 255.0f;
            float g = ((hex >> 8) & 0xFF) / 255.0f;
            float b = (hex & 0xFF) / 255.0f;
            sl.sendParticles(new DustParticleOptions(new Vector3f(r, g, b), isEx ? 2.1f : 1.15f),
                    handOrigin.x, handOrigin.y, handOrigin.z, isEx ? 10 : 3, 0.08, 0.08, 0.08, 0.02);
        }

        int pellets = isEx ? (weapon == WeaponType.SPREAD ? 8 : 1) : weapon.getPellets();
        float halfCone = isEx ? 180.0f : weapon.getSpreadDegrees();
        float[] angles = ParryEvaluator.computeSpreadAngles(pellets, halfCone);

        for (float deg : angles) {
            double rad = Math.toRadians(deg);
            double cos = Math.cos(rad);
            double sin = Math.sin(rad);
            Vec3 dir;
            if (st.inArena) {
                dir = new Vec3(shootDir.x * cos - shootDir.y * sin, shootDir.x * sin + shootDir.y * cos, 0.0).normalize();
            } else {
                if (st.inArena) {
                    double rx = shootDir.x * cos - shootDir.y * sin;
                    double ry = shootDir.x * sin + shootDir.y * cos;
                    dir = new Vec3(rx, ry, 0.0).normalize();
                } else {
                    double rx = shootDir.x * cos - shootDir.z * sin;
                    double rz = shootDir.x * sin + shootDir.z * cos;
                    dir = new Vec3(rx, shootDir.y, rz).normalize();
                }
            }
            float dmg = isEx ? weapon.getExDamage() : weapon.getBaseDamage();
            InkShotProjectile proj = new InkShotProjectile(player.level(), player, weapon, isEx, dmg);
            proj.setPos(handOrigin.x, handOrigin.y, handOrigin.z);
            double spd = weapon.getProjectileSpeed() * (isEx ? 1.25 : 1.0);
            if (weapon == WeaponType.LOBBER) {
                proj.setDeltaMovement(dir.x * spd, dir.y * spd + 0.36, dir.z * spd);
            } else {
                proj.setDeltaMovement(dir.scale(spd));
            }
            player.level().addFreshEntity(proj);
        }

        player.level().playSound(null, player.blockPosition(),
                isEx ? SoundEvents.BLAZE_SHOOT : SoundEvents.ARROW_SHOOT,
                SoundSource.PLAYERS, isEx ? 0.85f : 0.35f, isEx ? 0.9f : 1.6f);
        sendPlayerAnim(player, isEx ? "cup_ex_blast" : weapon.getPlayerAnim(), 2);
        if (isEx) {
            sendPopup(player, "EX BLAST!", weapon.getColorHex(), 20);
        }
        return true;
    }

    public static boolean performDoubleJumpParry(ServerPlayer player) {
        PlayerState st = getOrCreate(player.getUUID());
        Vec3 v = player.getDeltaMovement();
        // Give juicy second jump upward lift
        if (st.doubleJumpCooldown <= 0) {
            st.doubleJumpCooldown = 8;
            player.setDeltaMovement(v.x, Math.max(0.60, v.y + 0.25), v.z);
            player.hurtMarked = true;
            player.fallDistance = 0.0f;
            if (player.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.2, player.getZ(), 10, 0.35, 0.08, 0.35, 0.04);
                sl.sendParticles(new DustParticleOptions(new Vector3f(1.0f, 0.45f, 0.88f), 1.4f),
                        player.getX(), player.getY() + 0.9, player.getZ(), 12, 0.45, 0.45, 0.2, 0.05);
            }
            player.level().playSound(null, player.blockPosition(), SoundEvents.SLIME_JUMP,
                    SoundSource.PLAYERS, 0.65f, 1.35f);
        }
        sendPlayerAnim(player, "cup_frontflip_parry", 2);
        return checkAndParryNearby(player, st);
    }

    public static boolean performParry(ServerPlayer player) {
        PlayerState st = getOrCreate(player.getUUID());
        sendPlayerAnim(player, "cup_frontflip_parry", 2);
        return checkAndParryNearby(player, st);
    }

    private static boolean checkAndParryNearby(ServerPlayer player, PlayerState st) {
        List<BossAttackProjectile> nearby = player.level().getEntitiesOfClass(
                BossAttackProjectile.class,
                player.getBoundingBox().inflate(ParryEvaluator.PARRY_RADIUS));
        for (BossAttackProjectile proj : nearby) {
            if (proj.tryParry(player)) {
                st.meter.addParryCharge();
                st.dashCooldown = 0;
                st.doubleJumpCooldown = 0;
                st.invulnTicks = Math.max(st.invulnTicks, 14);
                Vec3 v = player.getDeltaMovement();
                player.setDeltaMovement(v.x, ParryEvaluator.PARRY_BOUNCE_Y, v.z);
                player.hurtMarked = true;
                player.fallDistance = 0.0f;
                player.level().playSound(null, player.blockPosition(), SoundEvents.ANVIL_LAND,
                        SoundSource.PLAYERS, 0.75f, 1.9f);
                sendPopup(player, "PARRY!", 0xFF5CE1, 24);
                return true;
            }
        }
        return false;
    }

    public static boolean performSmokeDash(ServerPlayer player) {
        PlayerState st = getOrCreate(player.getUUID());
        if (st.dashCooldown > 0) return false;
        st.dashCooldown = 18;
        st.invulnTicks = Math.max(st.invulnTicks, 10);
        double vx = st.inArena ? (st.facingRight ? 1.2 : -1.2) : player.getLookAngle().x * 1.2;
        double vz = st.inArena ? 0.0 : player.getLookAngle().z * 1.2;
        player.setDeltaMovement(vx, Math.max(0.08, player.getDeltaMovement().y * 0.25), vz);
        player.hurtMarked = true;
        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.8, player.getZ(), 14, 0.4, 0.4, 0.4, 0.06);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP,
                SoundSource.PLAYERS, 0.5f, 1.65f);
        sendPlayerAnim(player, "cup_dash", 2);
        return true;
    }

    public static boolean performSuperArt(ServerPlayer player) {
        PlayerState st = getOrCreate(player.getUUID());
        if (!st.meter.consumeSuper()) {
            player.displayClientMessage(Component.literal("Need 5 full Super Cards! (Double-tap Space on pink spheres to charge)")
                    .withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        SuperArtType art = st.superArt;
        sendPlayerAnim(player, art.getPlayerAnim(), 3);
        sendPopup(player, art.getDisplayName().toUpperCase() + "!", 0xFFD452, 34);
        ServerLevel sl = player.serverLevel();

        switch (art) {
            case ENERGY_BEAM -> {
                sl.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 1.2f);
                AABB beamBox = player.getBoundingBox().inflate(24.0, 3.8, 4.0);
                for (LivingEntity target : sl.getEntitiesOfClass(LivingEntity.class, beamBox, e -> e != player && !(e instanceof Player))) {
                    target.invulnerableTime = 0;
                    target.hurt(sl.damageSources().magic(), art.getTotalDamage());
                }
                for (int i = 1; i <= 20; i++) {
                    double px = player.getX() + (st.facingRight ? i : -i);
                    sl.sendParticles(new DustParticleOptions(new Vector3f(0.25f, 0.88f, 1.0f), 2.9f),
                            px, player.getY() + 1.15, player.getZ(), 5, 0.2, 0.4, 0.2, 0.02);
                }
            }
            case INVINCIBILITY_INK -> {
                st.invulnTicks = art.getDurationTicks();
                sl.playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.9f, 1.25f);
                sl.sendParticles(new DustParticleOptions(new Vector3f(1.0f, 0.85f, 0.22f), 2.4f),
                        player.getX(), player.getY() + 1.0, player.getZ(), 36, 0.8, 1.0, 0.8, 0.1);
            }
            case GIANT_PHANTOM -> {
                sl.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.95f, 0.85f);
                sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(24.0),
                                e -> e != player && !(e instanceof Player))
                        .stream()
                        .min(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
                        .ifPresent(target -> {
                            target.invulnerableTime = 0;
                            target.hurt(sl.damageSources().magic(), art.getTotalDamage());
                            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, target.getX(), target.getY() + 1.5, target.getZ(), 3, 0.6, 0.6, 0.5, 0);
                        });
            }
        }
        return true;
    }

    public static SuperArtType cycleSuperArt(ServerPlayer player) {
        PlayerState st = getOrCreate(player.getUUID());
        st.superArt = st.superArt.next();
        return st.superArt;
    }

    public static WeaponType cycleWeapon(ServerPlayer player) {
        PlayerState st = getOrCreate(player.getUUID());
        st.weapon = st.weapon.next();
        sendPopup(player, st.weapon.getDisplayName().toUpperCase(), st.weapon.getColorHex(), 18);
        syncState(player, st, findActiveBoss(player, st));
        return st.weapon;
    }

    public static void sendPopup(ServerPlayer player, String text, int colorHex, int durationTicks) {
        InkwellNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new S2CVfxPopupPacket(text, colorHex, durationTicks));
    }

    public static void sendPlayerAnim(ServerPlayer player, String animName, int fadeTicks) {
        InkwellNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new S2CPlayerAnimPacket(player.getId(), animName, fadeTicks));
    }

    private static void syncState(ServerPlayer player, PlayerState st, AbstractCupBossEntity boss) {
        float bossHp = boss != null ? boss.getHealth() : 0.0f;
        float bossMax = boss != null ? boss.getMaxHealth() : 1.0f;
        int bossPhase = boss != null ? boss.getPhase() : 0;
        String bossId = st.activeBoss != null ? st.activeBoss.getId() : "";
        InkwellNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new S2CArenaStatePacket(
                        st.inArena,
                        bossId,
                        bossHp,
                        bossMax,
                        bossPhase,
                        st.meter.getCharge(),
                        st.weapon.ordinal(),
                        st.superArt.ordinal(),
                        st.invulnTicks > 0,
                        st.autoFire,
                        st.facingRight,
                        st.arenaTimerTicks,
                        (float) player.getX()
                ));
    }

    private ArenaManager() {}
}
