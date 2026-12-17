package com.portalgun;

import com.portalgun.core.PortalMath;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PortalMathTest {
    private static final double EPS = 1e-5;

    private static PortalMath.Frame[] allSixFrames() {
        return new PortalMath.Frame[]{
            PortalMath.Frame.of(new Vector3d(10, 65, 20), new Vector3d(0, 0, 1),  new Vector3d(0, 1, 0), 1, 2),
            PortalMath.Frame.of(new Vector3d(-5, 70, 12), new Vector3d(0, 0, -1), new Vector3d(0, 1, 0), 1, 2),
            PortalMath.Frame.of(new Vector3d(3, 64, -8),  new Vector3d(1, 0, 0),  new Vector3d(0, 1, 0), 1, 2),
            PortalMath.Frame.of(new Vector3d(8, 66, 0),   new Vector3d(-1, 0, 0), new Vector3d(0, 1, 0), 1, 2),
            PortalMath.Frame.of(new Vector3d(0, 64, 0),   new Vector3d(0, 1, 0),  new Vector3d(0, 0, -1), 1, 2),
            PortalMath.Frame.of(new Vector3d(0, 72, 4),   new Vector3d(0, -1, 0), new Vector3d(1, 0, 0), 1, 2),
        };
    }

    @Test
    void all36FaceCombinationsAreProperRotationsAndInvertible() {
        PortalMath.Frame[] frames = allSixFrames();
        Vector3d samplePt = new Vector3d(12.3, 65.7, 21.4);
        Vector3d sampleVel = new Vector3d(0.7, -1.9, -0.4);
        for (PortalMath.Frame a : frames) {
            // Frame itself must be right-handed orthonormal
            double detFrame = new Vector3d(a.right()).cross(a.up()).dot(a.normal());
            assertEquals(1.0, detFrame, EPS);

            for (PortalMath.Frame b : frames) {
                Matrix3f rot = PortalMath.rotationMatrix(a, b);
                assertEquals(1.0f, rot.determinant(), 1e-4f, "Portal transform must be proper rotation (det=+1)");

                // Entering normal -nA must map to exiting normal +nB
                Vector3d outN = PortalMath.transformVector(a, b, new Vector3d(a.normal()).negate());
                assertEquals(0.0, outN.distance(b.normal()), EPS);

                // Round-trip point & vector A -> B -> A must be identity
                Vector3d rtPt = PortalMath.transformPoint(b, a, PortalMath.transformPoint(a, b, samplePt));
                assertEquals(0.0, rtPt.distance(samplePt), EPS);

                Vector3d outV = PortalMath.transformVector(a, b, sampleVel);
                assertEquals(sampleVel.length(), outV.length(), EPS, "Speed must be preserved");
                Vector3d rtV = PortalMath.transformVector(b, a, outV);
                assertEquals(0.0, rtV.distance(sampleVel), EPS);
            }
        }
    }

    @Test
    void facingOppositeWallsActLikeIdentityDoorway() {
        PortalMath.Frame a = PortalMath.Frame.of(new Vector3d(0, 65, 0), new Vector3d(0, 0, 1), new Vector3d(0, 1, 0), 1, 2);
        PortalMath.Frame b = PortalMath.Frame.of(new Vector3d(0, 65, 100), new Vector3d(0, 0, -1), new Vector3d(0, 1, 0), 1, 2);
        Vector3d v = new Vector3d(0.3, 0.1, -0.8);
        assertEquals(0.0, PortalMath.transformVector(a, b, v).distance(v), EPS);
    }

    @Test
    void sideBySideSameWallFlips180Horizontally() {
        PortalMath.Frame a = PortalMath.Frame.of(new Vector3d(0, 65, 0), new Vector3d(0, 0, 1), new Vector3d(0, 1, 0), 1, 2);
        PortalMath.Frame b = PortalMath.Frame.of(new Vector3d(5, 65, 0), new Vector3d(0, 0, 1), new Vector3d(0, 1, 0), 1, 2);
        Vector3d out = PortalMath.transformVector(a, b, new Vector3d(0, 0, -1));
        assertEquals(0.0, out.distance(new Vector3d(0, 0, 1)), EPS);
        // Standing 3 blocks in front of A -> virtual camera sits 3 blocks behind B
        Vector3d camB = PortalMath.transformPoint(a, b, new Vector3d(0, 66, 3));
        assertEquals(0.0, camB.distance(new Vector3d(5, 66, -3)), EPS);
        // Walking North (yaw=180) into A exits facing South (yaw=0)
        float[] yp = PortalMath.transformYawPitch(a, b, 180.0f, 5.0f);
        assertEquals(0.0f, yp[0], 0.1f);
        assertEquals(5.0f, yp[1], 0.1f);
    }

    @Test
    void floorToWallFlingConservesFullSpeed() {
        PortalMath.Frame floor = PortalMath.Frame.of(new Vector3d(0, 64, 0), new Vector3d(0, 1, 0), new Vector3d(0, 0, -1), 1, 2);
        PortalMath.Frame wall = PortalMath.Frame.of(new Vector3d(10, 70, 0), new Vector3d(1, 0, 0), new Vector3d(0, 1, 0), 1, 2);
        Vector3d out = PortalMath.computeExitVelocity(floor, wall, new Vector3d(0, -3.0, 0), 0.5, 4.6);
        assertEquals(3.0, out.x, EPS);
        assertEquals(0.0, out.y, EPS);
        assertEquals(0.0, out.z, EPS);
    }

    @Test
    void highSpeedSweptSegmentCatchesPortalCrossingWithoutTunneling() {
        PortalMath.Frame wall = PortalMath.Frame.of(new Vector3d(0, 65, 0), new Vector3d(0, 0, 1), new Vector3d(0, 1, 0), 1, 2);
        double t = PortalMath.segmentCrossesPortal(wall, new Vector3d(0.1, 65.2, 2.0), new Vector3d(0.1, 65.2, -2.0), 0.08, 0.1);
        assertTrue(t > 0.45 && t < 0.55, "Should detect midpoint crossing, got t=" + t);
        // Moving completely outside doorway width must not trigger
        double miss = PortalMath.segmentCrossesPortal(wall, new Vector3d(2.0, 65.2, 2.0), new Vector3d(2.0, 65.2, -2.0), 0.08, 0.1);
        assertTrue(miss < 0.0);
    }

    @Test
    void obliqueNearPlaneClipsBackingWallAndKeepsFrontWorld() {
        Matrix4f proj = new Matrix4f().perspective((float) Math.toRadians(70.0), 16.0f / 9.0f, 0.05f, 256.0f);
        // Camera at (0,0,-3) looking +Z (view space looks -Z), exit portal at (0,0,0) facing +Z
        Matrix4f viewRot = PortalMath.buildViewRotation(new Vector3f(0, 0, 1), new Vector3f(0, 1, 0));
        Vector4f planeEye = PortalMath.worldPlaneToEyeSpace(
            new Vector3d(0, 0, 0), new Vector3d(0, 0, 1), new Vector3d(0, 0, -3), viewRot
        );
        Matrix4f oblique = PortalMath.applyObliqueNearPlane(proj, planeEye);

        // Point inside wall behind portal (world z=-1 -> eye z=-2) must have ndc.z < -1 (clipped!)
        Vector4f behind = new Vector4f(0, 0, -2, 1).mul(oblique);
        assertTrue(behind.z / behind.w < -1.0f, "Point behind exit portal must be clipped, ndc.z=" + (behind.z / behind.w));

        // Point right on exit portal plane (eye z=-3) must have ndc.z == -1 (near plane!)
        Vector4f onPlane = new Vector4f(0, 0, -3, 1).mul(oblique);
        assertEquals(-1.0f, onPlane.z / onPlane.w, 1e-3f);

        // Point in front of exit portal (world z=+5 -> eye z=-8) must stay strictly inside [-1, 1]
        Vector4f inFront = new Vector4f(0, 0, -8, 1).mul(oblique);
        float zFront = inFront.z / inFront.w;
        assertTrue(zFront > -1.0f && zFront < 1.0f, "Point in front of portal must remain visible, ndc.z=" + zFront);
    }
}
