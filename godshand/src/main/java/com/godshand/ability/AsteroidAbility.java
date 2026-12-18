package com.godshand.ability;

import com.godshand.network.AsteroidFxPacket;
import com.godshand.network.ModNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

public final class AsteroidAbility {
    public static final int IMPACT_TICK = 86;
    private static final double MAX_RANGE = 96.0;
    private static final int CRATER_RADIUS = 10;

    private AsteroidAbility() {}

    public static void cast(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 target = findImpactTarget(player, level);
        long seed = level.random.nextLong();
        UUID casterUuid = player.getUUID();
        int casterId = player.getId();

        // Activation audio
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE,
                SoundSource.PLAYERS, 1.8f, 0.55f);
        level.playSound(null, player.blockPosition(), SoundEvents.END_PORTAL_SPAWN,
                SoundSource.PLAYERS, 1.4f, 0.65f);

        // Cutscene + summon packet to caster
        ModNetwork.sendToPlayer(player, new AsteroidFxPacket(
                casterId, target.x, target.y, target.z, seed, true, false));

        // World VFX only for nearby observers (no cutscene takeover for them)
        for (ServerPlayer other : level.players()) {
            if (other.getId() != casterId && other.distanceToSqr(target) < 180.0 * 180.0) {
                ModNetwork.sendToPlayer(other, new AsteroidFxPacket(
                        casterId, target.x, target.y, target.z, seed, false, false));
            }
        }

        TaskScheduler.schedule(new TaskScheduler.ServerTask() {
            int ticks = 0;

            @Override
            public boolean tick() {
                ticks++;
                if (ticks == 22) {
                    level.playSound(null, BlockPos.containing(target), SoundEvents.WITHER_SPAWN,
                            SoundSource.MASTER, 1.5f, 0.45f);
                }
                if (ticks == 62) {
                    level.playSound(null, BlockPos.containing(target), SoundEvents.BLAZE_SHOOT,
                            SoundSource.MASTER, 2.5f, 0.4f);
                    level.playSound(null, BlockPos.containing(target), SoundEvents.ELDER_GUARDIAN_CURSE,
                            SoundSource.MASTER, 1.2f, 0.5f);
                }
                if (ticks >= IMPACT_TICK) {
                    ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterUuid);
                    executeImpact(level, caster, casterId, target, seed);
                    return true;
                }
                return false;
            }
        });
    }

    private static Vec3 findImpactTarget(ServerPlayer player, ServerLevel level) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(MAX_RANGE));

        BlockHitResult hit = level.clip(new ClipContext(
                eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (hit.getType() == HitResult.Type.BLOCK) {
            return hit.getLocation();
        }
        Vec3 flatTarget = eye.add(look.scale(48.0));
        int x = Mth.floor(flatTarget.x);
        int z = Mth.floor(flatTarget.z);
        int topY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return new Vec3(x + 0.5, Math.max(level.getMinBuildHeight() + 4, topY), z + 0.5);
    }

    private static void executeImpact(ServerLevel level, ServerPlayer caster, int casterId, Vec3 target, long seed) {
        BlockPos center = BlockPos.containing(target);

        // Broadcast impact phase packet for impact frames + shockwaves + plasma dome
        ModNetwork.sendNear(level, target.x, target.y, target.z, 220.0,
                new AsteroidFxPacket(casterId, target.x, target.y, target.z, seed, false, true));

        // Layered seismic audio
        level.playSound(null, center, SoundEvents.GENERIC_EXPLODE, SoundSource.MASTER, 5.0f, 0.42f);
        level.playSound(null, center, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.MASTER, 4.0f, 0.5f);
        level.playSound(null, center, SoundEvents.TRIDENT_THUNDER, SoundSource.MASTER, 3.5f, 0.6f);

        // Crater excavation with scorched molten geology
        RandomSource rand = RandomSource.create(seed);
        int r = CRATER_RADIUS;
        int depth = 7;
        BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();
        for (int dx = -r - 2; dx <= r + 2; dx++) {
            for (int dz = -r - 2; dz <= r + 2; dz++) {
                double distSq = dx * dx + dz * dz;
                double wobble = Math.sin(dx * 0.45 + seed) * 1.1 + Math.cos(dz * 0.5 - seed * 0.5) * 1.1;
                double effectiveDist = Math.sqrt(distSq) + wobble * 0.45;
                if (effectiveDist > r + 2.0) continue;

                for (int dy = depth + 4; dy >= -depth - 2; dy--) {
                    mpos.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (!level.isInWorldBounds(mpos)) continue;

                    double ellipsoid = (dx * dx + dz * dz) / (double) (r * r)
                            + (dy * dy) / (double) (depth * depth);
                    BlockState existing = level.getBlockState(mpos);
                    if (existing.isAir() || existing.is(Blocks.BEDROCK) || existing.getDestroySpeed(level, mpos) < 0) {
                        continue;
                    }

                    if (ellipsoid < 0.88 + wobble * 0.05) {
                        level.setBlock(mpos, Blocks.AIR.defaultBlockState(), 2);
                    } else if (ellipsoid < 1.16) {
                        float roll = rand.nextFloat();
                        BlockState scorch;
                        if (dy <= -2 && roll < 0.36f) {
                            scorch = Blocks.MAGMA_BLOCK.defaultBlockState();
                        } else if (roll < 0.28f) {
                            scorch = Blocks.OBSIDIAN.defaultBlockState();
                        } else if (roll < 0.50f) {
                            scorch = Blocks.BLACKSTONE.defaultBlockState();
                        } else if (roll < 0.72f) {
                            scorch = Blocks.BASALT.defaultBlockState();
                        } else {
                            scorch = Blocks.DEEPSLATE.defaultBlockState();
                        }
                        level.setBlock(mpos, scorch, 2);
                    } else if (effectiveDist <= r + 1.5 && dy >= 0 && rand.nextFloat() < 0.06f) {
                        BlockState above = level.getBlockState(mpos.above());
                        if (above.isAir()) {
                            level.setBlock(mpos.above(), Blocks.FIRE.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }

        // Massive radial shockwave damage and knockback
        double blastRadius = 24.0;
        AABB box = new AABB(
                target.x - blastRadius, target.y - blastRadius * 0.75, target.z - blastRadius,
                target.x + blastRadius, target.y + blastRadius, target.z + blastRadius
        );
        List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, box);
        for (LivingEntity e : entities) {
            if (e.getId() == casterId) continue;
            double dist = e.position().distanceTo(target);
            if (dist > blastRadius) continue;

            double falloff = 1.0 - (dist / blastRadius);
            float dmg = (float) (10.0 + 36.0 * falloff * falloff);
            if (caster != null) {
                e.hurt(level.damageSources().indirectMagic(caster, caster), dmg);
            } else {
                e.hurt(level.damageSources().magic(), dmg);
            }
            e.setSecondsOnFire((int) (3 + 7 * falloff));

            Vec3 push = e.position().subtract(target);
            if (push.lengthSqr() < 0.001) push = new Vec3(0, 1, 0);
            push = push.normalize();
            e.push(push.x * (1.2 + 2.4 * falloff), 0.75 + 1.3 * falloff, push.z * (1.2 + 2.4 * falloff));
            e.hurtMarked = true;
        }
    }
}
