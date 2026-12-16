package com.spatialmod.ability;

import com.spatialmod.entity.SeveredChunkEntity;
import com.spatialmod.network.FxPacket;
import com.spatialmod.network.ModNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class Abilities {
    private Abilities() {
    }

    private static boolean affectable(Entity e, Entity owner) {
        return e != owner && e.isAlive() && !e.isSpectator() && !(e instanceof SeveredChunkEntity);
    }

    // ---------------------------------------------------------------- RIFT STEP (R)
    public static boolean rift(ServerPlayer p) {
        ServerLevel lv = p.serverLevel();
        Vec3 start = p.position();
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        double range = 26;
        BlockHitResult hit = lv.clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        double dist = hit.getType() == HitResult.Type.MISS ? range : eye.distanceTo(hit.getLocation()) - 0.7;
        Vec3 dest = null;
        for (double d = dist; d >= 1.0; d -= 0.5) {
            Vec3 feet = eye.add(look.scale(d)).subtract(0, p.getEyeHeight(), 0);
            AABB box = p.getBoundingBox().move(feet.x - p.getX(), feet.y - p.getY(), feet.z - p.getZ());
            if (lv.noCollision(p, box)) {
                dest = feet;
                break;
            }
        }
        if (dest == null) {
            p.displayClientMessage(Component.translatable("message.spatialmanipulation.blocked"), true);
            return false;
        }

        // the torn path slices everything along it
        Vec3 seg = dest.subtract(start);
        double segLen2 = Math.max(seg.lengthSqr(), 1.0E-4);
        for (LivingEntity le : lv.getEntitiesOfClass(LivingEntity.class, new AABB(start, dest).inflate(3.0), e -> affectable(e, p))) {
            double t = Mth.clamp(le.position().add(0, le.getBbHeight() / 2, 0).subtract(start).dot(seg) / segLen2, 0, 1);
            Vec3 closest = start.add(seg.scale(t)).add(0, 1, 0);
            if (closest.distanceTo(le.position().add(0, le.getBbHeight() / 2, 0)) < 2.2) {
                le.hurt(lv.damageSources().playerAttack(p), 9.0F);
                le.setDeltaMovement(le.getDeltaMovement().add(look.x * 0.6, 0.35, look.z * 0.6));
                le.hurtMarked = true;
            }
        }

        ModNetwork.sendFx(lv, new FxPacket(Ability.RIFT.ordinal(), p.getId(), start.x, start.y + 1.0, start.z,
                dest.x, dest.y + 1.0, dest.z, 0, 0), start.x, start.y, start.z);
        ModNetwork.sendFx(lv, new FxPacket(Ability.RIFT.ordinal(), -1, start.x, start.y + 1.0, start.z,
                dest.x, dest.y + 1.0, dest.z, 0, 0), dest.x, dest.y, dest.z);
        lv.playSound(null, start.x, start.y, start.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.6F, 0.6F);
        p.teleportTo(dest.x, dest.y, dest.z);
        p.fallDistance = 0;
        p.setDeltaMovement(look.scale(0.9));
        p.hurtMarked = true;
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20, 4, false, false));
        lv.playSound(null, dest.x, dest.y, dest.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.6F, 1.4F);
        lv.playSound(null, dest.x, dest.y, dest.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.4F, 0.5F);
        return true;
    }

    // ---------------------------------------------------------------- SINGULARITY (Z)
    public static boolean singularity(ServerPlayer p) {
        ServerLevel lv = p.serverLevel();
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        BlockHitResult hit = lv.clip(new ClipContext(eye, eye.add(look.scale(26)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 center = hit.getType() == HitResult.Type.MISS ? eye.add(look.scale(18)) : hit.getLocation().subtract(look.scale(1.5));
        if (hit.getType() != HitResult.Type.MISS && hit.getDirection() == net.minecraft.core.Direction.UP) {
            center = hit.getLocation().add(0, 2.5, 0);
        }
        final int duration = 90;
        final float radius = 14.0F;
        ModNetwork.sendFx(lv, new FxPacket(Ability.SINGULARITY.ordinal(), p.getId(), center.x, center.y, center.z, look.x, look.y, look.z, duration, radius),
                center.x, center.y, center.z);
        lv.playSound(null, center.x, center.y, center.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 3.0F, 0.4F);
        Tasks.add(lv, new SingularityTask(center, p.getUUID(), duration, radius));
        return true;
    }

    private static class SingularityTask implements Task {
        final Vec3 c;
        final UUID owner;
        final int duration;
        final float radius;
        int age;

        SingularityTask(Vec3 c, UUID owner, int duration, float radius) {
            this.c = c;
            this.owner = owner;
            this.duration = duration;
            this.radius = radius;
        }

        @Override
        public boolean tick(ServerLevel lv) {
            age++;
            Entity ownerE = lv.getEntity(owner);
            if (ownerE instanceof ServerPlayer sp && !sp.isAlive()) return true;
            double grow = Math.min(1.0, age / 10.0);
            double r = radius * grow;
            AABB box = new AABB(c, c).inflate(r);
            if (age < duration) {
                for (Entity e : lv.getEntities((Entity) null, box, x -> affectable(x, ownerE))) {
                    Vec3 mid = e.position().add(0, e.getBbHeight() / 2, 0);
                    Vec3 to = c.subtract(mid);
                    double dist = to.length();
                    if (dist > r || dist < 1.0E-3) continue;
                    Vec3 dir = to.scale(1.0 / dist);
                    double strength = 0.07 + 0.33 * (1.0 - dist / r);
                    Vec3 swirl = new Vec3(-dir.z, 0, dir.x).scale(0.06);
                    Vec3 v = e.getDeltaMovement().scale(0.55).add(dir.scale(strength)).add(swirl);
                    e.setDeltaMovement(v);
                    e.hurtMarked = true;
                    e.fallDistance = 0;
                    if (dist < 3.0 && age % 5 == 0 && e instanceof LivingEntity le) {
                        le.hurt(lv.damageSources().magic(), (float) (2.0 + (3.0 - dist)));
                    }
                }
                if (age % 12 == 0) {
                    lv.playSound(null, c.x, c.y, c.z, SoundEvents.PORTAL_AMBIENT, SoundSource.PLAYERS, 1.5F, 0.5F + age / 200.0F);
                }
                return false;
            }
            // collapse
            double R = radius + 2;
            for (Entity e : lv.getEntities((Entity) null, new AABB(c, c).inflate(R), x -> affectable(x, ownerE))) {
                Vec3 mid = e.position().add(0, e.getBbHeight() / 2, 0);
                Vec3 out = mid.subtract(c);
                double dist = Math.max(out.length(), 0.3);
                double f = Math.max(0, 1.0 - dist / R);
                Vec3 dir = out.scale(1.0 / dist);
                e.setDeltaMovement(dir.x * 2.4 * f, 0.5 + 0.9 * f, dir.z * 2.4 * f);
                e.hurtMarked = true;
                if (e instanceof LivingEntity le) le.hurt(lv.damageSources().magic(), (float) (3 + 14 * f));
            }
            lv.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 4.0F, 0.5F);
            lv.playSound(null, c.x, c.y, c.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 2.0F, 1.5F);
            ModNetwork.sendFx(lv, new FxPacket(FxPacket.SHAKE, -1, c.x, c.y, c.z, 0, 0, 0, 1.4F, 30), c.x, c.y, c.z);
            return true;
        }
    }

    // ---------------------------------------------------------------- DIMENSIONAL PRISON (G)
    public static boolean prison(ServerPlayer p) {
        ServerLevel lv = p.serverLevel();
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        double range = 28;
        Vec3 end = eye.add(look.scale(range));
        BlockHitResult bh = lv.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        double blockDist = bh.getType() == HitResult.Type.MISS ? range : eye.distanceTo(bh.getLocation());
        EntityHitResult eh = ProjectileUtil.getEntityHitResult(p, eye, end, p.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0),
                e -> affectable(e, p) && e.isPickable(), range * range);
        final double half = 3.5;
        Vec3 center;
        if (eh != null && eye.distanceTo(eh.getLocation()) <= blockDist) {
            Entity t = eh.getEntity();
            center = t.position().add(0, t.getBbHeight() / 2, 0);
        } else if (bh.getType() != HitResult.Type.MISS) {
            center = bh.getLocation().add(0, half, 0);
        } else {
            center = end;
        }
        final int duration = 160;
        ModNetwork.sendFx(lv, new FxPacket(Ability.PRISON.ordinal(), p.getId(), center.x, center.y, center.z, 0, 0, 0, duration, (float) half),
                center.x, center.y, center.z);
        lv.playSound(null, center.x, center.y, center.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 3.0F, 0.6F);
        lv.playSound(null, center.x, center.y, center.z, SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 3.0F, 0.5F);
        Tasks.add(lv, new PrisonTask(center, half, p.getUUID(), duration));
        return true;
    }

    private static class PrisonTask implements Task {
        final Vec3 c;
        final double half;
        final UUID owner;
        final int duration;
        int age;

        PrisonTask(Vec3 c, double half, UUID owner, int duration) {
            this.c = c;
            this.half = half;
            this.owner = owner;
            this.duration = duration;
        }

        @Override
        public boolean tick(ServerLevel lv) {
            age++;
            Entity ownerE = lv.getEntity(owner);
            if (age >= duration) {
                lv.playSound(null, c.x, c.y, c.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 4.0F, 0.6F);
                lv.playSound(null, c.x, c.y, c.z, SoundEvents.ENDER_DRAGON_HURT, SoundSource.PLAYERS, 1.0F, 1.6F);
                ModNetwork.sendFx(lv, new FxPacket(FxPacket.SHAKE, -1, c.x, c.y, c.z, 0, 0, 0, 0.6F, 15), c.x, c.y, c.z);
                return true;
            }
            AABB cube = new AABB(c.x - half, c.y - half, c.z - half, c.x + half, c.y + half, c.z + half);
            double wall = half - 0.45;
            for (Entity e : lv.getEntities((Entity) null, cube.inflate(2.0), x -> affectable(x, ownerE))) {
                Vec3 pos = e.position();
                Vec3 mid = pos.add(0, e.getBbHeight() / 2, 0);
                boolean inside = cube.contains(mid);
                if (inside) {
                    // frozen in warped space: clamp inside, kill momentum, counter gravity
                    double nx = Mth.clamp(pos.x, c.x - wall, c.x + wall);
                    double ny = Mth.clamp(pos.y, c.y - half + 0.05, c.y + half - e.getBbHeight() - 0.05);
                    double nz = Mth.clamp(pos.z, c.z - wall, c.z + wall);
                    if (nx != pos.x || ny != pos.y || nz != pos.z) {
                        e.teleportTo(nx, ny, nz);
                    }
                    double bob = Math.sin(age * 0.12 + e.getId()) * 0.01;
                    e.setDeltaMovement(0, 0.08 + bob, 0);
                    e.hurtMarked = true;
                    e.fallDistance = 0;
                    if (e instanceof LivingEntity le) {
                        le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 8, 6, false, false));
                        le.addEffect(new MobEffectInstance(MobEffects.GLOWING, 8, 0, false, false));
                        if (age % 20 == 0) le.hurt(lv.damageSources().magic(), 2.0F);
                    }
                } else {
                    // the outer wall repels anything trying to enter
                    AABB shell = cube.inflate(0.6);
                    if (shell.contains(mid)) {
                        Vec3 away = mid.subtract(c);
                        away = new Vec3(away.x, 0, away.z);
                        if (away.lengthSqr() < 1.0E-4) away = new Vec3(1, 0, 0);
                        away = away.normalize().scale(0.6);
                        e.setDeltaMovement(away.x, 0.15, away.z);
                        e.hurtMarked = true;
                    }
                }
            }
            return false;
        }
    }

    // ---------------------------------------------------------------- SPACE SHATTER (C)
    public static boolean shatter(ServerPlayer p) {
        ServerLevel lv = p.serverLevel();
        Vec3 c = p.position().add(0, 1.0, 0);
        final float maxR = 15.0F;
        ModNetwork.sendFx(lv, new FxPacket(Ability.SHATTER.ordinal(), p.getId(), c.x, c.y, c.z, 0, 0, 0, maxR, 0), c.x, c.y, c.z);
        lv.playSound(null, c.x, c.y, c.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 5.0F, 0.5F);
        lv.playSound(null, c.x, c.y, c.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 3.0F, 1.6F);
        lv.playSound(null, c.x, c.y, c.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.0F, 1.2F);
        Tasks.add(lv, new ShatterTask(c, p.getUUID(), maxR));
        return true;
    }

    private static class ShatterTask implements Task {
        final Vec3 c;
        final UUID owner;
        final float maxR;
        final Set<UUID> hit = new HashSet<>();
        double r = 0;

        ShatterTask(Vec3 c, UUID owner, float maxR) {
            this.c = c;
            this.owner = owner;
            this.maxR = maxR;
        }

        @Override
        public boolean tick(ServerLevel lv) {
            r += 1.0;
            Entity ownerE = lv.getEntity(owner);
            for (Entity e : lv.getEntities((Entity) null, new AABB(c, c).inflate(r + 1), x -> affectable(x, ownerE))) {
                if (hit.contains(e.getUUID())) continue;
                Vec3 mid = e.position().add(0, e.getBbHeight() / 2, 0);
                Vec3 out = mid.subtract(c);
                double dist = out.length();
                if (dist > r + 0.5) continue;
                hit.add(e.getUUID());
                Vec3 dir = dist < 1.0E-3 ? new Vec3(0, 1, 0) : out.scale(1.0 / dist);
                double f = Math.max(0.35, 1.0 - dist / (maxR + 2));
                e.setDeltaMovement(dir.x * 2.0 * f, 0.55 + 0.5 * f, dir.z * 2.0 * f);
                e.hurtMarked = true;
                if (e instanceof LivingEntity le) {
                    le.hurt(lv.damageSources().magic(), (float) (6 + 8 * f));
                    le.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1));
                }
            }
            return r >= maxR;
        }
    }
}
