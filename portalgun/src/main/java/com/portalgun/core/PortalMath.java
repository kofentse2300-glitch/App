package com.portalgun.core;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Pure 3D portal coordinate-frame, seamless teleport, camera-view, and oblique
 * near-plane clipping mathematics. Zero Minecraft world/registry imports so
 * every invariant can be verified directly by fast JUnit 5 tests.
 *
 * Frame convention (right-handed):
 *   normal (n): outward unit normal of the portal surface into open air.
 *   up     (v): tall-axis unit vector of the oval (world +Y for vertical walls).
 *   right  (u): v x n  (det([u, v, n]) == +1).
 *
 * Proper-rotation mapping entering portal A -> exiting portal B (det == +1):
 *   u_A -> -u_B,   v_A -> +v_B,   n_A -> -n_B.
 */
public final class PortalMath {
    private static final double EPS = 1.0e-7;

    private PortalMath() {}

    public record Frame(Vector3d center, Vector3d right, Vector3d up, Vector3d normal,
                        double halfWidth, double halfHeight) {
        public static Frame of(Vector3d center, Vector3d normalIn, Vector3d upHintIn,
                               double width, double height) {
            Vector3d n = new Vector3d(normalIn).normalize();
            Vector3d upHint = new Vector3d(upHintIn);
            // Orthonormalize up against normal
            double proj = upHint.dot(n);
            upHint.sub(n.x * proj, n.y * proj, n.z * proj);
            if (upHint.lengthSquared() < EPS) {
                upHint.set(Math.abs(n.y) < 0.9 ? new Vector3d(0, 1, 0) : new Vector3d(0, 0, -1));
                proj = upHint.dot(n);
                upHint.sub(n.x * proj, n.y * proj, n.z * proj);
            }
            Vector3d v = upHint.normalize();
            Vector3d u = new Vector3d(v).cross(n).normalize();
            return new Frame(new Vector3d(center), u, v, n, width * 0.5, height * 0.5);
        }

        public double signedDistance(double x, double y, double z) {
            return (x - center.x) * normal.x + (y - center.y) * normal.y + (z - center.z) * normal.z;
        }

        public double localU(double x, double y, double z) {
            return (x - center.x) * right.x + (y - center.y) * right.y + (z - center.z) * right.z;
        }

        public double localV(double x, double y, double z) {
            return (x - center.x) * up.x + (y - center.y) * up.y + (z - center.z) * up.z;
        }

        public boolean isInsideOval(double x, double y, double z, double margin) {
            double u = localU(x, y, z);
            double v = localV(x, y, z);
            double hw = Math.max(0.05, halfWidth + margin);
            double hh = Math.max(0.05, halfHeight + margin);
            double nu = u / hw;
            double nv = v / hh;
            return (nu * nu + nv * nv) <= 1.0;
        }

        public boolean isInsideRect(double x, double y, double z, double marginU, double marginV) {
            return Math.abs(localU(x, y, z)) <= (halfWidth + marginU)
                && Math.abs(localV(x, y, z)) <= (halfHeight + marginV);
        }

        public boolean isVerticalWall() {
            return Math.abs(normal.y) < 0.5;
        }
    }

    /** Transforms a direction/velocity vector from entering portal A to exiting portal B. */
    public static Vector3d transformVector(Frame from, Frame to, Vector3d vec) {
        double cu = vec.dot(from.right);
        double cv = vec.dot(from.up);
        double cn = vec.dot(from.normal);
        return new Vector3d(
            -to.right.x * cu + to.up.x * cv - to.normal.x * cn,
            -to.right.y * cu + to.up.y * cv - to.normal.y * cn,
            -to.right.z * cu + to.up.z * cv - to.normal.z * cn
        );
    }

    /** Transforms a direction vector (float) from entering portal A to exiting portal B. */
    public static Vector3f transformVector(Frame from, Frame to, Vector3f vec) {
        Vector3d r = transformVector(from, to, new Vector3d(vec.x, vec.y, vec.z));
        return new Vector3f((float) r.x, (float) r.y, (float) r.z);
    }

    /** Transforms a world point across the portal pair A -> B. */
    public static Vector3d transformPoint(Frame from, Frame to, Vector3d pt) {
        Vector3d rel = new Vector3d(pt).sub(from.center);
        Vector3d mapped = transformVector(from, to, rel);
        return mapped.add(to.center);
    }

    /** Returns the 3x3 rotation matrix mapping vectors from A into B (determinant == +1). */
    public static Matrix3f rotationMatrix(Frame from, Frame to) {
        Vector3d ex = transformVector(from, to, new Vector3d(1, 0, 0));
        Vector3d ey = transformVector(from, to, new Vector3d(0, 1, 0));
        Vector3d ez = transformVector(from, to, new Vector3d(0, 0, 1));
        return new Matrix3f(
            (float) ex.x, (float) ex.y, (float) ex.z,
            (float) ey.x, (float) ey.y, (float) ey.z,
            (float) ez.x, (float) ez.y, (float) ez.z
        );
    }

    /**
     * Converts Minecraft yaw/pitch degrees into a unit look vector.
     * Matches Entity.calculateViewVector: yaw=0 -> +Z (South), yaw=90 -> -X (West).
     */
    public static Vector3d lookFromYawPitch(float yawDeg, float pitchDeg) {
        double yaw = Math.toRadians(yawDeg);
        double pitch = Math.toRadians(pitchDeg);
        double cosP = Math.cos(pitch);
        return new Vector3d(
            -Math.sin(yaw) * cosP,
            -Math.sin(pitch),
            Math.cos(yaw) * cosP
        );
    }

    /**
     * Transforms an entity's Minecraft (yaw, pitch) through portal A -> B.
     * Returns float[]{newYawDeg, newPitchDeg}, keeping the entity's camera upright
     * and smoothly avoiding gimbal lock when exiting straight up/down.
     */
    public static float[] transformYawPitch(Frame from, Frame to, float yawDeg, float pitchDeg) {
        Vector3d look = lookFromYawPitch(yawDeg, pitchDeg);
        Vector3d outLook = transformVector(from, to, look).normalize();

        double horiz = Math.hypot(outLook.x, outLook.z);
        float newPitch = (float) Math.toDegrees(-Math.asin(Math.max(-1.0, Math.min(1.0, outLook.y))));
        float newYaw;
        if (horiz < 1.0e-4) {
            // Looking straight up/down after exit: derive yaw from transformed screen-up or player-up
            Vector3d up = lookFromYawPitch(yawDeg, pitchDeg - 90.0f);
            Vector3d outUp = transformVector(from, to, up);
            if (Math.hypot(outUp.x, outUp.z) < 1.0e-4) {
                newYaw = yawDeg;
            } else {
                newYaw = (float) Math.toDegrees(Math.atan2(-outUp.x, outUp.z));
            }
        } else {
            newYaw = (float) Math.toDegrees(Math.atan2(-outLook.x, outLook.z));
        }
        return new float[]{wrapDegrees(newYaw), Math.max(-89.5f, Math.min(89.5f, newPitch))};
    }

    public static float wrapDegrees(float deg) {
        float r = deg % 360.0f;
        if (r >= 180.0f) r -= 360.0f;
        if (r < -180.0f) r += 360.0f;
        return r;
    }

    /**
     * Checks whether the movement segment [prev -> curr] crossed the portal plane
     * from its front side (d >= -tolerance) to its portal/back side (d <= triggerDist).
     * Returns the interpolation fraction t in [0, 1] of crossing, or -1 if no crossing.
     */
    public static double segmentCrossesPortal(Frame portal, Vector3d prev, Vector3d curr,
                                              double triggerDist, double ovalMargin) {
        double d0 = portal.signedDistance(prev.x, prev.y, prev.z);
        double d1 = portal.signedDistance(curr.x, curr.y, curr.z);
        // Must be crossing inward (toward -normal) across the trigger threshold
        if (d1 > triggerDist) {
            return -1.0;
        }
        if (d0 < -0.95) {
            // Already far behind the portal wall
            return -1.0;
        }
        double denom = d0 - d1;
        double t;
        if (denom <= EPS) {
            // Barely moving along normal: only trigger if already right on the threshold moving inward
            if (d1 <= triggerDist && d0 >= triggerDist - 0.08) {
                t = 1.0;
            } else {
                return -1.0;
            }
        } else {
            t = Math.max(0.0, Math.min(1.0, (d0 - triggerDist) / denom));
        }
        double hx = prev.x + (curr.x - prev.x) * t;
        double hy = prev.y + (curr.y - prev.y) * t;
        double hz = prev.z + (curr.z - prev.z) * t;
        return portal.isInsideRect(hx, hy, hz, ovalMargin, ovalMargin) ? t : -1.0;
    }

    /**
     * Computes exit velocity preserving full momentum ("speedy thing goes in, speedy
     * thing comes out"), adding only a gentle minimum hop when exiting an upward-facing
     * floor portal slowly so gravity doesn't immediately pull the entity back inside.
     */
    public static Vector3d computeExitVelocity(Frame from, Frame to, Vector3d inVel,
                                               double minFloorExitSpeed, double maxSpeed) {
        Vector3d out = transformVector(from, to, inVel);
        if (to.normal.y > 0.5) {
            // Exiting a floor portal upward
            if (out.y < minFloorExitSpeed) {
                out.y = minFloorExitSpeed;
            }
        } else {
            // Ensure tiny outward velocity when gently creeping through a wall/ceiling portal
            double outward = out.dot(to.normal);
            if (outward < 0.06) {
                out.add(to.normal.x * (0.06 - outward),
                        to.normal.y * (0.06 - outward),
                        to.normal.z * (0.06 - outward));
            }
        }
        double speed = out.length();
        if (speed > maxSpeed && speed > EPS) {
            out.mul(maxSpeed / speed);
        }
        return out;
    }

    /**
     * Builds the OpenGL view rotation matrix (world-relative -> eye space) for a
     * camera with orthonormal forward (f), up (u), and right (r = f x u).
     * Eye space looks down -Z, with +X right and +Y up.
     */
    public static Matrix4f buildViewRotation(Vector3f forward, Vector3f up) {
        Vector3f f = new Vector3f(forward).normalize();
        Vector3f r = new Vector3f(f).cross(up).normalize();
        Vector3f u = new Vector3f(r).cross(f).normalize();
        // JOML constructor takes column-major arguments (col0, col1, col2, col3)
        return new Matrix4f(
            r.x, u.x, -f.x, 0.0f,
            r.y, u.y, -f.y, 0.0f,
            r.z, u.z, -f.z, 0.0f,
            0.0f, 0.0f, 0.0f, 1.0f
        );
    }

    /**
     * Builds the Minecraft Camera orientation quaternion whose columns are [left, up, forward].
     * (In Minecraft 1.20.1 Camera: left = -right, up = +up, forward = +look.)
     */
    public static Quaternionf buildCameraQuaternion(Vector3f forward, Vector3f up) {
        Vector3f f = new Vector3f(forward).normalize();
        Vector3f r = new Vector3f(f).cross(up).normalize();
        Vector3f u = new Vector3f(r).cross(f).normalize();
        Vector3f l = new Vector3f(r).negate();
        Matrix3f basis = new Matrix3f(
            l.x, l.y, l.z,
            u.x, u.y, u.z,
            f.x, f.y, f.z
        );
        return new Quaternionf().setFromNormalized(basis);
    }

    /**
     * Applies Eric Lengyel's oblique near-plane clipping to an OpenGL perspective
     * projection matrix (NDC z in [-1, 1]) so every fragment on the back side of
     * clipPlaneEye (c.x*x + c.y*y + c.z*z + c.w < 0) is cleanly clipped before
     * reaching the portal framebuffer.
     *
     * Expects clipPlaneEye to be in eye space with c.w < 0 when the camera sits
     * on the clipped side behind the exit portal (looking outward through it).
     */
    public static Matrix4f applyObliqueNearPlane(Matrix4f baseProj, Vector4f clipPlaneEye) {
        Matrix4f out = new Matrix4f(baseProj);
        float len = (float) Math.sqrt(
            clipPlaneEye.x * clipPlaneEye.x
          + clipPlaneEye.y * clipPlaneEye.y
          + clipPlaneEye.z * clipPlaneEye.z
        );
        if (len < 1.0e-5f) {
            return out;
        }
        Vector4f c = new Vector4f(clipPlaneEye).div(len);
        // Only apply when the virtual camera is strictly behind the exit portal plane
        // (i.e. c.w < -0.06, meaning distance from origin to plane along +c is > 0.06)
        if (c.w > -0.06f) {
            return out;
        }
        Matrix4f inv = new Matrix4f(baseProj).invert();
        if (!inv.isFinite()) {
            return out;
        }
        Vector4f q = new Vector4f(Math.signum(c.x), Math.signum(c.y), 1.0f, 1.0f);
        inv.transform(q);
        float dot = c.dot(q);
        if (dot <= 1.0e-4f) {
            return out;
        }
        float scale = 2.0f / dot;
        out.m02(c.x * scale - baseProj.m03());
        out.m12(c.y * scale - baseProj.m13());
        out.m22(c.z * scale - baseProj.m23());
        out.m32(c.w * scale - baseProj.m33());
        return out;
    }

    /**
     * Converts a world-space portal plane (point + outward normal) into eye space
     * relative to virtualCameraPos and viewRot.
     */
    public static Vector4f worldPlaneToEyeSpace(Vector3d planePoint, Vector3d planeNormal,
                                                Vector3d camPos, Matrix4f viewRot) {
        Vector3f nEye = new Vector3f((float) planeNormal.x, (float) planeNormal.y, (float) planeNormal.z);
        viewRot.transformDirection(nEye).normalize();
        Vector3f pEye = new Vector3f(
            (float) (planePoint.x - camPos.x),
            (float) (planePoint.y - camPos.y),
            (float) (planePoint.z - camPos.z)
        );
        viewRot.transformPosition(pEye);
        float dEye = -nEye.dot(pEye);
        return new Vector4f(nEye.x, nEye.y, nEye.z, dEye);
    }
}
