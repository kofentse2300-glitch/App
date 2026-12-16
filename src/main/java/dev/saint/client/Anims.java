package dev.saint.client;

import dev.saint.Reg;
import dev.saint.combat.Combat;
import dev.saint.net.Net;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** What every nearby player is doing right now, and how their body should look doing it. */
@Mod.EventBusSubscriber(modid = dev.saint.SaintFrontier.ID, value = Dist.CLIENT)
public final class Anims {
    static final class A {
        int kind, arg;
        float start, dur;
    }

    private static final Map<Integer, A> ACTION = new HashMap<>();
    private static final Set<Integer> CLIMB = new HashSet<>(), GLIDE = new HashSet<>();
    private static final Map<Integer, Integer> FORM = new HashMap<>();

    private Anims() {
    }

    public static int form(int entity) {
        return FORM.getOrDefault(entity, 0);
    }

    public static boolean climbing(int entity) {
        return CLIMB.contains(entity);
    }

    public static boolean gliding(int entity) {
        return GLIDE.contains(entity);
    }

    public static int actionKind(int entity) {
        A a = ACTION.get(entity);
        return a == null ? 0 : a.kind;
    }

    public static void on(Net.Anim m) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var e = mc.level.getEntity(m.entity());
        if (e == null) return;
        set(e.getId(), e.tickCount, m.kind(), m.arg());
        if (e == mc.player && m.kind() >= Combat.N_SLASH && m.kind() <= Combat.N_SLASH + 3) ClientCombat.shake = 0.05f;
        if (e == mc.player && m.kind() == Combat.N_SPIRES) ClientCombat.shake = 1.0f;
    }

    static void set(int id, float start, int kind, int arg) {
        switch (kind) {
            case Combat.N_FORMSET -> FORM.put(id, arg);
            case Combat.N_CLIMB_ON -> CLIMB.add(id);
            case Combat.N_CLIMB_OFF -> CLIMB.remove(id);
            case Combat.N_GLIDE_ON -> GLIDE.add(id);
            case Combat.N_GLIDE_OFF -> GLIDE.remove(id);
            default -> {
                A a = new A();
                a.kind = kind;
                a.arg = arg;
                a.start = start;
                a.dur = switch (kind) {
                    case Combat.N_SLASH + 3 -> 15;
                    case Combat.N_SLASH, Combat.N_SLASH + 1, Combat.N_SLASH + 2 -> 10;
                    case Combat.N_RUSH -> 9;
                    case Combat.N_STARFALL, Combat.N_VOLLEY -> 14;
                    case Combat.N_SPIRES -> 44;
                    case Combat.N_DASH -> 9;
                    case Combat.N_FORM -> 36;
                    default -> 10;
                };
                if (kind == Combat.N_FORM) FORM.put(id, arg);
                ACTION.put(id, a);
            }
        }
    }

    /** local, instant versions so climbing and gliding look right with no lag */
    static void local(int id, boolean climb, boolean glide) {
        if (climb) CLIMB.add(id);
        else CLIMB.remove(id);
        if (glide) GLIDE.add(id);
        else GLIDE.remove(id);
    }

    private static float ease(float u) {
        u = Mth.clamp(u, 0, 1);
        return 1 - (1 - u) * (1 - u) * (1 - u);
    }

    private static float lerp(float a, float b, float u) {
        return a + (b - a) * u;
    }

    // right arm: x, y, z at the start of the swing and at the end of it
    private static final float[][] SWING = {
            {-2.5f, 0.5f, 0.9f, -0.9f, -0.9f, -0.3f},
            {-1.5f, -1.0f, -0.2f, -1.6f, 0.9f, 1.2f},
            {-0.3f, 0.2f, 0.9f, -2.8f, -0.2f, -0.2f},
            {-3.0f, 0.3f, 0.4f, -0.5f, -0.3f, 0.0f}
    };

    static void pose(AnimPlayerModel m, AbstractClientPlayer p, float age, float swingAmt) {
        int id = p.getId();
        A a = ACTION.get(id);
        float t = a == null ? 999 : age - a.start;
        if (a != null && t > a.dur) {
            ACTION.remove(id);
            a = null;
        }
        boolean sword = p.getMainHandItem().is(Reg.STAR_STEEL.get());
        boolean climb = CLIMB.contains(id), glide = GLIDE.contains(id);
        if (swingAmt > 0.55f && !climb && !glide) {
            m.rightArm.xRot *= 1.35f;
            m.leftArm.xRot *= 1.35f;
            m.rightLeg.xRot *= 1.15f;
            m.leftLeg.xRot *= 1.15f;
        }
        if (!p.onGround() && !climb && !glide && a == null) {
            double vy = p.getDeltaMovement().y;
            float up = vy > 0 ? 0.9f : 1.3f;
            m.rightArm.zRot = up;
            m.leftArm.zRot = -up;
            m.rightArm.xRot = -0.2f;
            m.leftArm.xRot = -0.2f;
            m.rightLeg.xRot = vy > 0 ? -0.5f : 0.2f;
            m.leftLeg.xRot = vy > 0 ? 0.3f : -0.2f;
        }
        float breathe = Mth.sin(age * 0.08f) * 0.03f;
        if (sword && a == null && !climb && !glide && p.onGround()) {
            m.rightArm.xRot = -0.65f + breathe + m.rightArm.xRot * 0.35f;
            m.rightArm.yRot = -0.25f;
            m.rightArm.zRot = 0.12f;
            m.leftArm.xRot = 0.15f + m.leftArm.xRot * 0.35f;
            m.leftArm.zRot = -0.28f;
        }
        if (glide) {
            m.rightArm.xRot = -0.1f;
            m.leftArm.xRot = -0.1f;
            m.rightArm.zRot = 1.55f + Mth.sin(age * 0.2f) * 0.05f;
            m.leftArm.zRot = -1.55f - Mth.sin(age * 0.2f) * 0.05f;
            m.rightLeg.xRot = 0.35f;
            m.leftLeg.xRot = 0.1f;
            m.head.xRot = -0.9f;
        } else if (climb) {
            float ph = (float) (p.getY() * 4.2);
            m.rightArm.xRot = -2.9f + Mth.sin(ph) * 0.5f;
            m.leftArm.xRot = -2.9f - Mth.sin(ph) * 0.5f;
            m.rightArm.zRot = 0.18f;
            m.leftArm.zRot = -0.18f;
            m.rightArm.yRot = 0;
            m.leftArm.yRot = 0;
            m.rightLeg.xRot = -0.7f - Mth.sin(ph) * 0.5f;
            m.leftLeg.xRot = -0.7f + Mth.sin(ph) * 0.5f;
            m.head.xRot = -0.4f;
        } else if (a != null) {
            float u = t / a.dur;
            switch (a.kind) {
                case Combat.N_SLASH, Combat.N_SLASH + 1, Combat.N_SLASH + 2, Combat.N_SLASH + 3 -> {
                    float[] s = SWING[a.arg & 3];
                    float rx = -0.65f, ry = -0.25f, rz = 0.12f;
                    float x, y, z;
                    if (u < 0.3f) {
                        float k = ease(u / 0.3f);
                        x = lerp(rx, s[0], k);
                        y = lerp(ry, s[1], k);
                        z = lerp(rz, s[2], k);
                    } else if (u < 0.65f) {
                        float k = ease((u - 0.3f) / 0.35f);
                        x = lerp(s[0], s[3], k);
                        y = lerp(s[1], s[4], k);
                        z = lerp(s[2], s[5], k);
                    } else {
                        float k = (u - 0.65f) / 0.35f;
                        x = lerp(s[3], rx, k);
                        y = lerp(s[4], ry, k);
                        z = lerp(s[5], rz, k);
                    }
                    m.rightArm.xRot = x;
                    m.rightArm.yRot = y;
                    m.rightArm.zRot = z;
                    m.leftArm.xRot = -x * 0.35f - 0.1f;
                    m.leftArm.yRot = -y * 0.4f;
                    m.leftArm.zRot = -0.3f - z * 0.2f;
                    m.rightLeg.xRot = -0.35f;
                    m.leftLeg.xRot = 0.45f;
                }
                case Combat.N_RUSH, Combat.N_DASH -> {
                    m.rightArm.xRot = 0.95f;
                    m.leftArm.xRot = 0.95f;
                    m.rightArm.zRot = 0.15f;
                    m.leftArm.zRot = -0.15f;
                    m.rightLeg.xRot = -1.0f;
                    m.leftLeg.xRot = 0.9f;
                    m.head.xRot = -0.25f;
                }
                case Combat.N_STARFALL, Combat.N_VOLLEY -> {
                    float k = ease(u * 3);
                    m.rightArm.xRot = lerp(-0.6f, -1.55f, k);
                    m.leftArm.xRot = lerp(-0.1f, -1.55f, k);
                    m.rightArm.yRot = lerp(-0.2f, -0.2f, k);
                    m.leftArm.yRot = 0.2f;
                    m.rightArm.zRot = 0.25f * k;
                    m.leftArm.zRot = -0.25f * k;
                    m.head.xRot = -0.2f;
                }
                case Combat.N_SPIRES -> {
                    float k = ease(t / 14f);
                    float slam = u > 0.55f ? ease((u - 0.55f) / 0.2f) : 0;
                    m.rightArm.xRot = lerp(-0.65f, -3.05f, k) + slam * 1.9f;
                    m.leftArm.xRot = lerp(0.15f, -2.8f, k) + slam * 1.7f;
                    m.rightArm.zRot = 0.2f;
                    m.leftArm.zRot = -0.2f;
                    m.rightArm.yRot = 0;
                    m.leftArm.yRot = 0;
                    m.head.xRot = lerp(0, -0.5f, k) + slam * 0.6f;
                }
                case Combat.N_FORM -> {
                    float sh = Mth.sin(t * 1.7f) * 0.08f;
                    float k = ease(u * 4);
                    m.rightArm.xRot = lerp(0, -2.4f, k) + sh;
                    m.leftArm.xRot = lerp(0, -2.4f, k) - sh;
                    m.rightArm.zRot = lerp(0, 0.5f, k);
                    m.leftArm.zRot = lerp(0, -0.5f, k);
                    m.head.xRot = -0.35f;
                }
                default -> {
                }
            }
        }
        m.syncOverlays();
    }

    /** whole-body lean (radians-free, degrees) for the current pose */
    static float lean(AbstractClientPlayer p, float age) {
        int id = p.getId();
        if (GLIDE.contains(id)) return 78f;
        if (CLIMB.contains(id)) return -6f;
        A a = ACTION.get(id);
        if (a != null) {
            float u = Mth.clamp((age - a.start) / a.dur, 0, 1);
            if (a.kind == Combat.N_DASH || a.kind == Combat.N_RUSH) return 34f * Mth.sin(u * Mth.PI * 0.9f + 0.2f);
            if (a.kind == Combat.N_SLASH + 3) return 14f * Mth.sin(u * Mth.PI);
        }
        if (p.isSprinting() && p.onGround()) return 13f;
        return 0f;
    }

    static float twist(AbstractClientPlayer p, float age) {
        A a = ACTION.get(p.getId());
        if (a == null || a.kind < Combat.N_SLASH || a.kind > Combat.N_SLASH + 3) return 0;
        float u = Mth.clamp((age - a.start) / a.dur, 0, 1);
        float dir = (a.arg & 1) == 0 ? 1 : -1;
        return dir * 26f * Mth.sin(u * Mth.PI);
    }

    @SubscribeEvent
    public static void pre(RenderPlayerEvent.Pre e) {
        AbstractClientPlayer p = (AbstractClientPlayer) e.getEntity();
        float age = p.tickCount + e.getPartialTick();
        float lean = lean(p, age);
        float tw = twist(p, age);
        if (lean == 0 && tw == 0) return;
        float yaw = Mth.rotLerp(e.getPartialTick(), p.yBodyRotO, p.yBodyRot);
        var ps = e.getPoseStack();
        ps.translate(0, 0.9, 0);
        ps.mulPose(Axis.YP.rotationDegrees(-yaw));
        ps.mulPose(Axis.XP.rotationDegrees(lean));
        ps.mulPose(Axis.YP.rotationDegrees(tw));
        ps.mulPose(Axis.YP.rotationDegrees(yaw));
        ps.translate(0, -0.9, 0);
    }
}
