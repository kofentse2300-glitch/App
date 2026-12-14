package dev.clay.crown.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.clay.crown.net.Net;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Squash-and-stretch for mobs, with a jelly wobble when you let go. */
public final class MobSquash {
    private static final class Fx {
        float stretch, scale;
        final Vector3f axis = new Vector3f(0, 1, 0);
        boolean held;
        long since;
    }

    private static final Map<Integer, Fx> FX = new HashMap<>();
    private static final Set<Integer> PUSHED = new HashSet<>();
    private static long ticks;

    public static void receive(Net.Mob m) {
        Fx f = FX.computeIfAbsent(m.id(), k -> new Fx());
        f.stretch = m.stretch();
        f.scale = m.scale();
        f.axis.set(m.x(), m.y(), m.z());
        if (f.axis.lengthSquared() < 0.01f) f.axis.set(0, 1, 0);
        f.axis.normalize();
        f.held = m.held();
        f.since = ticks;
    }

    static void tick() {
        ticks++;
        if (Minecraft.getInstance().level == null) FX.clear();
        // squashed sizes last half a minute, then spring back
        FX.values().removeIf(f -> ticks - f.since > (f.held || Math.abs(f.scale - 1) > 0.02f ? 640 : 70));
    }

    static void before(LivingEntity e, PoseStack pose, float partial) {
        Fx f = FX.get(e.getId());
        if (f == null) return;
        float age = ticks - f.since + partial;
        float k = f.stretch, size = f.scale;
        if (!f.held) {
            k = 1 + (k - 1) * (float) (Math.cos(age * 0.9) * Math.exp(-age / 14));
            if (age > 600) size += (1 - size) * Math.min(1, (age - 600) / 40);
        }
        k = Math.max(0.15f, k);
        pose.pushPose();
        PUSHED.add(e.getId());
        pose.scale(size, size, size);
        float pivot = k < 1 ? 0 : e.getBbHeight() / 2;   // flattening keeps the feet on the ground
        Quaternionf q = new Quaternionf().rotationTo(f.axis, new Vector3f(0, 1, 0));
        float side = (float) (1 / Math.sqrt(k));
        pose.translate(0, pivot, 0);
        pose.mulPose(new Quaternionf(q).conjugate());
        pose.scale(side, k, side);
        pose.mulPose(q);
        pose.translate(0, -pivot, 0);
    }

    static void after(LivingEntity e, PoseStack pose) {
        if (PUSHED.remove(e.getId())) pose.popPose();
    }
}
