package dev.saint.combat;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;

/** One flying air slash. It homes in on its target and draws a glowing crescent. */
final class Slash {
    final ServerLevel level;
    final ServerPlayer owner;
    Vec3 pos, dir;
    LivingEntity target;
    final float damage, roll, homing, size;
    final int form;
    final boolean pierce;
    int life = 16;
    final Set<Integer> hit = new HashSet<>();

    Slash(ServerLevel level, ServerPlayer owner, Vec3 pos, Vec3 dir, LivingEntity target, float damage, float roll, float homing, float size, int form, boolean pierce) {
        this.level = level;
        this.owner = owner;
        this.pos = pos;
        this.dir = dir.normalize();
        this.target = target;
        this.damage = damage;
        this.roll = roll;
        this.homing = homing;
        this.size = size;
        this.form = form;
        this.pierce = pierce;
    }

    static Vector3f color(int form) {
        return switch (form) {
            case Combat.ONI -> new Vector3f(1f, 0.22f, 0.08f);
            case Combat.SEA -> new Vector3f(0.15f, 0.95f, 0.9f);
            case Combat.DRAGON -> new Vector3f(1f, 0.78f, 0.18f);
            default -> new Vector3f(0.6f, 0.88f, 1f);
        };
    }

    /** @return true while still flying */
    boolean tick() {
        if (--life < 0) return false;
        if (target != null && target.isAlive()) {
            Vec3 want = target.getBoundingBox().getCenter().subtract(pos);
            if (want.lengthSqr() > 0.01) dir = dir.scale(1 - homing).add(want.normalize().scale(homing)).normalize();
        }
        Vec3 next = pos.add(dir.scale(1.5));
        var clip = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        boolean blocked = clip.getType() != HitResult.Type.MISS;
        if (blocked) next = clip.getLocation();
        pos = next;
        draw();
        var box = new net.minecraft.world.phys.AABB(pos, pos).inflate(size * 0.9 + 0.5);
        PS s = Combat.ps(owner);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, x -> Combat.foeOf(x, owner))) {
            if (!hit.add(e.getId())) continue;
            Combat.hit(owner, e, damage, s, false);
            if (!pierce) return false;
        }
        if (blocked) {
            level.sendParticles(ParticleTypes.CRIT, pos.x, pos.y, pos.z, 8, 0.3, 0.3, 0.3, 0.2);
            return false;
        }
        return true;
    }

    private void draw() {
        Vec3 h = Math.abs(dir.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = dir.cross(h).normalize();
        Vec3 up = right.cross(dir).normalize();
        double c = Math.cos(roll), s = Math.sin(roll);
        Vec3 a = right.scale(c).add(up.scale(s));
        var col = color(form);
        var big = new DustParticleOptions(col, 1.5f);
        var small = new DustParticleOptions(new Vector3f(1f, 1f, 1f), 1.0f);
        double r = size * 1.6;
        Vec3 center = pos.subtract(dir.scale(r * 0.55));
        for (int i = -9; i <= 9; i++) {
            double ang = i / 9.0 * 1.2;
            Vec3 pt = center.add(dir.scale(Math.cos(ang) * r)).add(a.scale(Math.sin(ang) * r));
            level.sendParticles(big, pt.x, pt.y, pt.z, 1, 0, 0, 0, 0);
            if (i % 2 == 0) {
                Vec3 in = center.add(dir.scale(Math.cos(ang) * r * 0.86)).add(a.scale(Math.sin(ang) * r * 0.86));
                level.sendParticles(small, in.x, in.y, in.z, 1, 0, 0, 0, 0);
            }
        }
        level.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 1, 0.1, 0.1, 0.1, 0.01);
    }
}
