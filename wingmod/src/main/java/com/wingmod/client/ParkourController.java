package com.wingmod.client;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Wall climbing, ledge hanging, shimmying, mantling, vaulting and ledge leaps (all client driven). */
public final class ParkourController {
    private static final class Ledge {
        int bx, by, bz, dir;
        double top, hx, hy, hz;
    }

    private static int state = Pk.NONE;
    private static int dir;
    private static int grabCd;
    private static int leapT;
    private static int stateT;
    private static int mantleHold;
    private static boolean gripMode;
    private static boolean prevJump;
    private static Ledge ledge;
    private static Vec3 pA, pB, pC;

    private ParkourController() {
    }

    public static void reset() {
        state = Pk.NONE;
        grabCd = 0;
        leapT = 0;
        ledge = null;
    }

    // ---------- world helpers ----------

    private static boolean fullBlock(Level l, int x, int y, int z) {
        BlockPos bp = new BlockPos(x, y, z);
        BlockState s = l.getBlockState(bp);
        return s.isCollisionShapeFullBlock(l, bp);
    }

    private static boolean empty(Level l, int x, int y, int z) {
        BlockPos bp = new BlockPos(x, y, z);
        return l.getBlockState(bp).getCollisionShape(l, bp).isEmpty();
    }

    private static boolean solid(Level l, int x, int y, int z) {
        return !empty(l, x, y, z);
    }

    private static AABB box(double x, double y, double z) {
        return new AABB(x - 0.3, y, z - 0.3, x + 0.3, y + 1.8, z + 0.3);
    }

    private static int[] dirsByLook(LocalPlayer p, double minDot) {
        double yaw = Math.toRadians(p.getYRot());
        double lx = -Math.sin(yaw), lz = Math.cos(yaw);
        double[] dots = new double[4];
        for (int i = 0; i < 4; i++) dots[i] = Pk.DX[i] * lx + Pk.DZ[i] * lz;
        int a = 0;
        for (int i = 1; i < 4; i++) if (dots[i] > dots[a]) a = i;
        int b = -1;
        for (int i = 0; i < 4; i++) if (i != a && (b < 0 || dots[i] > dots[b])) b = i;
        if (dots[a] < minDot) return new int[0];
        if (dots[b] < minDot) return new int[]{a};
        return new int[]{a, b};
    }

    private static double planeDist(LocalPlayer p, int d) {
        int cx = Mth.floor(p.getX()), cz = Mth.floor(p.getZ());
        int dx = Pk.DX[d], dz = Pk.DZ[d];
        double plane = dx > 0 ? cx + 1 : dx < 0 ? cx : dz > 0 ? cz + 1 : cz;
        return dx != 0 ? Math.abs(plane - p.getX()) : Math.abs(plane - p.getZ());
    }

    /** Looks for a ledge whose top is between feet+minRel and feet+maxRel in the given direction. */
    private static Ledge ledgeFor(LocalPlayer p, int d, double minRel, double maxRel, boolean needHang) {
        Level l = p.level();
        int dx = Pk.DX[d], dz = Pk.DZ[d];
        double px = p.getX(), pz = p.getZ();
        int cx = Mth.floor(px), cz = Mth.floor(pz);
        double dist = planeDist(p, d);
        if (dist > 0.9) return null;
        double plane = dx > 0 ? cx + 1 : dx < 0 ? cx : dz > 0 ? cz + 1 : cz;
        double feet = p.getY();
        int lo = (int) Math.ceil(feet + minRel - 1.0 - 1.0E-6);
        int hi = (int) Math.floor(feet + maxRel - 1.0 + 1.0E-6);
        for (int by = lo; by <= hi; by++) {
            int fxp = cx + dx, fzp = cz + dz;
            if (!fullBlock(l, fxp, by, fzp)) continue;
            if (!empty(l, fxp, by + 1, fzp) || !empty(l, fxp, by + 2, fzp)) continue;
            Ledge le = new Ledge();
            le.bx = fxp;
            le.by = by;
            le.bz = fzp;
            le.dir = d;
            le.top = by + 1;
            le.hy = le.top - 2.1;
            if (dx != 0) {
                le.hx = dx > 0 ? plane - 0.34 : plane + 0.34;
                le.hz = Mth.clamp(pz, cz + 0.3, cz + 0.7);
            } else {
                le.hz = dz > 0 ? plane - 0.34 : plane + 0.34;
                le.hx = Mth.clamp(px, cx + 0.3, cx + 0.7);
            }
            if (needHang && !l.noCollision(p, box(le.hx, le.hy, le.hz))) continue;
            return le;
        }
        return null;
    }

    private static Ledge scan(LocalPlayer p, double minRel, double maxRel, boolean needHang) {
        for (int d : dirsByLook(p, 0.25)) {
            Ledge le = ledgeFor(p, d, minRel, maxRel, needHang);
            if (le != null) return le;
        }
        return null;
    }

    private static int findWallDir(LocalPlayer p) {
        Level l = p.level();
        int cx = Mth.floor(p.getX()), cz = Mth.floor(p.getZ());
        int y0 = Mth.floor(p.getY() + 0.3), y1 = Mth.floor(p.getY() + 1.3);
        for (int d : dirsByLook(p, 0.25)) {
            if (planeDist(p, d) > 0.58) continue;
            int x = cx + Pk.DX[d], z = cz + Pk.DZ[d];
            if (solid(l, x, y0, z) || solid(l, x, y1, z)) return d;
        }
        return -1;
    }

    private static boolean ledgeStill(Level l, Ledge le) {
        return fullBlock(l, le.bx, le.by, le.bz) && empty(l, le.bx, le.by + 1, le.bz) && empty(l, le.bx, le.by + 2, le.bz);
    }

    // ---------- state changes ----------

    private static void exit(PlayerFx fx, int cd) {
        state = Pk.NONE;
        grabCd = cd;
        ledge = null;
    }

    private static void startHang(LocalPlayer p, Ledge le, boolean grip) {
        state = Pk.HANG;
        ledge = le;
        dir = le.dir;
        stateT = 0;
        mantleHold = 0;
        gripMode = grip;
        Pk.stamina = Math.max(0f, Pk.stamina - 3f);
        p.setDeltaMovement(Vec3.ZERO);
    }

    private static boolean startMantle(LocalPlayer p, Ledge le) {
        Level l = p.level();
        Vec3 a = p.position();
        Vec3 b = new Vec3(le.hx, le.top + 0.02, le.hz);
        double cxm = Pk.DX[le.dir] != 0 ? le.bx + 0.5 : le.hx;
        double czm = Pk.DZ[le.dir] != 0 ? le.bz + 0.5 : le.hz;
        Vec3 c = new Vec3(cxm, le.top + 0.001, czm);
        if (!l.noCollision(p, box(b.x, b.y, b.z)) || !l.noCollision(p, box(c.x, c.y, c.z))) return false;
        pA = a;
        pB = b;
        pC = c;
        ledge = le;
        dir = le.dir;
        state = Pk.MANTLE;
        stateT = 0;
        Pk.stamina = Math.max(0f, Pk.stamina - 6f);
        return true;
    }

    private static boolean startVault(LocalPlayer p, Ledge le) {
        Level l = p.level();
        Vec3 a = p.position();
        Vec3 c = new Vec3(le.bx + 0.5, le.top + 0.001, le.bz + 0.5);
        if (!l.noCollision(p, box(c.x, c.y, c.z)) || !l.noCollision(p, box(c.x, c.y + 0.45, c.z))) return false;
        pA = a;
        pC = c;
        ledge = le;
        dir = le.dir;
        state = Pk.VAULT;
        stateT = 0;
        return true;
    }

    private static void startClimb(int d) {
        state = Pk.CLIMB;
        dir = d;
        stateT = 0;
        Pk.stamina = Math.max(0f, Pk.stamina - 2f);
    }

    private static void leap(LocalPlayer p, double vx, double vy, double vz, int cd) {
        state = Pk.LEAP;
        leapT = 14;
        grabCd = cd;
        ledge = null;
        Pk.stamina = Math.max(0f, Pk.stamina - 8f);
        p.setOnGround(false);
        p.setDeltaMovement(vx, vy, vz);
        p.fallDistance = 0;
    }

    // ---------- main tick ----------

    public static void tick(LocalPlayer p, PlayerFx fx) {
        Level l = p.level();
        boolean jump = p.input.jumping;
        boolean jumpPressed = jump && !prevJump;
        prevJump = jump;
        boolean grip = ClientModEvents.KEY_GRIP.isDown();
        boolean sneak = p.input.shiftKeyDown;
        float fwd = p.input.forwardImpulse;
        float left = p.input.leftImpulse;
        if (grabCd > 0) grabCd--;

        boolean allowed = !p.isSpectator() && !p.getAbilities().flying && !p.isInWater() && !p.isInLava()
                && !p.isPassenger() && !p.isSleeping() && !p.isFallFlying() && p.isAlive();
        if (!allowed) {
            if (state != Pk.NONE) exit(fx, 0);
            publish(fx);
            return;
        }

        if (state == Pk.NONE || state == Pk.LEAP) {
            if (state == Pk.LEAP && (--leapT <= 0 || p.onGround())) state = Pk.NONE;
            if (p.onGround()) Pk.stamina = Math.min(Pk.MAX_STAMINA, Pk.stamina + 1.2f);
            else if (!fx.gliding && !grip) Pk.stamina = Math.min(Pk.MAX_STAMINA, Pk.stamina + 0.1f);
            idle(p, fx, l, jump, jumpPressed, grip, fwd);
        } else if (state == Pk.CLIMB) {
            climb(p, fx, l, jumpPressed, grip, fwd, left);
        } else if (state == Pk.HANG || state == Pk.SHIMMY) {
            hang(p, fx, l, jumpPressed, grip, sneak, fwd, left);
        } else if (state == Pk.MANTLE) {
            mantle(p);
        } else if (state == Pk.VAULT) {
            vault(p);
        }
        publish(fx);
    }

    private static void publish(PlayerFx fx) {
        int s = state;
        if (s == Pk.LEAP && fx.gliding) s = Pk.NONE;
        fx.parkour = s;
        fx.dir = dir & 3;
    }

    private static void idle(LocalPlayer p, PlayerFx fx, Level l, boolean jump, boolean jumpPressed, boolean grip, float fwd) {
        // auto-grab a ledge while airborne with jump or grip held
        if (!p.onGround() && grabCd == 0 && (jump || grip) && Pk.stamina > 5f) {
            Ledge le = scan(p, 1.85, 2.75, true);
            if (le != null) {
                startHang(p, le, grip);
                return;
            }
        }
        if (p.onGround() && grabCd == 0) {
            if (jumpPressed) {
                Ledge le = scan(p, 1.1, 2.05, false);
                if (le != null && startMantle(p, le)) return;
            }
            if (p.isSprinting() && fwd > 0.5f) {
                Ledge le = scan(p, 0.6, 1.1, false);
                if (le != null && startVault(p, le)) return;
            }
        }
        if (grip && Pk.stamina > 5f && grabCd == 0 && !p.onClimbable()) {
            int d = findWallDir(p);
            if (d >= 0) startClimb(d);
        }
    }

    private static void faceWall(LocalPlayer p) {
        float yaw = Pk.yawOf(dir);
        p.yBodyRot = yaw;
        p.yBodyRotO = yaw;
    }

    private static void climb(LocalPlayer p, PlayerFx fx, Level l, boolean jumpPressed, boolean grip, float fwd, float left) {
        stateT++;
        int dx = Pk.DX[dir], dz = Pk.DZ[dir];
        int cx = Mth.floor(p.getX()), cz = Mth.floor(p.getZ());
        int y0 = Mth.floor(p.getY() + 0.3), y1 = Mth.floor(p.getY() + 1.3);
        boolean wall = solid(l, cx + dx, y0, cz + dz) || solid(l, cx + dx, y1, cz + dz);
        if (!wall || !grip) {
            exit(fx, 4);
            return;
        }
        if (p.onGround() && fwd <= 0f) {
            exit(fx, 4);
            return;
        }
        Pk.stamina -= fwd > 0.3f ? 0.35f : 0.12f;
        if (Pk.stamina <= 0f) {
            Pk.stamina = 0f;
            exit(fx, 25);
            return;
        }
        if (fwd > 0.3f) {
            Ledge le = ledgeFor(p, dir, 1.85, 2.3, true);
            if (le != null) {
                startHang(p, le, true);
                return;
            }
        }
        if (jumpPressed) {
            leap(p, -dx * 0.34, 0.42, -dz * 0.34, 10);
            return;
        }
        double lvx = Pk.DZ[dir], lvz = -Pk.DX[dir];
        double vy = fwd > 0.05f ? fwd * 0.10 : fwd * 0.12;
        double cling = planeDist(p, dir) > 0.45 ? 0.08 : 0.04;
        p.setDeltaMovement(lvx * left * 0.06 + dx * cling, vy, lvz * left * 0.06 + dz * cling);
        p.fallDistance = 0;
        faceWall(p);
    }

    private static void hang(LocalPlayer p, PlayerFx fx, Level l, boolean jumpPressed, boolean grip, boolean sneak, float fwd, float left) {
        Ledge le = ledge;
        if (le == null || !ledgeStill(l, le)) {
            exit(fx, 8);
            return;
        }
        stateT++;
        boolean release = sneak || (gripMode && !grip);
        Pk.stamina -= state == Pk.SHIMMY ? 0.25f : 0.12f;
        if (release || Pk.stamina <= 0f) {
            if (Pk.stamina < 0f) Pk.stamina = 0f;
            exit(fx, 12);
            return;
        }
        double lvx = Pk.DZ[dir], lvz = -Pk.DX[dir];
        int dx = Pk.DX[dir], dz = Pk.DZ[dir];

        // actions
        if (stateT >= 6) {
            if (jumpPressed && Math.abs(left) >= 0.3f) {
                double sg = Math.signum(left);
                leap(p, lvx * sg * 0.40 - dx * 0.05, 0.42, lvz * sg * 0.40 - dz * 0.05, 7);
                return;
            }
            if (jumpPressed && fwd <= -0.3f) {
                leap(p, -dx * 0.38, 0.38, -dz * 0.38, 7);
                return;
            }
            if (jumpPressed || (fwd > 0.7f && ++mantleHold >= 4)) {
                if (startMantle(p, le)) return;
            }
            if (fwd <= 0.7f) mantleHold = 0;
        }

        // shimmy along the ledge
        boolean moving = false;
        if (stateT >= 6 && Math.abs(left) > 0.3f) {
            double sg = Math.signum(left);
            double nx = le.hx + lvx * sg * 0.055;
            double nz = le.hz + lvz * sg * 0.055;
            double ex = nx + lvx * sg * 0.3;
            double ez = nz + lvz * sg * 0.3;
            int cellMain = Mth.floor(dx != 0 ? nz : nx);
            int cellEdge = Mth.floor(dx != 0 ? ez : ex);
            int bxc = dx != 0 ? le.bx : cellMain;
            int bzc = dx != 0 ? cellMain : le.bz;
            int bxe = dx != 0 ? le.bx : cellEdge;
            int bze = dx != 0 ? cellEdge : le.bz;
            boolean ok = fullBlock(l, bxe, le.by, bze) && empty(l, bxe, le.by + 1, bze) && empty(l, bxe, le.by + 2, bze)
                    && fullBlock(l, bxc, le.by, bzc) && l.noCollision(p, box(nx, le.hy, nz));
            if (ok) {
                le.hx = nx;
                le.hz = nz;
                le.bx = bxc;
                le.bz = bzc;
                moving = true;
            }
        }
        state = moving ? Pk.SHIMMY : Pk.HANG;

        // move toward the hold position: smooth grab, then locked
        double k = stateT < 6 ? 0.45 : 1.0;
        Vec3 cur = p.position();
        p.setPos(Mth.lerp(k, cur.x, le.hx), Mth.lerp(k, cur.y, le.hy), Mth.lerp(k, cur.z, le.hz));
        p.setDeltaMovement(Vec3.ZERO);
        p.setOnGround(false);
        p.fallDistance = 0;
        faceWall(p);
    }

    private static void mantle(LocalPlayer p) {
        stateT++;
        float t = stateT / (float) Pk.MANTLE_TICKS;
        Vec3 pos;
        if (t >= 1f) {
            pos = pC;
        } else if (t < 0.55f) {
            double u = Pk.smooth(t / 0.55f);
            pos = pA.add(pB.subtract(pA).scale(u));
        } else {
            double u = Pk.smooth((t - 0.55f) / 0.45f);
            pos = pB.add(pC.subtract(pB).scale(u));
        }
        p.setPos(pos.x, pos.y, pos.z);
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0;
        faceWall(p);
        if (t >= 1f) {
            exit(null, 5);
        }
    }

    private static void vault(LocalPlayer p) {
        stateT++;
        float t = Math.min(1f, stateT / (float) Pk.VAULT_TICKS);
        double u = Pk.smooth(t);
        double x = pA.x + (pC.x - pA.x) * u;
        double z = pA.z + (pC.z - pA.z) * u;
        double y = pA.y + (pC.y - pA.y) * u + 0.45 * Math.sin(Math.PI * t);
        p.setPos(x, y, z);
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0;
        faceWall(p);
        if (t >= 1f) {
            exit(null, 3);
            p.setDeltaMovement(Pk.DX[dir] * 0.12, 0, Pk.DZ[dir] * 0.12);
        }
    }
}
