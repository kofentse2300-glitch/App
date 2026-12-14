package dev.regen;

import dev.regen.entity.Corpse;
import dev.regen.entity.Mech;
import dev.regen.entity.RocketArm;
import dev.regen.entity.SeveredPart;
import dev.regen.net.Net;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The five active powers. */
public final class Abilities {
    public static final int SKATE = 0, ARM = 1, HUG = 2, MECH = 3, RECALL = 4, PUNCH = 5, STOMP = 6,
            HOST = 7, SNAP = 8, DROP = 9, JUMP = 10, PRIMARY = 11, SPECIAL = 12;
    public static final int SINK_TICKS = 45;

    private static final Map<UUID, LivingEntity> TARGET = new HashMap<>();
    private static final Map<UUID, Integer> TIMER = new HashMap<>();

    public static boolean canHurt(Entity owner, LivingEntity e) {
        return e != owner && e.isAlive() && !(e instanceof ArmorStand) && !(e instanceof Mech)
                && !(e instanceof OwnableEntity pet && owner != null && owner.getUUID().equals(pet.getOwnerUUID()));
    }

    /** Damages and throws everything around a point, with a great deal of blood. */
    public static void bloodBlast(ServerLevel level, ServerPlayer owner, Vec3 at, double radius, float damage) {
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(radius))) {
            double d = e.position().add(0, e.getBbHeight() / 2, 0).distanceTo(at);
            if (d > radius || !canHurt(owner, e)) continue;
            e.invulnerableTime = 0;
            e.hurt(owner == null ? level.damageSources().generic() : level.damageSources().explosion(owner, owner),
                    (float) (damage * (1 - 0.5 * d / radius)));
            Vec3 push = e.position().subtract(at).multiply(1, 0, 1).normalize().scale(1.1 * (1 - d / radius) + 0.3);
            e.setDeltaMovement(push.x, 0.45, push.z);
            e.hurtMarked = true;
            Regen.blood(level, e.getX(), e.getY() + e.getBbHeight() / 2, e.getZ(), 20, 0.25, 0.2);
        }
        int n = (int) radius;
        Regen.blood(level, at.x, at.y, at.z, 30 * n, 0.3, 0.12 * n);
        for (int i = 0; i < n * 4; i++) {
            double a = level.random.nextDouble() * Math.PI * 2, r = Math.sqrt(level.random.nextDouble()) * radius;
            Regen.blood(level, at.x + Math.cos(a) * r, at.y + level.random.nextDouble() * 2, at.z + Math.sin(a) * r, 3, 0.2, 0.05);
        }
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, n, radius / 4, 0.5, radius / 4, 0);
        level.playSound(null, BlockPos.containing(at), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2, 0.8f);
        level.playSound(null, BlockPos.containing(at), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 3, 0.4f);
    }

    /** The creature the player means: close to the crosshair first, then simply close. */
    public static LivingEntity target(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range))) {
            if (!canHurt(p, e)) continue;
            Vec3 to = e.position().add(0, e.getBbHeight() / 2, 0).subtract(eye);
            double d = to.length();
            if (d > range || !p.hasLineOfSight(e)) continue;
            double score = d + (1 - to.normalize().dot(look)) * 40;
            if (score < bestScore) {
                bestScore = score;
                best = e;
            }
        }
        return best;
    }

    private static void say(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }

    public static void use(ServerPlayer p, int id) {
        if (!p.isAlive() || p.isSpectator()) return;
        Body b = Regen.body(p);
        if (p.getVehicle() instanceof Mech mech) {
            if (id == PUNCH) mech.punch();
            else if (id == STOMP) mech.stomp();
            else if (id == MECH && mech.ready()) {
                p.stopRiding();
                mech.crumble();
            }
            return;
        }
        if (id == PUNCH || id == STOMP) return;
        if (b.sinking > 0 || b.hug != 0) return;
        if (id == HOST || id == SNAP || id == PRIMARY || id == SPECIAL) {
            HostPowers.use(p, id);
            Net.sync(p, b);
            return;
        }
        if (b.hosting() && id != RECALL) {
            say(p, "Leave this body first (V)");
            return;
        }
        if (id == DROP) {
            drop(p, b);
            Net.sync(p, b);
            return;
        }
        if (id == JUMP) {
            jump(p, b);
            Net.sync(p, b);
            return;
        }
        if (id != RECALL && (b.ragdoll() || b.stump)) {
            say(p, "Your body has to grow back first");
            return;
        }
        switch (id) {
            case SKATE -> {
                if (b.skating) b.skating = false;
                else if (b.legsGone() > 0) say(p, "You need both legs to skate");
                else b.skating = true;
            }
            case ARM -> {
                if (b.cd[0] > 0) return;
                int main = Regen.armFor(p, net.minecraft.world.InteractionHand.MAIN_HAND);
                int arm = !b.gone[main] ? main : !b.gone[Body.RARM] ? Body.RARM : !b.gone[Body.LARM] ? Body.LARM : -1;
                if (arm < 0) {
                    say(p, "You have no arm to launch");
                    return;
                }
                RocketArm.launch(p, target(p, 48), arm);
                Regen.sever(p, arm, false);
                b.cd[0] = 30;
            }
            case HUG -> {
                if (b.cd[1] > 0) return;
                if (b.legsGone() > 0 || b.gone[Body.RARM] || b.gone[Body.LARM] || b.gone[Body.TORSO]) {
                    say(p, "A blood hug needs your whole body");
                    return;
                }
                LivingEntity t = target(p, 28);
                if (t == null) {
                    say(p, "Nothing to hug");
                    return;
                }
                TARGET.put(p.getUUID(), t);
                TIMER.put(p.getUUID(), 0);
                b.hug = 1;
                b.skating = false;
            }
            case MECH -> {
                if (b.cd[2] > 0) return;
                if (!p.onGround()) {
                    say(p, "Stand on the ground to call the mech");
                    return;
                }
                b.sinking = 1;
                b.skating = false;
            }
            case RECALL -> {
                if (b.cd[3] > 0) return;
                int n = 0;
                for (SeveredPart s : p.serverLevel().getEntitiesOfClass(SeveredPart.class, p.getBoundingBox().inflate(48)))
                    if (s.recall(p)) n++;
                say(p, n == 0 ? "No parts of yours lie nearby" : "Calling " + n + " parts back");
                if (n > 0) b.cd[3] = 160;
            }
            default -> {
            }
        }
        Net.sync(p, b);
    }

    /** Lets go of a random arm or leg on purpose. */
    private static void drop(ServerPlayer p, Body b) {
        if (b.cd[6] > 0 || b.stump) return;
        List<Integer> have = new ArrayList<>();
        for (int i = Body.RARM; i <= Body.LLEG; i++) if (!b.gone[i]) have.add(i);
        if (have.isEmpty()) {
            say(p, "You have no limb left to drop");
            return;
        }
        Regen.sever(p, have.get(p.getRandom().nextInt(have.size())), true, true);
        b.cd[6] = 40;
    }

    private static net.minecraft.world.entity.Mob eater(ServerPlayer p, Body b) {
        return b.eater != null && p.serverLevel().getEntity(b.eater) instanceof net.minecraft.world.entity.Mob m && m.isAlive() ? m : null;
    }

    private static SeveredPart limb(ServerPlayer p) {
        SeveredPart newest = null;
        for (SeveredPart s : p.serverLevel().getEntitiesOfClass(SeveredPart.class, p.getBoundingBox().inflate(128),
                s -> p.getUUID().equals(s.owner()) && s.part() >= Body.RARM && s.isAlive()))
            if (newest == null || s.bait() && !newest.bait() || s.bait() == newest.bait() && s.tickCount < newest.tickCount) newest = s;
        return newest;
    }

    static int jumpKind(ServerPlayer p, Body b) {
        return b.hosting() ? 0 : eater(p, b) != null ? 2 : limb(p) != null ? 1 : 0;
    }

    /** Moves your mind out of this body: into a creature that ate part of you, or into a limb you left lying. */
    private static void jump(ServerPlayer p, Body b) {
        net.minecraft.world.entity.Mob m = eater(p, b);
        SeveredPart s = m == null ? limb(p) : null;
        if (m == null && s == null) {
            say(p, "Drop a limb first (N)");
            return;
        }
        // what you leave behind rots where it stands
        int mask = 0;
        for (int i = 0; i < Body.PARTS; i++) if (b.gone[i]) mask |= 1 << i;
        Corpse.leaveBody(p, mask);
        if (m != null) {
            for (int i = 0; i < Body.PARTS; i++) {
                b.gone[i] = false;
                b.grow[i] = 0;
                b.hp[i] = Body.MAX[i];
            }
            b.stump = false;
            b.anchor = -1;
            b.eater = null;
            HostPowers.possess(p, m);
            say(p, "You grow inside it and take control");
        } else {
            int part = s.part();
            for (int i = 0; i < Body.PARTS; i++) {
                b.gone[i] = i != part;
                b.grow[i] = 0;
                b.hp[i] = i == part ? Body.MAX[i] : 0;
            }
            b.stump = true;
            b.anchor = part;
            b.skating = false;
            p.teleportTo(s.getX(), s.getY(), s.getZ());
            s.discard();
            say(p, "Growing back from your " + Body.NAMES[part]);
        }
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 2, 0.6f);
        Regen.blood(p.serverLevel(), p.getX(), p.getY() + 0.5, p.getZ(), 40, 0.3, 0.1);
    }

    static void tick(ServerPlayer p, Body b) {
        ServerLevel level = p.serverLevel();
        if (b.skating) skate(p, b, level);
        if (b.hug != 0) hug(p, b, level);
        if (b.sinking > 0) sink(p, b, level);
    }

    private static void skate(ServerPlayer p, Body b, ServerLevel level) {
        if (b.legsGone() > 0) {
            b.skating = false;
            return;
        }
        if (p.tickCount % 2 == 0) {
            Vec3 look = Vec3.directionFromRotation(0, p.yBodyRot);
            Vec3 side = new Vec3(-look.z, 0, look.x).scale(0.14);
            for (int s = -1; s <= 1; s += 2) {
                Vec3 foot = p.position().add(side.scale(s));
                level.sendParticles(Regenesis.POOL.get(), foot.x, foot.y + 0.02, foot.z, 1, 0.05, 0, 0.05, 0);
                Regen.blood(level, foot.x, foot.y + 0.1, foot.z, 2, 0.06, 0.08);
            }
        }
        if (p.tickCount % 8 == 0)
            level.playSound(null, p.blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.PLAYERS, 0.35f, 0.7f);
        // about fifteen seconds of skating wears both legs down to nothing
        float wear = 13f / 300;
        b.hp[Body.RLEG] -= wear;
        b.hp[Body.LLEG] -= wear;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(0.6, 0, 0.6)))
            if (canHurt(p, e)) e.hurt(level.damageSources().playerAttack(p), 5);
        if (b.hp[Body.RLEG] <= 0) Regen.sever(p, Body.RLEG, false);
        if (b.hp[Body.LLEG] <= 0) Regen.sever(p, Body.LLEG, false);
    }

    private static void hug(ServerPlayer p, Body b, ServerLevel level) {
        LivingEntity t = TARGET.get(p.getUUID());
        int time = TIMER.merge(p.getUUID(), 1, Integer::sum);
        if (b.hug == 1) {
            if (t == null || !t.isAlive() || time > 40) {
                b.hug = 0;
                return;
            }
            Vec3 to = t.position().subtract(p.position());
            if (to.horizontalDistance() < t.getBbWidth() / 2 + 1.1 && Math.abs(to.y) < 2.5) {
                b.hug = 2;
                TIMER.put(p.getUUID(), 0);
                p.setDeltaMovement(Vec3.ZERO);
                p.hurtMarked = true;
                level.playSound(null, p.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.5f, 0.6f);
                return;
            }
            Vec3 v = to.normalize().scale(1.15);
            p.setDeltaMovement(v.x, Math.max(v.y, to.y > 0.5 ? 0.3 : 0.02), v.z);
            p.hurtMarked = true;
            p.fallDistance = 0;
            level.sendParticles(Regenesis.POOL.get(), p.getX(), p.getY() + 0.02, p.getZ(), 1, 0.1, 0, 0.1, 0);
            return;
        }
        // squeezing
        if (t != null && t.isAlive()) {
            t.setDeltaMovement(Vec3.ZERO);
            t.hurtMarked = true;
        }
        Regen.blood(level, p.getX(), p.getY() + 1.1, p.getZ(), 2 + time / 3, 0.3, 0.05);
        if (time % 5 == 0)
            level.playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2, 0.8f + time * 0.03f);
        if (time < 25) return;
        b.hug = 0;
        b.stump = true;
        b.cd[1] = 400;
        bloodBlast(level, p, p.position().add(0, 1, 0), 15, 60);
        for (int part : new int[]{Body.HEAD, Body.RARM, Body.LARM, Body.TORSO}) Regen.sever(p, part, false);
        TARGET.remove(p.getUUID());
    }

    private static List<BlockState> ground(ServerPlayer p) {
        List<BlockState> found = new ArrayList<>();
        BlockPos feet = p.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-3, -3, -3), feet.offset(3, 0, 3))) {
            BlockState s = p.level().getBlockState(pos);
            if (s.getRenderShape() == RenderShape.MODEL && s.isCollisionShapeFullBlock(p.level(), pos) && !found.contains(s)) {
                found.add(s);
                if (found.size() == 4) break;
            }
        }
        if (found.isEmpty()) found.add(net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        return found;
    }

    private static void sink(ServerPlayer p, Body b, ServerLevel level) {
        b.sinking++;
        BlockState under = ground(p).get(0);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under), p.getX(), p.getY() + 0.1, p.getZ(), 25, 0.9, 0.1, 0.9, 0.3);
        if (b.sinking % 7 == 0)
            level.playSound(null, p.blockPosition(), under.getSoundType().getBreakSound(), SoundSource.PLAYERS, 2, 0.5f);
        if (b.sinking % 2 == 0) Net.sync(p, b);
        if (b.sinking < SINK_TICKS) return;
        b.sinking = 0;
        b.cd[2] = 200;
        Mech.rise(p, ground(p));
        Net.sync(p, b);
    }
}
