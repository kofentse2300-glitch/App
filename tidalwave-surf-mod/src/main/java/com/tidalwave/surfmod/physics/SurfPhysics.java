package com.tidalwave.surfmod.physics;

/**
 * Board dynamics, free of Minecraft classes so they can be simulated and tested headlessly.
 * One call to {@link #step} advances the board by exactly one game tick (0.05 s).
 * Velocities are in blocks per tick.
 */
public final class SurfPhysics {

    /** Ballistic gravity when the board is clear of the surface (vanilla-like entity gravity). */
    public static final double GRAVITY = 0.04;
    private static final double SPRING = 0.16;
    private static final double SPRING_DAMP = 0.50;
    private static final double AIR_DRAG = 0.004;

    /** The surface the board is currently touching (or {@link #NONE} if there isn't one). */
    public record Surface(double y, double vyPerTick,
                          double nx, double ny, double nz,
                          double flowVx, double flowVz,
                          double energy, boolean barrel) {
        public static final Surface NONE = new Surface(-1.0e6, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, false);
    }

    public static final class Params {
        public double maxSpeed = 0.78;
        public double turnDeg = 3.8;
        public double driveAccel = 0.012;
        public double pumpAccel = 0.022;
        public double slopePush = 0.09;
        public double linearDrag = 0.03;
        public double quadDrag = 0.14;
        public double lateralGrip = 0.22;
        public double carveRollDeg = 20.0;
        public double wipeoutSlopeDeg = 34.0;
        public double wipeoutMinSpeed = 0.40;

        public static Params classic() { return new Params(); }

        public static Params pro() {
            Params p = new Params();
            p.maxSpeed = 0.95;
            p.turnDeg = 4.6;
            p.driveAccel = 0.014;
            p.pumpAccel = 0.026;
            p.lateralGrip = 0.28;
            p.wipeoutSlopeDeg = 38.0;
            return p;
        }

        public static Params terrain() {
            Params p = new Params();
            p.maxSpeed = 1.15;
            p.turnDeg = 4.4;
            p.driveAccel = 0.02;
            p.pumpAccel = 0.03;
            p.slopePush = 0.12;
            p.linearDrag = 0.02;
            p.quadDrag = 0.06;
            p.lateralGrip = 0.18;
            return p;
        }
    }

    public static final class Body {
        public double x, y, z;
        public double vx, vy, vz;
        public float yawDeg;
        /** Positive = nose down. Smoothed. */
        public float pitchDeg;
        /** Positive = right rail down. Smoothed. */
        public float rollDeg;
        public double wipeoutRisk;
    }

    public static final class Controls {
        public double forward;
        public double steer;
        public boolean pump;
        public boolean tuck;
        public boolean rider;
    }

    public static final class Outcome {
        /** 0 = airborne, 1 = fully in contact with the surface. */
        public double contact;
        public double speed;
        public double slopeDeg;
        public boolean wipeout;
        public boolean inBarrel;
    }

    public static Outcome step(Body b, Surface s, Params p, Controls c) {
        Outcome out = new Outcome();

        double depth = s.y() - b.y;                 // > 0: board is below the surface
        double w = clamp((depth + 0.30) / 0.30, 0.0, 1.0);
        out.contact = w;

        double speed0 = Math.hypot(b.vx, b.vz);

        // ---- steering (needs some speed and contact to bite) ----
        double turnScale = 0.35 + 0.65 * Math.min(1.0, speed0 / 0.25);
        double turn = p.turnDeg * turnScale * (c.tuck ? 0.7 : 1.0) * (0.35 + 0.65 * w);
        b.yawDeg += (float) (c.steer * turn);
        double yawRad = Math.toRadians(b.yawDeg);
        double fx = -Math.sin(yawRad), fz = Math.cos(yawRad);
        double rx = -fz, rz = fx;                   // right-hand side of the board

        // ---- vertical: damped spring onto the surface, ballistic when airborne ----
        double ay = w * (SPRING * clamp(depth, -0.30, 1.5) - SPRING_DAMP * (b.vy - s.vyPerTick()))
                + (1.0 - w) * (-GRAVITY);
        b.vy = clamp(b.vy + ay, -1.2, 1.2);

        // ---- horizontal ----
        double ax = 0.0, az = 0.0;
        if (w > 0.0) {
            // slide down the face of the wave
            ax += s.nx() * p.slopePush * w;
            az += s.nz() * p.slopePush * w;

            // drag relative to the moving water
            double rvx = b.vx - s.flowVx();
            double rvz = b.vz - s.flowVz();
            double drag = (p.linearDrag + p.quadDrag * Math.hypot(rvx, rvz)) * (c.tuck ? 0.75 : 1.0);
            ax -= rvx * drag * w;
            az -= rvz * drag * w;

            if (c.rider) {
                double drive = c.forward * p.driveAccel + (c.pump ? p.pumpAccel : 0.0);
                ax += fx * drive * w;
                az += fz * drive * w;
            }
        }
        ax -= b.vx * AIR_DRAG * (1.0 - w);
        az -= b.vz * AIR_DRAG * (1.0 - w);
        b.vx += ax;
        b.vz += az;

        // ---- fins: kill sideways slip and turn part of it into forward speed (this is the carve) ----
        double lat = b.vx * rx + b.vz * rz;
        double fwd = b.vx * fx + b.vz * fz;
        double dl = lat * p.lateralGrip * w;
        b.vx -= rx * dl;
        b.vz -= rz * dl;
        if (fwd > 0.0) {
            double conv = Math.abs(dl) * 0.5;
            b.vx += fx * conv;
            b.vz += fz * conv;
        }

        double sp = Math.hypot(b.vx, b.vz);
        if (sp > p.maxSpeed) {
            double k = p.maxSpeed / sp;
            b.vx *= k;
            b.vz *= k;
            sp = p.maxSpeed;
        }
        out.speed = sp;

        // ---- visual attitude + wipeout detection ----
        double ny = Math.max(0.2, s.ny());
        double alongSlope = (s.nx() * fx + s.nz() * fz) / ny;   // > 0: surface falls away ahead of the nose
        double acrossSlope = (s.nx() * rx + s.nz() * rz) / ny;  // > 0: surface falls away to the right
        double slopeDeg = Math.toDegrees(Math.atan(alongSlope));
        out.slopeDeg = slopeDeg;

        double airPitch = Math.toDegrees(Math.atan2(-b.vy, Math.max(sp, 0.12)));
        double targetPitch = clamp(w * slopeDeg + (1.0 - w) * airPitch, -38.0, 38.0);
        double targetRoll = clamp(w * (c.steer * p.carveRollDeg + Math.toDegrees(Math.atan(acrossSlope)) * 0.7), -40.0, 40.0);
        b.pitchDeg += (float) ((targetPitch - b.pitchDeg) * 0.30);
        b.rollDeg += (float) ((targetRoll - b.rollDeg) * 0.25);

        boolean steep = c.rider && w > 0.5 && sp > p.wipeoutMinSpeed && Math.abs(slopeDeg) > p.wipeoutSlopeDeg;
        if (steep) {
            b.wipeoutRisk += 2.0;
        } else {
            b.wipeoutRisk = Math.max(0.0, b.wipeoutRisk - 1.0);
        }
        if (b.wipeoutRisk >= 12.0) {
            out.wipeout = true;
            b.wipeoutRisk = 0.0;
        }
        out.inBarrel = c.rider && s.barrel() && w > 0.3;
        return out;
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : Math.min(v, hi);
    }

    private SurfPhysics() {}
}
