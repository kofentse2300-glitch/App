package com.webslinger.physics;

/**
 * Pure-math rope-pendulum solver used for web swinging. No Minecraft dependencies, so it is
 * unit-testable and allocation-free (results are written into a reusable {@link Out}).
 *
 * It is designed to run once per client tick AFTER vanilla movement/gravity/drag has been applied:
 *  1. compensates the vanilla air drag so arcs keep their energy like a real pendulum,
 *  2. adds a small "pump" force along the player's wish direction (swing harder),
 *  3. enforces the inextensible rope: pulls the position back onto the sphere of radius len and
 *     removes the outward radial velocity (this is what turns gravity into a swinging arc),
 *  4. caps the top speed so the player can never break the server's movement checks.
 */
public final class SwingPhysics {
    private SwingPhysics() {}

    public static final double MIN_LEN = 3.0;
    public static final double MAX_LEN = 60.0;
    public static final double REEL_SPEED = 0.45;     // blocks/tick when holding reel in / let out
    public static final double AUTO_REEL = 0.12;      // slack take-up so the rope never goes limp
    public static final double H_BOOST = 1.0934;      // cancels vanilla 0.91 horizontal air drag (net ~0.995)
    public static final double V_BOOST = 1.0153;      // cancels vanilla 0.98 vertical drag (net ~0.995)
    public static final double PUMP = 0.016;          // extra acceleration along wish direction
    public static final double MAX_SPEED = 2.1;       // blocks/tick (~42 b/s)

    public static final class Out {
        /** Position correction to apply with entity.move(). */
        public double cx, cy, cz;
        /** New velocity. */
        public double vx, vy, vz;
        /** New rope length. */
        public double len;
        /** Current distance to anchor (before correction). */
        public double dist;
    }

    public static void step(double px, double py, double pz,
                            double vx, double vy, double vz,
                            double ax, double ay, double az,
                            double len,
                            double wishX, double wishZ,
                            boolean reelIn, boolean letOut,
                            Out o) {
        double dx = px - ax, dy = py - ay, dz = pz - az;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        o.dist = dist;

        if (reelIn) len = Math.max(MIN_LEN, len - REEL_SPEED);
        else if (letOut) len = Math.min(MAX_LEN, len + REEL_SPEED);
        else if (dist < len - 0.75) len = Math.max(MIN_LEN, len - AUTO_REEL);

        vx *= H_BOOST; vz *= H_BOOST; vy *= V_BOOST;

        double wl = Math.sqrt(wishX * wishX + wishZ * wishZ);
        if (wl > 1.0E-4) { vx += wishX / wl * PUMP; vz += wishZ / wl * PUMP; }

        o.cx = o.cy = o.cz = 0;
        if (dist > len && dist > 1.0E-4) {
            double nx = dx / dist, ny = dy / dist, nz = dz / dist;
            double excess = dist - len;
            o.cx = -nx * excess; o.cy = -ny * excess; o.cz = -nz * excess;
            double vr = vx * nx + vy * ny + vz * nz;
            if (vr > 0) { vx -= nx * vr; vy -= ny * vr; vz -= nz * vr; }
        }

        double sp2 = vx * vx + vy * vy + vz * vz;
        if (sp2 > MAX_SPEED * MAX_SPEED) {
            double k = MAX_SPEED / Math.sqrt(sp2);
            vx *= k; vy *= k; vz *= k;
        }
        o.vx = vx; o.vy = vy; o.vz = vz; o.len = len;
    }
}
