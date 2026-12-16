package com.wingmod.client;

import net.minecraft.util.Mth;

/** Per-player visual state (wings, pose blends, kinematics). */
public class PlayerFx {
    public static final int FLAP_TICKS = 14;

    public boolean deployed;
    public boolean gliding;
    public int parkour;
    public int dir;
    public int flapSeq;

    public float unfold, unfoldO;
    public float flapT = -1f;
    public float bank, bankO;
    public float climbPhase, climbPhaseO;
    public float blend, blendO;
    public float glideBlend, glideBlendO;
    public float load, loadO;
    public float stall;
    public int stateTicks;
    public int lastParkour;

    /** Smoothed velocity in blocks per tick, derived from position changes. */
    public double vx, vy, vz;
    public double lastVy;
    public double lastHeading;
    public boolean hasLast;

    /** Scratch values written by the render hook right before the model animates. */
    public float renderElev;
    public float renderYaw;

    public void startFlap() {
        flapT = 0f;
    }

    public float unfoldAt(float pt) {
        return Mth.lerp(pt, unfoldO, unfold);
    }

    public float bankAt(float pt) {
        return Mth.lerp(pt, bankO, bank);
    }

    public float phaseAt(float pt) {
        return Mth.lerp(pt, climbPhaseO, climbPhase);
    }

    public float blendAt(float pt) {
        return Mth.lerp(pt, blendO, blend);
    }

    public float glideBlendAt(float pt) {
        return Mth.lerp(pt, glideBlendO, glideBlend);
    }

    public float loadAt(float pt) {
        return Mth.lerp(pt, loadO, load);
    }

    /** Ticks since the current flap started, or -1 when not flapping. */
    public float flapAt(float pt) {
        return flapT < 0f ? -1f : Math.min(flapT + pt, FLAP_TICKS);
    }

    public float progressAt(float pt) {
        int dur = parkour == Pk.VAULT ? Pk.VAULT_TICKS : Pk.MANTLE_TICKS;
        return Mth.clamp((stateTicks + pt) / dur, 0f, 1f);
    }

    public double speed() {
        return Math.sqrt(vx * vx + vy * vy + vz * vz);
    }
}
