package com.spatialmod.client;

import com.spatialmod.ability.Ability;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

/**
 * Keyframed casting animations. Pose layout:
 * [0..2] main arm x,y,z   [3..5] off arm x,y,z   [6] body lean (deg)   [7] body twist (deg)   [8] lift (blocks)
 */
public final class ClientAnims {
    private static final class Anim {
        final int ability;
        final long start;
        final int dur;

        Anim(int ability, long start, int dur) {
            this.ability = ability;
            this.start = start;
            this.dur = dur;
        }
    }

    private static final Map<Integer, Anim> ANIMS = new HashMap<>();
    private static HumanoidModel.ArmPose pose;

    private ClientAnims() {
    }

    public static HumanoidModel.ArmPose armPose() {
        if (pose == null) {
            pose = HumanoidModel.ArmPose.create("SPATIAL_GAUNTLET", false, ClientAnims::applyArms);
        }
        return pose;
    }

    public static void start(int entityId, Ability a) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        int dur = switch (a) {
            case CUT -> 18;
            case RIFT -> 16;
            case SINGULARITY -> 44;
            case PRISON -> 40;
            case SHATTER -> 28;
        };
        ANIMS.put(entityId, new Anim(a.ordinal(), mc.level.getGameTime(), dur));
    }

    private static float time(Anim a) {
        Minecraft mc = Minecraft.getInstance();
        return (mc.level.getGameTime() - a.start) + mc.getFrameTime();
    }

    /** current pose for the entity or null when it is not casting */
    public static float[] current(Entity e) {
        Anim a = ANIMS.get(e.getId());
        Minecraft mc = Minecraft.getInstance();
        if (a == null || mc.level == null) return null;
        float t = time(a);
        if (t > a.dur) {
            ANIMS.remove(e.getId());
            return null;
        }
        return pose(a.ability, t);
    }

    public static float fovKick(Entity e) {
        Anim a = ANIMS.get(e.getId());
        Minecraft mc = Minecraft.getInstance();
        if (a == null || mc.level == null) return 0;
        float t = time(a);
        return switch (Ability.byId(a.ability)) {
            case CUT -> -9 * bump(t, 5, 2.5F);
            case RIFT -> 30 * bump(t, 3, 3.5F);
            case SINGULARITY -> -10 * seg(t, 0, 16) * (1 - seg(t, 36, 40)) + 25 * bump(t, 40, 2);
            case PRISON -> -8 * seg(t, 0, 20) * (1 - seg(t, 34, 40));
            case SHATTER -> -6 * bump(t, 6, 3) + 28 * bump(t, 10, 3);
        };
    }

    // ------------------------------------------------------------------ curves
    private static float seg(float t, float a, float b) {
        float x = Mth.clamp((t - a) / (b - a), 0, 1);
        return x * x * (3 - 2 * x);
    }

    private static float bump(float t, float peak, float width) {
        float d = (t - peak) / width;
        return (float) Math.exp(-d * d);
    }

    private static float lerp(float a, float b, float k) {
        return a + (b - a) * k;
    }

    private static float[] pose(int ability, float t) {
        float[] p = new float[9];
        switch (Ability.byId(ability)) {
            case CUT -> {
                float w = seg(t, 0, 4), s = seg(t, 4, 7), r = seg(t, 8, 18);
                p[0] = lerp(lerp(lerp(-0.5F, -3.0F, w), -0.3F, s), -0.5F, r);
                p[1] = lerp(lerp(lerp(0, -0.3F, w), 1.0F, s), 0, r);
                p[2] = lerp(lerp(lerp(0.05F, 0.5F, w), -0.2F, s), 0.05F, r);
                p[3] = lerp(lerp(lerp(0, 0.5F, w), -0.6F, s), 0, r);
                p[5] = lerp(lerp(lerp(0.05F, 0.6F, w), 0.2F, s), 0.05F, r);
                p[6] = lerp(lerp(lerp(0, -10, w), 18, s), 0, r);
                p[7] = lerp(lerp(lerp(0, -28, w), 32, s), 0, r);
            }
            case RIFT -> {
                float a = seg(t, 0, 3), b = seg(t, 3, 8), r = seg(t, 9, 16);
                p[0] = lerp(lerp(lerp(-0.5F, -1.55F, a), -1.5F, b), -0.5F, r);
                p[1] = lerp(lerp(0, -1.3F, b), 0, r);
                p[2] = lerp(lerp(0.05F, 0.9F, b), 0.05F, r);
                p[3] = lerp(lerp(-0.5F, -0.7F, a), -0.5F, r);
                p[4] = 0.5F * a * (1 - r);
                p[5] = -0.3F * a * (1 - r);
                p[6] = lerp(lerp(lerp(0, 12, a), 25, b), 0, r);
            }
            case SINGULARITY -> {
                float a = seg(t, 0, 8), snap = seg(t, 36, 44);
                float tr = (float) Math.sin(t * 2.3F) * 0.04F * a;
                float x = lerp(lerp(-0.5F, -1.45F, a), -0.2F, snap) + tr;
                p[0] = x;
                p[1] = -0.15F * a;
                p[2] = 0.05F;
                p[3] = x;
                p[4] = 0.15F * a;
                p[5] = 0.05F;
                p[6] = lerp(lerp(0, -6, a), 12, snap);
            }
            case PRISON -> {
                float a = seg(t, 0, 10), b = seg(t, 10, 26), c = seg(t, 34, 40);
                float tr = (float) Math.sin(t * 2.0F) * 0.03F * b;
                p[0] = lerp(lerp(lerp(-0.5F, -0.2F, a), -1.2F, b), -0.2F, c) + tr;
                p[2] = lerp(lerp(lerp(0.05F, 1.6F, a), 2.5F, b), 0.3F, c);
                p[3] = p[0];
                p[5] = p[2];
                p[8] = 0.25F * b * (1 - c);
            }
            case SHATTER -> {
                float a = seg(t, 0, 8), b = seg(t, 8, 11), r = seg(t, 14, 28);
                p[0] = lerp(lerp(lerp(-0.5F, -1.0F, a), -0.2F, b), -0.5F, r);
                p[1] = lerp(lerp(0, -1.0F, a), 0, b) * (1 - r);
                p[2] = lerp(lerp(lerp(0.05F, -0.2F, a), 1.9F, b), 0.05F, r);
                p[3] = p[0];
                p[4] = p[1];
                p[5] = p[2];
                p[6] = lerp(lerp(lerp(0, -12, a), 14, b), 0, r);
            }
        }
        return p;
    }

    // ------------------------------------------------------------------ third person arm transform
    private static void applyArms(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        ModelPart main = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        ModelPart off = arm == HumanoidArm.RIGHT ? model.leftArm : model.rightArm;
        float sgn = arm == HumanoidArm.RIGHT ? 1 : -1;
        float[] p = current(entity);
        if (p == null) {
            // idle: gauntlet hand held slightly forward
            main.xRot = main.xRot * 0.5F - 0.5F;
            main.yRot = 0;
            main.zRot = sgn * 0.05F;
            return;
        }
        main.xRot = p[0];
        main.yRot = sgn * p[1];
        main.zRot = sgn * p[2];
        if (p[3] != 0 || p[4] != 0 || p[5] != 0) {
            off.xRot = p[3];
            off.yRot = -sgn * p[4];
            off.zRot = -sgn * p[5];
        }
    }
}
