package com.portalgun.client;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.UUID;

/** Render-thread recursion guard and per-pass projection state for portal FBO rendering. */
public final class PortalRenderContext {
    private static boolean renderingPortal = false;
    @Nullable private static Matrix4f unobliquedProjection = null;
    @Nullable private static UUID entryPortalId = null;
    @Nullable private static UUID exitPortalId = null;

    private PortalRenderContext() {}

    public static boolean isRenderingPortal() {
        return renderingPortal;
    }

    @Nullable
    public static Matrix4f getUnobliquedProjection() {
        return unobliquedProjection;
    }

    @Nullable
    public static UUID getEntryPortalId() {
        return entryPortalId;
    }

    @Nullable
    public static UUID getExitPortalId() {
        return exitPortalId;
    }

    public static void begin(UUID entryId, UUID exitId, Matrix4f unobliquedProj) {
        renderingPortal = true;
        entryPortalId = entryId;
        exitPortalId = exitId;
        unobliquedProjection = new Matrix4f(unobliquedProj);
    }

    public static void end() {
        renderingPortal = false;
        entryPortalId = null;
        exitPortalId = null;
        unobliquedProjection = null;
    }
}
