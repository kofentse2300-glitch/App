package com.portalgun.client;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3d;

import java.util.UUID;

/** Render-thread recursion guard and per-pass state for synchronous portal FBO rendering. */
public final class PortalRenderContext {
    private static boolean renderingPortal = false;
    @Nullable private static Matrix4f unobliquedProjection = null;
    @Nullable private static UUID entryPortalId = null;
    @Nullable private static UUID exitPortalId = null;
    private static double exitPx, exitPy, exitPz;
    private static double exitNx, exitNy, exitNz;

    private PortalRenderContext() {}

    public static boolean isRenderingPortal() { return renderingPortal; }
    @Nullable public static Matrix4f getUnobliquedProjection() { return unobliquedProjection; }
    @Nullable public static UUID getEntryPortalId() { return entryPortalId; }
    @Nullable public static UUID getExitPortalId() { return exitPortalId; }

    /** Returns true if an AABB [min..max] is strictly behind the exit portal clipping plane. */
    public static boolean isBoxBehindExitPlane(double minX, double minY, double minZ,
                                               double maxX, double maxY, double maxZ) {
        // Choose the AABB corner furthest along +exitNormal
        double px = exitNx >= 0.0 ? maxX : minX;
        double py = exitNy >= 0.0 ? maxY : minY;
        double pz = exitNz >= 0.0 ? maxZ : minZ;
        double d = (px - exitPx) * exitNx + (py - exitPy) * exitNy + (pz - exitPz) * exitNz;
        return d < -0.5;
    }

    public static void begin(UUID entryId, UUID exitId, Vector3d exitCenter, Vector3d exitNormal,
                             Matrix4f unobliquedProj) {
        renderingPortal = true;
        entryPortalId = entryId;
        exitPortalId = exitId;
        exitPx = exitCenter.x; exitPy = exitCenter.y; exitPz = exitCenter.z;
        exitNx = exitNormal.x; exitNy = exitNormal.y; exitNz = exitNormal.z;
        unobliquedProjection = new Matrix4f(unobliquedProj);
    }

    public static void end() {
        renderingPortal = false;
        entryPortalId = null;
        exitPortalId = null;
        unobliquedProjection = null;
    }
}
