package com.abyssalvoyage.ship.phys;


/**
 * Rigid body with per-cell buoyancy, hydrodynamic drag, dynamic flooding, wave interaction,
 * wind, thrust, rudder and terrain contact. Works for any hull shape or size.
 */
public final class ShipBody {
    /** Water surface provider (shared with rendering, bobbers and creatures). */
    public interface Sea {
        /** Absolute surface Y at the given world column. */
        double surfaceY(double x, double z);

        /** Water particle velocity at the surface (blocks per second). */
        void velocity(double x, double z, double[] out);
    }

    public static final Sea CALM_SEA = new Sea() {
        @Override public double surfaceY(double x, double z) { return SEA_LEVEL; }
        @Override public void velocity(double x, double z, double[] out) { out[0] = out[1] = out[2] = 0; }
    };

    public static final double SEA_LEVEL = 63.0;

    public interface Terrain {
        /** Top surface Y of solid terrain at (x,z) at or below yFrom, or -1e9 if none. */
        double topY(double x, double z, double yFrom);
    }

    public static final Terrain NO_TERRAIN = (x, z, y) -> -1e9;

    private static final double G = 9.81;
    // Drag coefficients (per displaced volume): forward / lateral / vertical
    private static final double CF1 = 0.10, CF2 = 0.045;
    private static final double CL1 = 1.1, CL2 = 0.55;
    private static final double CU1 = 1.5, CU2 = 1.0;
    public static final double THRUST_ACCEL = 2.6;

    public final ShipGrid g;
    public double px, py, pz;
    public double qx, qy, qz, qw = 1;
    public double vx, vy, vz;
    public double wx, wy, wz;
    public double throttle, steer;
    public double windX, windZ;
    public boolean[] flooded;
    public double wetFraction;
    public double floodedRatio;
    private final double[] colSurf;
    private final double[] colVel;
    private final double[] rot = new double[9];
    private final double[] tmp3 = new double[3];
    private final double[] cellDepth;
    private final int[] queue;
    private final double[] iw = new double[9];
    private final double[] iwInv = new double[9];

    public ShipBody(ShipGrid g) {
        this.g = g;
        flooded = new boolean[g.size()];
        colSurf = new double[g.sx * g.sz];
        colVel = new double[g.sx * g.sz * 3];
        cellDepth = new double[g.size()];
        queue = new int[g.size()];
        updateRotation();
    }

    public void setYaw(double yaw) {
        qx = 0; qz = 0;
        qy = Math.sin(yaw / 2);
        qw = Math.cos(yaw / 2);
        updateRotation();
    }

    public void setRoll(double yaw, double pitch, double roll) {
        // q = Ry(yaw) * Rx(pitch) * Rz(roll)
        double[] a = quatAxis(0, 1, 0, yaw), b = quatAxis(1, 0, 0, pitch), c = quatAxis(0, 0, 1, roll);
        double[] ab = qmul(a, b);
        double[] abc = qmul(ab, c);
        qx = abc[0]; qy = abc[1]; qz = abc[2]; qw = abc[3];
        updateRotation();
    }

    private static double[] quatAxis(double x, double y, double z, double ang) {
        double s = Math.sin(ang / 2);
        return new double[]{x * s, y * s, z * s, Math.cos(ang / 2)};
    }

    private static double[] qmul(double[] a, double[] b) {
        return new double[]{
                a[3] * b[0] + a[0] * b[3] + a[1] * b[2] - a[2] * b[1],
                a[3] * b[1] - a[0] * b[2] + a[1] * b[3] + a[2] * b[0],
                a[3] * b[2] + a[0] * b[1] - a[1] * b[0] + a[2] * b[3],
                a[3] * b[3] - a[0] * b[0] - a[1] * b[1] - a[2] * b[2]};
    }

    public void updateRotation() {
        double n = Math.sqrt(qx * qx + qy * qy + qz * qz + qw * qw);
        if (n < 1e-9) { qx = qy = qz = 0; qw = 1; n = 1; }
        qx /= n; qy /= n; qz /= n; qw /= n;
        Mat3.fromQuat(qx, qy, qz, qw, rot);
    }

    public double[] rotation() { return rot; }

    /** World position of a local point (grid coordinates). */
    public void localToWorld(double lx, double ly, double lz, double[] out) {
        double dx = lx - g.cx, dy = ly - g.cy, dz = lz - g.cz;
        out[0] = px + rot[0] * dx + rot[1] * dy + rot[2] * dz;
        out[1] = py + rot[3] * dx + rot[4] * dy + rot[5] * dz;
        out[2] = pz + rot[6] * dx + rot[7] * dy + rot[8] * dz;
    }

    /** Local grid coordinates of a world point. */
    public void worldToLocal(double wx_, double wy_, double wz_, double[] out) {
        double dx = wx_ - px, dy = wy_ - py, dz = wz_ - pz;
        out[0] = rot[0] * dx + rot[3] * dy + rot[6] * dz + g.cx;
        out[1] = rot[1] * dx + rot[4] * dy + rot[7] * dz + g.cy;
        out[2] = rot[2] * dx + rot[5] * dy + rot[8] * dz + g.cz;
    }

    public double yaw() {
        // direction of local +Z in world
        double fx = rot[2], fz = rot[8];
        return Math.atan2(-fx, fz);
    }

    public double pitchDeg() {
        double fy = rot[5];
        return Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, fy))));
    }

    public double rollDeg() {
        double rx = rot[1];
        // local up vector in world
        double ux = rot[1], uy = rot[4], uz = rot[7];
        double tilt = Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, uy))));
        return Math.signum(ux) * tilt;
    }

    public double tiltDeg() {
        return Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, rot[4]))));
    }

    public double speed() { return Math.sqrt(vx * vx + vy * vy + vz * vz); }

    public void applyImpulse(double pointX, double pointY, double pointZ, double ix, double iy, double iz) {
        double m = g.totalMass;
        vx += ix / m; vy += iy / m; vz += iz / m;
        double rx = pointX - px, ry = pointY - py, rz = pointZ - pz;
        applyAngularImpulse(ry * iz - rz * iy, rz * ix - rx * iz, rx * iy - ry * ix);
    }

    /** Directly changes angular velocity (world frame, rad/s). */
    public void addAngularVelocity(double ax, double ay, double az) {
        wx += ax; wy += ay; wz += az;
    }

    /**
     * Call after the grid changed (a block was destroyed) so the visible blocks keep their world
     * position even though the centre of mass moved.
     */
    public void gridChanged(double oldCx, double oldCy, double oldCz) {
        double dx = g.cx - oldCx, dy = g.cy - oldCy, dz = g.cz - oldCz;
        px += rot[0] * dx + rot[1] * dy + rot[2] * dz;
        py += rot[3] * dx + rot[4] * dy + rot[5] * dz;
        pz += rot[6] * dx + rot[7] * dy + rot[8] * dz;
    }

    public void applyAngularImpulse(double ax, double ay, double az) {
        Mat3.rotateSym(rot, g.invInertia, iwInv);
        Mat3.mulVec(iwInv, ax, ay, az, tmp3);
        wx += tmp3[0]; wy += tmp3[1]; wz += tmp3[2];
    }

    /** Recompute which interior cells are flooded. Call every few ticks. */
    public void updateFlooding(Sea sea) {
        int layer = g.sx * g.sz;
        for (int z = 0; z < g.sz; z++)
            for (int x = 0; x < g.sx; x++) {
                localToWorld(x + 0.5, g.cy, z + 0.5, tmp3);
                double surf = sea.surfaceY(tmp3[0], tmp3[2]);
                // world Y of cell (x,y,z) center = py + R row1 . (local - com)
                double dx = x + 0.5 - g.cx, dz = z + 0.5 - g.cz;
                double base = py + rot[3] * dx + rot[5] * dz - rot[4] * g.cy + rot[4] * 0.5;
                for (int y = 0; y < g.sy; y++) {
                    int i = x + g.sx * z + layer * y;
                    cellDepth[i] = surf - (base + rot[4] * y);
                }
            }
        g.flood(flooded, cellDepth, queue);
        int air = 0, fl = 0;
        for (int i = 0; i < flooded.length; i++) if (g.support[i] || (g.occ[i] && !g.barrier[i])) { air++; if (flooded[i]) fl++; }
        floodedRatio = air == 0 ? 0 : (double) fl / air;
    }

    public void step(double dt, Sea sea, Terrain terrain) {
        updateRotation();
        final double M = g.totalMass;
        double fX = 0, fY = -M * G, fZ = 0;
        double tX = 0, tY = 0, tZ = 0;
        double wet = 0, cap = 0;
        final double[] r = rot;
        final double[] u = new double[3];
        final int layer = g.sx * g.sz;
        final int axis = g.forwardAxis;
        for (int z = 0; z < g.sz; z++) {
            for (int x = 0; x < g.sx; x++) {
                int[] cells = g.colCells[x + g.sx * z];
                if (cells.length == 0) continue;
                localToWorld(x + 0.5, g.cy, z + 0.5, tmp3);
                double wsY = sea.surfaceY(tmp3[0], tmp3[2]);
                sea.velocity(tmp3[0], tmp3[2], u);
                for (int i : cells) {
                    int y = i / layer;
                    double dx = x + 0.5 - g.cx, dy = y + 0.5 - g.cy, dz = z + 0.5 - g.cz;
                    double rx = r[0] * dx + r[1] * dy + r[2] * dz;
                    double ry = r[3] * dx + r[4] * dy + r[5] * dz;
                    double rz = r[6] * dx + r[7] * dy + r[8] * dz;
                    double cellY = py + ry;
                    double f = wsY - (cellY - 0.5);
                    double eff = g.eff(i, flooded[i]);
                    cap += eff;
                    if (f <= 0 || eff <= 0) continue;
                    if (f > 1) f = 1;
                    double ev = eff * f;
                    wet += ev;
                    double fb = G * ev;
                    fY += fb;
                    tX += -rz * fb;
                    tZ += rx * fb;
                    // velocity of the cell relative to the water
                    double cvx = vx + (wy * rz - wz * ry) - u[0];
                    double cvy = vy + (wz * rx - wx * rz) - u[1];
                    double cvz = vz + (wx * ry - wy * rx) - u[2];
                    double lx = r[0] * cvx + r[3] * cvy + r[6] * cvz;
                    double ly = r[1] * cvx + r[4] * cvy + r[7] * cvz;
                    double lz = r[2] * cvx + r[5] * cvy + r[8] * cvz;
                    double fwd, lat;
                    if (axis == 0) { fwd = lx; lat = lz; }
                    else if (axis == 1) { fwd = -lx; lat = lz; }
                    else if (axis == 2) { fwd = lz; lat = lx; }
                    else { fwd = -lz; lat = lx; }
                    double dF = -ev * (CF1 + CF2 * Math.abs(fwd)) * fwd;
                    double dL = -ev * (CL1 + CL2 * Math.abs(lat)) * lat;
                    double dU = -ev * (CU1 + CU2 * Math.abs(ly)) * ly;
                    double lfx, lfz;
                    if (axis == 0) { lfx = dF; lfz = dL; }
                    else if (axis == 1) { lfx = -dF; lfz = dL; }
                    else if (axis == 2) { lfx = dL; lfz = dF; }
                    else { lfx = dL; lfz = -dF; }
                    double dfx = r[0] * lfx + r[1] * dU + r[2] * lfz;
                    double dfy = r[3] * lfx + r[4] * dU + r[5] * lfz;
                    double dfz = r[6] * lfx + r[7] * dU + r[8] * lfz;
                    fX += dfx; fY += dfy; fZ += dfz;
                    tX += ry * dfz - rz * dfy;
                    tY += rz * dfx - rx * dfz;
                    tZ += rx * dfy - ry * dfx;
                }
            }
        }
        wetFraction = cap > 0 ? wet / cap : 0;

        // thrust, rudder, wind (only while the hull is actually in the water)
        double afloat = Math.min(1.0, wet / Math.max(1.0, M * 0.25));
        double hx, hz;
        {
            double lfx = axis == 0 ? 1 : axis == 1 ? -1 : 0;
            double lfz = axis == 2 ? 1 : axis == 3 ? -1 : 0;
            hx = r[0] * lfx + r[2] * lfz;
            hz = r[6] * lfx + r[8] * lfz;
            double hl = Math.sqrt(hx * hx + hz * hz);
            if (hl > 1e-6) { hx /= hl; hz /= hl; }
        }
        double thrust = throttle * THRUST_ACCEL * M * afloat * (floodedRatio > 0.6 ? 0.2 : 1.0);
        fX += hx * thrust; fZ += hz * thrust;
        fX += windX * M * afloat; fZ += windZ * M * afloat;
        double fwdSpeed = vx * hx + vz * hz;
        double rudder = 0.25 + 0.75 * Math.min(1.0, Math.abs(fwdSpeed) / 3.5);
        double alpha = 0.55 / (1.0 + g.maxHorizontalSize / 18.0);
        tY += steer * alpha * rudder * afloat * g.inertia[4];

        // terrain / seabed contact
        if (terrain != null && g.bottomCells.length > 0) {
            double ms = M / g.bottomCells.length;
            for (int i : g.bottomCells) {
                int y = i / layer;
                int rem = i - y * layer;
                int z = rem / g.sx;
                int x = rem - z * g.sx;
                double dx = x + 0.5 - g.cx, dy = y + 0.5 - g.cy, dz = z + 0.5 - g.cz;
                double rx = r[0] * dx + r[1] * dy + r[2] * dz;
                double ry = r[3] * dx + r[4] * dy + r[5] * dz;
                double rz = r[6] * dx + r[7] * dy + r[8] * dz;
                double cwy = py + ry;
                double top = terrain.topY(px + rx, pz + rz, cwy + 1.0);
                double pen = top - (cwy - 0.5);
                if (pen <= 0) continue;
                if (pen > 1.5) pen = 1.5;
                double cvx = vx + (wy * rz - wz * ry);
                double cvy = vy + (wz * rx - wx * rz);
                double cvz = vz + (wx * ry - wy * rx);
                double fup = ms * (70.0 * pen - 9.0 * cvy);
                if (fup < 0) fup = 0;
                double fric = ms * (3.5 + 3.0 * pen);
                double dfx = -fric * cvx, dfz = -fric * cvz;
                fX += dfx; fY += fup; fZ += dfz;
                tX += ry * dfz - rz * fup;
                tY += rz * dfx - rx * dfz;
                tZ += rx * fup - ry * dfx;
            }
        }

        // integrate
        double invM = 1.0 / M;
        vx += fX * invM * dt; vy += fY * invM * dt; vz += fZ * invM * dt;
        Mat3.rotateSym(rot, g.inertia, iw);
        Mat3.rotateSym(rot, g.invInertia, iwInv);
        double lx = iw[0] * wx + iw[1] * wy + iw[2] * wz;
        double ly = iw[3] * wx + iw[4] * wy + iw[5] * wz;
        double lz = iw[6] * wx + iw[7] * wy + iw[8] * wz;
        double gx = wy * lz - wz * ly, gy = wz * lx - wx * lz, gz = wx * ly - wy * lx;
        double ax = tX - gx, ay = tY - gy, az = tZ - gz;
        wx += (iwInv[0] * ax + iwInv[1] * ay + iwInv[2] * az) * dt;
        wy += (iwInv[3] * ax + iwInv[4] * ay + iwInv[5] * az) * dt;
        wz += (iwInv[6] * ax + iwInv[7] * ay + iwInv[8] * az) * dt;

        double sp = Math.sqrt(vx * vx + vy * vy + vz * vz);
        if (sp > 32) { double k = 32 / sp; vx *= k; vy *= k; vz *= k; }
        double ws2 = Math.sqrt(wx * wx + wy * wy + wz * wz);
        if (ws2 > 3.5) { double k = 3.5 / ws2; wx *= k; wy *= k; wz *= k; }
        if (Double.isNaN(vx + vy + vz + wx + wy + wz + px + py + pz)) {
            vx = vy = vz = wx = wy = wz = 0;
            if (Double.isNaN(px + py + pz)) { px = 0; py = SEA_LEVEL; pz = 0; }
            qx = qz = 0; qy = 0; qw = 1;
        }

        px += vx * dt; py += vy * dt; pz += vz * dt;
        double nqw = -0.5 * dt * (wx * qx + wy * qy + wz * qz);
        double nqx = 0.5 * dt * (wx * qw + wy * qz - wz * qy);
        double nqy = 0.5 * dt * (wy * qw + wz * qx - wx * qz);
        double nqz = 0.5 * dt * (wz * qw + wx * qy - wy * qx);
        qw += nqw; qx += nqx; qy += nqy; qz += nqz;
        updateRotation();
    }

    /** Puts the hull at rest floating at its static waterline over the given water surface Y. */
    public boolean placeAtEquilibrium(double x, double surfaceY, double z, double yaw) {
        double w = g.estimateWaterline();
        boolean floats = !Double.isNaN(w);
        if (!floats) w = g.sy * 0.5;
        setYaw(yaw);
        px = x; pz = z;
        py = surfaceY - w + g.cy;
        vx = vy = vz = wx = wy = wz = 0;
        java.util.Arrays.fill(flooded, false);
        return floats;
    }
}
