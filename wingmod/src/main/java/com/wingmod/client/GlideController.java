package com.wingmod.client;

import com.wingmod.network.ImpactPacket;
import com.wingmod.network.ModNetwork;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Flight model: lift and drag depend on speed and angle of attack, so you must trade height for speed,
 * dive to gain speed, pull up to climb, and stall if you go too slow with the nose too high.
 */
public final class GlideController {
    private static final double G = 0.08;
    private static final double CL_MAX = 1.1;
    private static final double STALL = 0.30;
    private static final double K_LIFT = 0.165;
    private static final double K_DRAG0 = 0.012;
    private static final double K_IND = 0.010;
    private static final double MAX_LIFT = 0.30;
    private static final double MAX_SPEED = 2.8;

    private static int flapCd;
    private static double lastHSpeed;
    private static double lastVy;

    private GlideController() {
    }

    private static double wrap(double a) {
        while (a > Math.PI) a -= Math.PI * 2;
        while (a < -Math.PI) a += Math.PI * 2;
        return a;
    }

    public static void tick(LocalPlayer p, PlayerFx fx) {
        boolean was = fx.gliding;
        if (flapCd > 0) flapCd--;

        boolean can = fx.deployed && fx.unfold > 0.6f
                && (fx.parkour == Pk.NONE || fx.parkour == Pk.LEAP)
                && !p.onGround() && !p.isInWater() && !p.isInLava()
                && !p.getAbilities().flying && !p.isPassenger() && !p.isSleeping()
                && !p.onClimbable() && !p.isSpectator() && p.isAlive();

        if (!can) {
            if (was && p.onGround() && -lastVy > 0.9) {
                float dmg = (float) ((-lastVy - 0.9) * 10.0);
                ModNetwork.CHANNEL.sendToServer(new ImpactPacket(dmg, false));
            }
            fx.gliding = false;
            lastHSpeed = 0;
            return;
        }

        Vec3 look = p.getLookAngle();
        Vec3 mv = p.getDeltaMovement();

        // undo the WASD push that vanilla applied this tick
        float fwd = p.input.forwardImpulse;
        float str = p.input.leftImpulse;
        double inX = 0, inZ = 0;
        double len2 = fwd * fwd + str * str;
        if (len2 > 1.0E-7) {
            double n = Math.sqrt(len2);
            double f2 = n > 1 ? fwd / n : fwd;
            double s2 = n > 1 ? str / n : str;
            double spd = p.isSprinting() ? 0.026 : 0.02;
            double yawR = Math.toRadians(p.getYRot());
            double sin = Math.sin(yawR), cos = Math.cos(yawR);
            inX = (s2 * cos - f2 * sin) * spd;
            inZ = (f2 * cos + s2 * sin) * spd;
        }
        // undo the vanilla air drag and gravity so only this model drives the flight
        double vx = mv.x / 0.91 - inX;
        double vz = mv.z / 0.91 - inZ;
        double vy = mv.y / 0.98 + G;

        // wall impact: the move collided, so horizontal speed was cancelled by vanilla
        if (p.horizontalCollision && lastHSpeed > 0.85) {
            float dmg = (float) ((lastHSpeed - 0.6) * 9.0);
            ModNetwork.CHANNEL.sendToServer(new ImpactPacket(dmg, true));
            vx = 0;
            vz = 0;
        }

        double s = Math.sqrt(vx * vx + vy * vy + vz * vz);
        if (s < 0.05) {
            vx = look.x * 0.05;
            vy = look.y * 0.05;
            vz = look.z * 0.05;
            s = 0.05;
        }
        double hs = Math.sqrt(vx * vx + vz * vz);

        // angle of attack: look pitch against flight path angle
        double gamma = Math.atan2(vy, hs);
        double theta = -Math.toRadians(p.getXRot());
        double alpha = Mth.clamp(theta - gamma, -1.2, 1.2);
        double aa = Math.abs(alpha);
        double cl;
        if (aa <= STALL) {
            cl = CL_MAX / STALL * alpha;
        } else {
            double fall = Math.max(0.25, 1.0 - (aa - STALL) / 0.55);
            cl = Math.signum(alpha) * CL_MAX * fall;
        }
        if (alpha < 0) cl *= 0.6;
        fx.stall = (aa > STALL && alpha > 0) ? (float) Math.min(1.0, (aa - STALL) / 0.3) : 0f;
        if (fx.stall > 0.5f) {
            p.setXRot(Math.min(90f, p.getXRot() + 0.8f));
        }

        boolean brake = p.input.shiftKeyDown;
        double aL = Mth.clamp(K_LIFT * s * s * cl * (brake ? 1.15 : 1.0), -MAX_LIFT, MAX_LIFT);
        double aD = ((brake ? K_DRAG0 * 2.6 : K_DRAG0) + K_IND * cl * cl) * s * s;

        double ux = vx / s, uy = vy / s, uz = vz / s;
        double lx = -uy * ux, ly = 1.0 - uy * uy, lz = -uy * uz;
        double ln = Math.sqrt(lx * lx + ly * ly + lz * lz);
        if (ln > 1.0E-3) {
            lx /= ln;
            ly /= ln;
            lz /= ln;
        } else {
            lx = ly = lz = 0;
        }
        vx += lx * aL - ux * aD;
        vy += ly * aL - uy * aD - G;
        vz += lz * aL - uz * aD;

        // coordinated turn: the flight path swings toward where you look, bleeding some speed
        double hs2 = Math.sqrt(vx * vx + vz * vz);
        double lookH = Math.sqrt(look.x * look.x + look.z * look.z);
        if (hs2 > 0.03 && lookH > 0.2) {
            double velYaw = Math.atan2(vz, vx);
            double lookYaw = Math.atan2(look.z, look.x);
            double d = wrap(lookYaw - velYaw);
            double maxTurn = 0.075 * Mth.clamp(s / 0.6, 0.25, 1.0);
            double turn = Mth.clamp(d * 0.30, -maxTurn, maxTurn) * Mth.clamp(lookH * 1.2, 0.0, 1.0);
            double c = Math.cos(turn), sn = Math.sin(turn);
            double nvx = vx * c - vz * sn;
            double nvz = vx * sn + vz * c;
            double loss = 1.0 - 0.25 * Math.abs(turn);
            vx = nvx * loss;
            vz = nvz * loss;
        }

        // flapping: hold jump. Gives thrust and a lift kick, costs stamina.
        if (p.input.jumping && flapCd <= 0) {
            float st = Pk.stamina > 2f ? 1f : 0.35f;
            vx += look.x * 0.20 * st;
            vz += look.z * 0.20 * st;
            vy += (0.22 + look.y * 0.06) * st;
            Pk.stamina = Math.max(0f, Pk.stamina - 6f);
            flapCd = PlayerFx.FLAP_TICKS - 2;
            fx.startFlap();
            fx.flapSeq = (fx.flapSeq + 1) & 0x7F;
            p.level().playLocalSound(p.getX(), p.getY(), p.getZ(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.45f, 1.25f, false);
        } else if (!p.input.jumping) {
            Pk.stamina = Math.min(Pk.MAX_STAMINA, Pk.stamina + 0.35f);
        }

        double ns = Math.sqrt(vx * vx + vy * vy + vz * vz);
        if (ns > MAX_SPEED) {
            double k = MAX_SPEED / ns;
            vx *= k;
            vy *= k;
            vz *= k;
        }

        p.setDeltaMovement(vx, vy, vz);
        p.fallDistance = 0;
        fx.gliding = true;
        lastHSpeed = Math.sqrt(vx * vx + vz * vz);
        lastVy = vy;

        if (!was) {
            p.level().playLocalSound(p.getX(), p.getY(), p.getZ(), SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, 0.4f, 1.2f, false);
        }
    }
}
