package com.inkwellforge.world;

import com.inkwellforge.InkwellForgeMod;
import com.inkwellforge.core.AimEvaluator;
import com.inkwellforge.core.BossType;
import com.inkwellforge.core.GradeCalculator;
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
import com.inkwellforge.network.S2CSpawnVfxPacket;
import com.inkwellforge.network.S2CVfxPopupPacket;
import com.inkwellforge.registry.InkwellBlocks;
import com.inkwellforge.registry.InkwellEntities;
import com.inkwellforge.registry.InkwellItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ArenaManager {
    public static final ResourceKey<Level> ARENA_DIMENSION = ResourceKey.create(
            Registries.DIMENSION,
            new ResourceLocation(InkwellForgeMod.MOD_ID, "inkwell_arena")
    );

    public static final int STAGE_Y = 80;
    public static final int STAGE_Z = 0;
    public static final int STAGE_HALF_WIDTH = 16;
    public static final int MAX_PLAYER_HP = 3;

    public static final class PlayerState {
        public final SuperMeterEngine meter = new SuperMeterEngine();
        public SuperArtType superArt = SuperArtType.ENERGY_BEAM;
        public WeaponType weapon = WeaponType.PEASHOOTER;
        public boolean inArena = false;
        public boolean autoFire = false;
        public boolean facingRight = true;
        public int verticalAim = 0;
        public int playerHp = MAX_PLAYER_HP;
        public int parryCount = 0;
        public int superCardsUsed = 0;
        public boolean victoryActive = false;
        public int victoryCountdown = 0;
        public String victoryGrade = "A";
        public boolean defeatActive = false;
        public int defeatCountdown = 0;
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
        public double stageMinX = -STAGE_HALF_WIDTH + 1.5;
        public double stageMaxX = STAGE_HALF_WIDTH - 1.5;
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
        return st != null && (st.invulnTicks > 0 || st.victoryActive || st.defeatActive);
    }

    public static void setFacing(ServerPlayer player, boolean right) {
        PlayerState st = getOrCreate(player.getUUID());
        st.facingRight = right;
    }

    public static void setVerticalAim(ServerPlayer player, int aim) {
        PlayerState st = getOrCreate(player.getUUID());
        st.verticalAim = Math.max(-1, Math.min(1, aim));
    }

    public static boolean toggleAutoFire(ServerPlayer player) {
        PlayerState st = getOrCreate(player.getUUID());
        if (st.victoryActive || st.defeatActive) return false;
        st.autoFire = !st.autoFire;
        sendPopup(player, st.autoFire ? "AUTO-FIRE: ON" : "AUTO-FIRE: OFF",
                st.autoFire ? st.weapon.getColorHex() : 0xB8C7D6, 16);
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

        AABB clearBox = new AABB(centerX - 32, STAGE_Y - 6, STAGE_Z - 14, centerX + 32, STAGE_Y + 26, STAGE_Z + 14);
        for (AbstractCupBossEntity old : arena.getEntitiesOfClass(AbstractCupBossEntity.class, clearBox)) {
            old.discard();
        }
        for (BossAttackProjectile oldP : arena.getEntitiesOfClass(BossAttackProjectile.class, clearBox)) {
            oldP.discard();
        }
        for (InkShotProjectile oldS : arena.getEntitiesOfClass(InkShotProjectile.class, clearBox)) {
            oldS.discard();
        }

        AbstractCupBossEntity boss = switch (bossType) {
            case BARON_ROOT -> InkwellEntities.BARON_ROOT.get().create(arena);
            case BRASS_AUTOMATON -> InkwellEntities.BRASS_AUTOMATON.get().create(arena);
            case KING_ROLLER -> InkwellEntities.KING_ROLLER.get().create(arena);
        };
        if (boss == null) return false;

        double bx = centerX + 8.0;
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
        st.invulnTicks = 45;
        st.facingRight = true;
        st.verticalAim = 0;
        st.autoFire = false;
        st.playerHp = MAX_PLAYER_HP;
        st.parryCount = 0;
        st.superCardsUsed = 0;
        st.victoryActive = false;
        st.victoryCountdown = 0;
        st.victoryGrade = "A";
        st.defeatActive = false;
        st.defeatCountdown = 0;

        player.teleportTo(arena, centerX - 9.5, STAGE_Y + 1.0, STAGE_Z + 0.5, -90.0f, 0.0f);
        player.setDeltaMovement(Vec3.ZERO);
        player.setHealth(player.getMaxHealth());

        arena.playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                SoundSource.PLAYERS, 0.9f, 1.05f);
        broadcastVfx(arena, S2CSpawnVfxPacket.Kind.PHASE_BURST, bx, by + 2.5, bz, 0, 0, bossType.getTrimColor(), 1.3f, 22);
        sendPopup(player, "WALLOP!", bossType.getTrimColor(), 46);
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
            for (int dy = 1; dy <= 18; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos p = new BlockPos(cx + dx, y + dy, z + dz);
                    if (!arena.getBlockState(p).isAir()) {
                        arena.removeBlock(p, false);
                    }
                }
            }
        }
        // Raised theatrical footlight pillars on left & right wings
        for (int dy = 1; dy <= 11; dy++) {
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
        // Exit Sign right on the main playable Z rail so it is always easy to see & click!
        arena.setBlockAndUpdate(new BlockPos(cx - STAGE_HALF_WIDTH + 1, y + 1, z),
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
        st.victoryActive = false;
        st.victoryCountdown = 0;
        st.defeatActive = false;
        st.defeatCountdown = 0;
        st.invulnTicks = 25;
        st.playerHp = MAX_PLAYER_HP;

        ServerLevel targetLevel = server.getLevel(st.returnDim);
        if (targetLevel == null) targetLevel = server.overworld();
        Vec3 pos = st.returnPos != null ? st.returnPos : Vec3.atCenterOf(targetLevel.getSharedSpawnPos());
        player.setHealth(player.getMaxHealth());
        player.teleportTo(targetLevel, pos.x, pos.y + 0.25, pos.z, player.getYRot(), player.getXRot());
        sendPopup(player, victory ? "A KNOCKOUT!" : "STAGE EXIT", victory ? 0xFFD452 : 0xB8C7D6, 36);
        syncState(player, st, null);
    }

    public static void damagePlayerInArena(ServerPlayer player, float rawDamage) {
        PlayerState st = STATES.get(player.getUUID());
        if (st == null || !st.inArena) {
            player.hurt(player.damageSources().magic(), rawDamage);
            return;
        }
        if (st.invulnTicks > 0 || st.victoryActive || st.defeatActive) return;

        st.playerHp = Math.max(0, st.playerHp - 1);
        st.invulnTicks = 36; // Classic Cuphead i-frames (1.8s)!
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 0.85f, 1.0f);
        sendPlayerAnim(player, "cup_hurt", 2);
        sendPopup(player, st.playerHp > 0 ? "OUCH!" : "YOU DIED!", 0xFF4F5E, st.playerHp > 0 ? 18 : 68);

        if (st.playerHp <= 0) {
            st.defeatActive = true;
            st.defeatCountdown = 72; // 3.6s progress track screen then clean return!
            st.autoFire = false;
            clearBossProjectiles(player.serverLevel(), st.activeBoss);
        }
        syncState(player, st, findActiveBoss(player, st));
    }

    public static void onEntityDeath(LivingEntity entity) {
        if (entity instanceof AbstractCupBossEntity boss && entity.level() instanceof ServerLevel sl) {
            sl.playSound(null, boss.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                    SoundSource.HOSTILE, 1.0f, 1.0f);
            broadcastVfx(sl, S2CSpawnVfxPacket.Kind.KO_CASCADE,
                    boss.getX(), boss.getY() + 2.5, boss.getZ(), 0, 0, 0xFFD452, 1.55f, 40);
            broadcastVfx(sl, S2CSpawnVfxPacket.Kind.EXPLOSION_DOME,
                    boss.getX(), boss.getY() + 2.5, boss.getZ(), 0, 0, boss.getBossType().getTrimColor(), 2.4f, 26);

            for (ServerPlayer sp : sl.players()) {
                PlayerState st = STATES.get(sp.getUUID());
                if (st != null && boss.getUUID().equals(st.bossEntityUuid)) {
                    st.bossEntityUuid = null;
                    st.autoFire = false;
                    st.victoryActive = true;
                    st.victoryCountdown = 110; // 5.5s Results Grade Card then auto-return!
                    st.victoryGrade = GradeCalculator.evaluate(
                            st.arenaTimerTicks, st.playerHp, MAX_PLAYER_HP, st.parryCount, st.superCardsUsed);
                    clearBossProjectiles(sl, st.activeBoss);

                    // Deliver Soul Contract directly into player inventory so it's never lost!
                    ItemStack contract = new ItemStack(InkwellItems.SOUL_CONTRACT.get());
                    if (!sp.getInventory().add(contract)) {
                        sp.drop(contract, false);
                    }
                    sendPopup(sp, "KNOCKOUT!", 0xFFD452, 60);
                    sendPlayerAnim(sp, "cup_victory", 4);
                    sp.displayClientMessage(Component.literal("KNOCKOUT! Grade " + st.victoryGrade + " — Soul Contract claimed! Press X to leave now.")
                            .withStyle(ChatFormatting.GOLD), true);
                    syncState(sp, st, null);
                }
            }
        }
    }

    private static void clearBossProjectiles(ServerLevel sl, BossType boss) {
        if (boss == null) return;
        int cx = boss.getArenaOffsetX();
        AABB box = new AABB(cx - 32, STAGE_Y - 6, STAGE_Z - 14, cx + 32, STAGE_Y + 26, STAGE_Z + 14);
        for (BossAttackProjectile p : sl.getEntitiesOfClass(BossAttackProjectile.class, box)) {
            p.discard();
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

        // Auto-return countdown after Victory Results Card!
        if (st.victoryActive) {
            st.victoryCountdown--;
            if (st.victoryCountdown <= 0) {
                leaveArena(player, true);
                return;
            }
        }
        // Auto-return countdown after Defeat Progress Screen!
        if (st.defeatActive) {
            st.defeatCountdown--;
            if (st.defeatCountdown <= 0) {
                leaveArena(player, false);
                return;
            }
        }

        // Built-in toggleable hand-fired ability shooter!
        if (st.autoFire && st.shotCooldown <= 0 && !st.victoryActive && !st.defeatActive) {
            fireWeapon(player, st.weapon, false);
        }

        if (st.inArena) {
            if (!st.victoryActive && !st.defeatActive) {
                st.arenaTimerTicks++;
            }
            double clampedX = Math.max(st.stageMinX, Math.min(st.stageMaxX, player.getX()));
            if (Math.abs(player.getZ() - st.stageZ) > 0.14 || player.getX() != clampedX) {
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
                st.victoryActive = false;
                st.defeatActive = false;
            }
        }

        st.syncTicks++;
        if (st.syncTicks >= 3) {
            st.syncTicks = 0;
            syncState(player, st, findActiveBoss(player, st));
        }
    }

    public static void addHitCharge(ServerPlayer player, float damage) {
        PlayerState st = getOrCreate(player.getUUID());
        st.meter.addHitCharge(damage);
    }

    public static boolean fireWeapon(ServerPlayer player, WeaponType weapon, boolean isEx) {
        PlayerState st = getOrCreate(player.getUUID());
        if (st.victoryActive || st.defeatActive) return false;
        st.weapon = weapon;

        if (isEx) {
            if (!st.meter.consumeEx()) {
                player.displayClientMessage(Component.literal("Need 1 full Super Card for EX Shot!")
                        .withStyle(ChatFormatting.YELLOW), true);
                return false;
            }
            st.superCardsUsed += 1;
        } else if (st.shotCooldown > 0) {
            return false;
        }
        if (!isEx) {
            st.shotCooldown = weapon.getCooldownTicks();
        }

        Vec3 shootDir;
        Vec3 handOrigin;
        if (st.inArena) {
            double[] xy = AimEvaluator.computeDirXY(st.facingRight, st.verticalAim);
            shootDir = new Vec3(xy[0], xy[1], 0.0);
            handOrigin = new Vec3(
                    player.getX() + shootDir.x * 0.95,
                    player.getY() + 1.15 + shootDir.y * 0.45,
                    st.stageZ
            );
        } else {
            shootDir = player.getLookAngle().normalize();
            Vec3 side = shootDir.cross(new Vec3(0, 1, 0)).normalize().scale(0.32);
            handOrigin = player.getEyePosition().add(shootDir.scale(0.85)).add(side).add(0, -0.22, 0);
        }

        // Bold 3D comic starburst muzzle flash (NO dusty particles!)
        if (player.level() instanceof ServerLevel sl) {
            broadcastVfx(sl, isEx ? S2CSpawnVfxPacket.Kind.EXPLOSION_DOME : S2CSpawnVfxPacket.Kind.MUZZLE_STAR,
                    handOrigin.x, handOrigin.y, handOrigin.z, shootDir.x, shootDir.y,
                    weapon.getColorHex(), isEx ? 1.15f : 0.62f, isEx ? 10 : 5);
        }

        int pellets = isEx ? (weapon == WeaponType.SPREAD ? 8 : 1) : weapon.getPellets();
        float halfCone = isEx ? 180.0f : weapon.getSpreadDegrees();
        float[] angles = ParryEvaluator.computeSpreadAngles(pellets, halfCone);

        for (float deg : angles) {
            double rad = Math.toRadians(deg);
            Vec3 dir;
            if (deg == 0.0f) {
                dir = shootDir;
            } else {
                double cos = Math.cos(rad);
                double sin = Math.sin(rad);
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
        if (st.doubleJumpCooldown <= 0) {
            st.doubleJumpCooldown = 8;
            player.setDeltaMovement(v.x, Math.max(0.62, v.y + 0.25), v.z);
            player.hurtMarked = true;
            player.fallDistance = 0.0f;
            if (player.level() instanceof ServerLevel sl) {
                broadcastVfx(sl, S2CSpawnVfxPacket.Kind.DASH_PUFF,
                        player.getX(), player.getY() + 0.3, player.getZ(), 0, 0, 0xFF8BE8, 0.85f, 10);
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
                st.parryCount++;
                st.dashCooldown = 0;
                st.doubleJumpCooldown = 0;
                st.invulnTicks = Math.max(st.invulnTicks, 16);
                Vec3 v = player.getDeltaMovement();
                player.setDeltaMovement(v.x, ParryEvaluator.PARRY_BOUNCE_Y, v.z);
                player.hurtMarked = true;
                player.fallDistance = 0.0f;
                player.level().playSound(null, player.blockPosition(), SoundEvents.ANVIL_LAND,
                        SoundSource.PLAYERS, 0.75f, 1.9f);
                sendPopup(player, "PARRY!", 0xFF5CE1, 24);
                syncState(player, st, findActiveBoss(player, st));
                return true;
            }
        }
        return false;
    }

    public static boolean performSmokeDash(ServerPlayer player) {
        PlayerState st = getOrCreate(player.getUUID());
        if (st.dashCooldown > 0) return false;
        st.dashCooldown = 18;
        st.invulnTicks = Math.max(st.invulnTicks, 12);
        double vx = st.inArena ? (st.facingRight ? 1.25 : -1.25) : player.getLookAngle().x * 1.25;
        double vz = st.inArena ? 0.0 : player.getLookAngle().z * 1.25;
        player.setDeltaMovement(vx, Math.max(0.08, player.getDeltaMovement().y * 0.25), vz);
        player.hurtMarked = true;
        if (player.level() instanceof ServerLevel sl) {
            broadcastVfx(sl, S2CSpawnVfxPacket.Kind.DASH_PUFF,
                    player.getX(), player.getY() + 0.85, player.getZ(), vx, 0, 0xFFF6E0, 1.15f, 12);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP,
                SoundSource.PLAYERS, 0.55f, 1.75f);
        sendPlayerAnim(player, "cup_dash", 2);
        return true;
    }

    public static boolean performSuperArt(ServerPlayer player) {
        PlayerState st = getOrCreate(player.getUUID());
        if (st.victoryActive || st.defeatActive) return false;
        if (!st.meter.consumeSuper()) {
            player.displayClientMessage(Component.literal("Need 5 full Super Cards! (Double-tap Space on pink spheres)")
                    .withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        st.superCardsUsed += 5;
        SuperArtType art = st.superArt;
        st.invulnTicks = Math.max(st.invulnTicks, art.getDurationTicks());
        sendPlayerAnim(player, art.getPlayerAnim(), 3);
        sendPopup(player, art.getDisplayName().toUpperCase() + "!", 0xFFD452, 42);

        ServerLevel sl = player.serverLevel();
        switch (art) {
            case ENERGY_BEAM -> {
                sl.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 1.2f);
                AABB beamBox = player.getBoundingBox().inflate(26.0, 4.0, 4.0);
                for (LivingEntity target : sl.getEntitiesOfClass(LivingEntity.class, beamBox, e -> e != player && !(e instanceof Player))) {
                    target.invulnerableTime = 0;
                    target.hurt(sl.damageSources().magic(), art.getTotalDamage());
                }
                broadcastVfx(sl, S2CSpawnVfxPacket.Kind.SUPER_BEAM,
                        player.getX(), player.getY() + 1.2, player.getZ(),
                        st.facingRight ? 1.0 : -1.0, 0.0, 0x3FD8FF, 1.35f, 26);
            }
            case INVINCIBILITY_INK -> {
                sl.playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.85f, 1.3f);
                st.invulnTicks = Math.max(st.invulnTicks, 120);
                broadcastVfx(sl, S2CSpawnVfxPacket.Kind.SUPER_AURA,
                        player.getX(), player.getY() + 0.5, player.getZ(), 0, 0, 0xFFD452, 1.2f, 110);
            }
            case GIANT_PHANTOM -> {
                sl.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.95f, 0.85f);
                sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(26.0),
                                e -> e != player && !(e instanceof Player))
                        .stream()
                        .min(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
                        .ifPresent(target -> {
                            target.invulnerableTime = 0;
                            target.hurt(sl.damageSources().magic(), art.getTotalDamage());
                            broadcastVfx(sl, S2CSpawnVfxPacket.Kind.SUPER_PHANTOM,
                                    target.getX(), target.getY() + 2.0, target.getZ(), 0, 0, 0xFFE89E, 1.5f, 26);
                        });
            }
        }
        syncState(player, st, findActiveBoss(player, st));
        return true;
    }

    public static WeaponType cycleWeapon(ServerPlayer player) {
        PlayerState st = getOrCreate(player.getUUID());
        st.weapon = st.weapon.next();
        sendPopup(player, st.weapon.getDisplayName().toUpperCase(), st.weapon.getColorHex(), 18);
        syncState(player, st, findActiveBoss(player, st));
        return st.weapon;
    }

    public static SuperArtType cycleSuperArt(ServerPlayer player) {
        PlayerState st = getOrCreate(player.getUUID());
        st.superArt = st.superArt.next();
        sendPopup(player, "ART: " + st.superArt.getDisplayName().toUpperCase(), 0xFFD452, 20);
        syncState(player, st, findActiveBoss(player, st));
        return st.superArt;
    }

    public static void fillSuperMeter(ServerPlayer player) {
        PlayerState st = getOrCreate(player.getUUID());
        st.meter.setCharge(SuperMeterEngine.MAX_CHARGE);
        sendPopup(player, "SUPER READY!", 0xFFD452, 28);
        syncState(player, st, findActiveBoss(player, st));
    }

    private static AbstractCupBossEntity findActiveBoss(ServerPlayer player, PlayerState st) {
        if (st.bossEntityUuid == null) return null;
        Entity e = player.serverLevel().getEntity(st.bossEntityUuid);
        return e instanceof AbstractCupBossEntity b ? b : null;
    }

    private static void syncState(ServerPlayer player, PlayerState st, AbstractCupBossEntity boss) {
        float bossHp = boss != null ? boss.getHealth() : 0.0f;
        float bossMax = boss != null ? boss.getMaxHealth() : (st.activeBoss != null ? st.activeBoss.getMaxHealth() : 1.0f);
        int bossPhase = boss != null ? boss.getPhase() : (st.victoryActive ? 3 : 0);
        String bossId = st.activeBoss != null ? st.activeBoss.getId() : BossType.BARON_ROOT.getId();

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
                        st.verticalAim,
                        st.playerHp,
                        MAX_PLAYER_HP,
                        st.parryCount,
                        st.superCardsUsed,
                        st.victoryActive,
                        st.victoryCountdown,
                        st.victoryGrade,
                        st.defeatActive,
                        st.arenaTimerTicks,
                        (float) player.getX()
                ));
    }

    public static void broadcastVfx(ServerLevel level, S2CSpawnVfxPacket.Kind kind,
                                    double x, double y, double z, double dx, double dy,
                                    int colorHex, float scale, int durationTicks) {
        InkwellNetwork.CHANNEL.send(
                PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(x, y, z, 64.0, level.dimension())),
                new S2CSpawnVfxPacket(kind.ordinal(), x, y, z, dx, dy, colorHex, scale, durationTicks)
        );
    }

    public static void sendPopup(ServerPlayer player, String text, int colorHex, int durationTicks) {
        InkwellNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new S2CVfxPopupPacket(text, colorHex, durationTicks));
    }

    public static void sendPlayerAnim(ServerPlayer player, String animName, int fadeTicks) {
        InkwellNetwork.CHANNEL.send(
                PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new S2CPlayerAnimPacket(player.getId(), animName, fadeTicks));
    }

    private ArenaManager() {}
}
