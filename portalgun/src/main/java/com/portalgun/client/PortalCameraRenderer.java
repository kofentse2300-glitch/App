package com.portalgun.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.portalgun.PortalGunMod;
import com.portalgun.core.PortalData;
import com.portalgun.core.PortalManager;
import com.portalgun.core.PortalMath;
import com.portalgun.mixin.client.CameraAccessor;
import com.portalgun.mixin.client.MinecraftAccessor;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.SectionPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Renders live, crystal-clear views of the exit side of each visible linked portal
 * into a dedicated off-screen TextureTarget framebuffer using:
 *   - Exact proper-rotation transformed virtual camera (supports all 36 orientations)
 *   - Lengyel oblique near-plane clipping (cleanly hides the wall behind the exit portal)
 *   - Un-obliqued frustum/sky/clouds via LevelRendererMixin
 *   - Temporary smartCull bypass (virtual camera may sit inside solid rock behind exit)
 *   - Detached camera flag so you can even see yourself through a portal!
 */
public final class PortalCameraRenderer {
    private static final double MAX_RENDER_DIST_SQ = 76.0 * 76.0;
    private static final Map<UUID, TextureTarget> TARGETS = new HashMap<>();
    private static final Set<UUID> READY_THIS_FRAME = new HashSet<>();
    private static final Camera VIRTUAL_CAMERA = new Camera();
    private static boolean loggedError = false;
    private static int consecutiveErrors = 0;

    private PortalCameraRenderer() {}

    public static void renderVisiblePortals(Minecraft mc, GameRenderer gameRenderer,
                                            Camera mainCamera, Matrix4f mainViewPose, Matrix4f mainProj,
                                            float partialTick, long finishNanoTime) {
        READY_THIS_FRAME.clear();
        if (consecutiveErrors >= 5) return;

        ClientLevel level = mc.level;
        if (level == null || !PortalManager.hasAnyPortals(level)) return;

        List<PortalData> portals = PortalManager.getPortals(level);
        if (portals.isEmpty()) return;

        // Prune framebuffers belonging to closed/replaced portals
        if (TARGETS.size() > portals.size()) {
            Set<UUID> live = new HashSet<>();
            for (PortalData p : portals) live.add(p.getId());
            TARGETS.entrySet().removeIf(e -> {
                if (!live.contains(e.getKey())) {
                    e.getValue().destroyBuffers();
                    return true;
                }
                return false;
            });
        }

        RenderTarget mainTarget = mc.getMainRenderTarget();
        int fbW = mainTarget.width;
        int fbH = mainTarget.height;
        if (fbW <= 0 || fbH <= 0) return;
        // Native 1:1 sharpness up to 1080p; gently cap ultra-high 4K displays for high FPS
        if (fbW > 1920) {
            float scale = 1920.0f / fbW;
            fbW = 1920;
            fbH = Math.max(1, Math.round(fbH * scale));
        }

        Vec3 camPos = mainCamera.getPosition();
        Vector3f camFwd = new Vector3f(mainCamera.getLookVector());
        Vector3f camUp = new Vector3f(mainCamera.getUpVector());

        int rendered = 0;
        for (PortalData portal : portals) {
            if (rendered >= 4) break; // Safety cap in crowded multiplayer rooms
            PortalData partner = PortalManager.findPartner(level, portal);
            if (partner == null) continue;

            // Ensure the exit portal's chunk is actually loaded on the client
            int exitCx = SectionPos.blockToSectionCoord(partner.getCenter().x);
            int exitCz = SectionPos.blockToSectionCoord(partner.getCenter().z);
            if (!level.hasChunk(exitCx, exitCz)) continue;

            Vec3 toPortal = portal.getCenter().subtract(camPos);
            double distSq = toPortal.lengthSqr();
            if (distSq > MAX_RENDER_DIST_SQ) continue;

            // Only render when viewing from the front side (allow slight margin during crossing)
            double signedDist = portal.getFrame().signedDistance(camPos.x, camPos.y, camPos.z);
            if (signedDist < -0.35) continue;

            // Simple wide facing check (always render when very close)
            if (distSq > 9.0) {
                double invLen = 1.0 / Math.sqrt(distSq);
                double dot = (toPortal.x * camFwd.x + toPortal.y * camFwd.y + toPortal.z * camFwd.z) * invLen;
                if (dot < -0.25) continue;
            }

            TextureTarget fbo = getOrCreateTarget(portal.getId(), fbW, fbH);
            if (capturePortalView(mc, gameRenderer, mainCamera, mainViewPose, mainProj, fbo,
                portal, partner, camPos, camFwd, camUp, partialTick, finishNanoTime)) {
                READY_THIS_FRAME.add(portal.getId());
                rendered++;
            }
        }
    }

    private static TextureTarget getOrCreateTarget(UUID id, int w, int h) {
        TextureTarget existing = TARGETS.get(id);
        if (existing != null) {
            if (existing.width == w && existing.height == h) {
                return existing;
            }
            existing.destroyBuffers();
        }
        TextureTarget created = new TextureTarget(w, h, true, Minecraft.ON_OSX);
        created.setClearColor(0.0f, 0.0f, 0.0f, 1.0f);
        created.setFilterMode(GL11.GL_LINEAR);
        TARGETS.put(id, created);
        return created;
    }

    private static boolean capturePortalView(Minecraft mc, GameRenderer gameRenderer,
                                             Camera mainCamera, Matrix4f mainViewPose, Matrix4f mainProj,
                                             TextureTarget fbo, PortalData entry, PortalData exit,
                                             Vec3 camPos, Vector3f camFwd, Vector3f camUp,
                                             float partialTick, long finishNanoTime) {
        PortalMath.Frame fA = entry.getFrame();
        PortalMath.Frame fB = exit.getFrame();

        Vector3d camB = PortalMath.transformPoint(fA, fB, new Vector3d(camPos.x, camPos.y, camPos.z));
        Vector3f fwdB = PortalMath.transformVector(fA, fB, camFwd).normalize();
        Vector3f upB = PortalMath.transformVector(fA, fB, camUp).normalize();
        Vector3f rightB = new Vector3f(fwdB).cross(upB);
        if (rightB.lengthSquared() < 1.0e-6f) {
            return false;
        }
        rightB.normalize();
        upB.set(rightB).cross(fwdB).normalize();
        Vector3f leftB = new Vector3f(rightB).negate();

        // Populate virtual Camera via accessor
        CameraAccessor acc = (CameraAccessor) VIRTUAL_CAMERA;
        acc.portalgun$setInitialized(true);
        acc.portalgun$setLevel(mc.level);
        acc.portalgun$setEntity(mc.getCameraEntity() != null ? mc.getCameraEntity() : mc.player);
        acc.portalgun$setPosition(new Vec3(camB.x, camB.y, camB.z));
        acc.portalgun$getForwards().set(fwdB);
        acc.portalgun$getUp().set(upB);
        acc.portalgun$getLeft().set(leftB);
        acc.portalgun$getRotation().set(PortalMath.buildCameraQuaternion(fwdB, upB));
        float[] yp = new float[]{
            (float) Math.toDegrees(Math.atan2(-fwdB.x, fwdB.z)),
            (float) Math.toDegrees(-Math.asin(Math.max(-1.0f, Math.min(1.0f, fwdB.y))))
        };
        acc.portalgun$setYRot(yp[0]);
        acc.portalgun$setXRot(yp[1]);
        // Detached so the player's own 3D body renders if looking across into the other portal!
        acc.portalgun$setDetached(true);

        Matrix4f baseMainView = PortalMath.buildViewRotation(camFwd, camUp);
        Matrix4f bobAndTilt = new Matrix4f(mainViewPose).mul(new Matrix4f(baseMainView).invert());
        if (!bobAndTilt.isFinite()) {
            bobAndTilt.identity();
        }
        Matrix4f viewRot = bobAndTilt.mul(PortalMath.buildViewRotation(fwdB, upB));
        PoseStack virtualPose = new PoseStack();
        virtualPose.last().pose().set(viewRot);
        virtualPose.last().normal().set(PortalMath.buildViewRotation(fwdB, upB));

        // Build oblique near-plane clipping matrix slightly flush with the exit portal's outward face
        // (+0.02 along normal) so the solid backing wall behind the exit portal is completely clipped away!
        Vector3d clipPoint = new Vector3d(
            fB.center().x + fB.normal().x * 0.02,
            fB.center().y + fB.normal().y * 0.02,
            fB.center().z + fB.normal().z * 0.02
        );
        Vector4f clipPlaneEye = PortalMath.worldPlaneToEyeSpace(clipPoint, fB.normal(), camB, viewRot);
        Matrix4f obliqueProj = PortalMath.applyObliqueNearPlane(mainProj, clipPlaneEye);

        // Save global render state cleanly
        MinecraftAccessor mcAcc = (MinecraftAccessor) mc;
        RenderTarget prevTarget = mcAcc.portalgun$getMainRenderTarget();
        boolean prevSmartCull = mc.smartCull;
        Matrix4f prevProj = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting prevSort = RenderSystem.getVertexSorting();
        PoseStack mvStack = RenderSystem.getModelViewStack();
        Matrix4f prevMv = new Matrix4f(mvStack.last().pose());

        boolean pushedMv = false;
        try {
            PortalRenderContext.begin(entry.getId(), exit.getId(), fB.center(), fB.normal(), mainProj);
            mc.smartCull = false;
            mcAcc.portalgun$setMainRenderTarget(fbo);
            fbo.bindWrite(true);
            RenderSystem.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);

            mvStack.pushPose();
            pushedMv = true;
            mvStack.setIdentity();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(obliqueProj, VertexSorting.DISTANCE_TO_ORIGIN);

            mc.levelRenderer.renderLevel(
                virtualPose,
                partialTick,
                finishNanoTime,
                false,
                VIRTUAL_CAMERA,
                gameRenderer,
                gameRenderer.lightTexture(),
                obliqueProj
            );

            consecutiveErrors = 0;
            return true;
        } catch (Throwable t) {
            consecutiveErrors++;
            if (!loggedError) {
                loggedError = true;
                PortalGunMod.LOGGER.error("Portal see-through render pass encountered an error (falling back if repeated)", t);
            }
            return false;
        } finally {
            if (pushedMv) mvStack.popPose();
            mvStack.last().pose().set(prevMv);
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(prevProj, prevSort != null ? prevSort : VertexSorting.DISTANCE_TO_ORIGIN);
            mc.smartCull = prevSmartCull;
            mcAcc.portalgun$setMainRenderTarget(prevTarget);
            prevTarget.bindWrite(true);
            PortalRenderContext.end();
        }
    }

    @Nullable
    public static TextureTarget getReadyTarget(UUID portalId) {
        if (!READY_THIS_FRAME.contains(portalId)) return null;
        return TARGETS.get(portalId);
    }

    public static void destroyAll() {
        for (TextureTarget t : TARGETS.values()) {
            t.destroyBuffers();
        }
        TARGETS.clear();
        READY_THIS_FRAME.clear();
        consecutiveErrors = 0;
        loggedError = false;
    }
}
