package com.portalgun.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.portalgun.PortalGunMod;
import com.portalgun.client.PortalRenderContext;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Makes off-screen portal rendering synchronous, flicker-free, and fast:
 * 1. During setupRender in a portal pass, leaves Minecraft's async BFS chunk-graph
 *    and ViewArea completely untouched (zero flicker in the main world!) and instead
 *    synchronously populates renderChunksInFrustum from ViewArea sections that pass
 *    both the virtual frustum and the exit-portal half-space test, sorted front-to-back.
 * 2. Restores the exact main renderChunksInFrustum & cullingFrustum immediately on return.
 * 3. Uses the un-obliqued projection matrix for frustum culling, sky, and clouds.
 * 4. Temporarily pauses the Fabulous transparency chain & compileChunks budget drain.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @Shadow @Nullable private PostChain transparencyChain;
    @Shadow @Nullable private ViewArea viewArea;
    @Shadow @Final private ObjectArrayList<Object> renderChunksInFrustum;
    @Shadow private Frustum cullingFrustum;

    @Unique @Nullable private PostChain portalgun$savedTransparencyChain;
    @Unique @Nullable private Frustum portalgun$savedFrustum;
    @Unique private final ObjectArrayList<Object> portalgun$savedChunks = new ObjectArrayList<>();
    @Unique private final List<ChunkRenderDispatcher.RenderChunk> portalgun$visibleScratch = new ArrayList<>(512);
    @Unique private final Map<ChunkRenderDispatcher.RenderChunk, Object> portalgun$infoCache = new WeakHashMap<>();
    @Unique private boolean portalgun$didSwapState;
    @Unique private static boolean portalgun$ctorResolved = false;
    @Unique @Nullable private static Constructor<?> portalgun$renderChunkInfoCtor = null;

    @Unique
    private static void portalgun$resolveCtor() {
        if (portalgun$ctorResolved) return;
        portalgun$ctorResolved = true;
        try {
            Class<?> cls = Class.forName("net.minecraft.client.renderer.LevelRenderer$RenderChunkInfo");
            Constructor<?> c = cls.getDeclaredConstructor(
                ChunkRenderDispatcher.RenderChunk.class, Direction.class, int.class
            );
            c.setAccessible(true);
            portalgun$renderChunkInfoCtor = c;
        } catch (Throwable t) {
            PortalGunMod.LOGGER.warn("Could not access LevelRenderer$RenderChunkInfo constructor; falling back to vanilla setupRender", t);
        }
    }

    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void portalgun$beforeRenderLevel(PoseStack poseStack, float partialTick, long finishNanoTime,
                                             boolean renderBlockOutline, Camera camera,
                                             GameRenderer gameRenderer, LightTexture lightTexture,
                                             Matrix4f projectionMatrix, CallbackInfo ci) {
        if (!PortalRenderContext.isRenderingPortal()) {
            return;
        }
        this.portalgun$savedTransparencyChain = this.transparencyChain;
        this.transparencyChain = null;
        this.portalgun$savedFrustum = this.cullingFrustum;
        this.portalgun$savedChunks.clear();
        this.portalgun$savedChunks.addAll(this.renderChunksInFrustum);
        this.portalgun$didSwapState = true;
    }

    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void portalgun$afterRenderLevel(PoseStack poseStack, float partialTick, long finishNanoTime,
                                            boolean renderBlockOutline, Camera camera,
                                            GameRenderer gameRenderer, LightTexture lightTexture,
                                            Matrix4f projectionMatrix, CallbackInfo ci) {
        if (this.portalgun$didSwapState) {
            this.transparencyChain = this.portalgun$savedTransparencyChain;
            this.portalgun$savedTransparencyChain = null;
            this.cullingFrustum = this.portalgun$savedFrustum;
            this.portalgun$savedFrustum = null;
            this.renderChunksInFrustum.clear();
            this.renderChunksInFrustum.addAll(this.portalgun$savedChunks);
            this.portalgun$savedChunks.clear();
            this.portalgun$didSwapState = false;
        }
    }

    @Inject(method = "setupRender", at = @At("HEAD"), cancellable = true)
    private void portalgun$syncPortalChunkList(Camera camera, Frustum frustum,
                                               boolean hasCapturedFrustum, boolean isSpectator,
                                               CallbackInfo ci) {
        if (!PortalRenderContext.isRenderingPortal()) {
            return;
        }
        portalgun$resolveCtor();
        if (portalgun$renderChunkInfoCtor == null || this.viewArea == null || this.viewArea.chunks == null) {
            return;
        }

        Vec3 camPos = camera.getPosition();
        double cx = camPos.x, cy = camPos.y, cz = camPos.z;
        this.portalgun$visibleScratch.clear();

        for (ChunkRenderDispatcher.RenderChunk chunk : this.viewArea.chunks) {
            if (chunk == null) continue;
            ChunkRenderDispatcher.CompiledChunk compiled = chunk.getCompiledChunk();
            if (compiled.hasNoRenderableLayers() && compiled.getRenderableBlockEntities().isEmpty()) {
                continue;
            }
            AABB bb = chunk.getBoundingBox();
            if (PortalRenderContext.isBoxBehindExitPlane(bb.minX, bb.minY, bb.minZ, bb.maxX, bb.maxY, bb.maxZ)) {
                continue;
            }
            if (frustum.isVisible(bb)) {
                this.portalgun$visibleScratch.add(chunk);
            }
        }

        // Sort front-to-back (solid/cutout reject overdraw; translucent iterates in reverse)
        this.portalgun$visibleScratch.sort((a, b) -> {
            double da = portalgun$distSqCenter(a.getOrigin(), cx, cy, cz);
            double db = portalgun$distSqCenter(b.getOrigin(), cx, cy, cz);
            return Double.compare(da, db);
        });

        this.renderChunksInFrustum.clear();
        for (ChunkRenderDispatcher.RenderChunk chunk : this.portalgun$visibleScratch) {
            Object info = this.portalgun$infoCache.get(chunk);
            if (info == null) {
                try {
                    info = portalgun$renderChunkInfoCtor.newInstance(chunk, null, 0);
                    this.portalgun$infoCache.put(chunk, info);
                } catch (Throwable t) {
                    portalgun$renderChunkInfoCtor = null;
                    return;
                }
            }
            this.renderChunksInFrustum.add(info);
        }
        ci.cancel();
    }

    @Unique
    private static double portalgun$distSqCenter(BlockPos p, double x, double y, double z) {
        double dx = (p.getX() + 8.0) - x;
        double dy = (p.getY() + 8.0) - y;
        double dz = (p.getZ() + 8.0) - z;
        return dx * dx + dy * dy + dz * dz;
    }

    @Inject(method = "compileChunks", at = @At("HEAD"), cancellable = true)
    private void portalgun$skipCompileInPortalPass(Camera camera, CallbackInfo ci) {
        if (PortalRenderContext.isRenderingPortal()) {
            ci.cancel();
        }
    }

    @ModifyVariable(method = "prepareCullFrustum", at = @At("HEAD"), argsOnly = true)
    private Matrix4f portalgun$unobliqueFrustum(Matrix4f projectionMatrix) {
        if (PortalRenderContext.isRenderingPortal() && PortalRenderContext.getUnobliquedProjection() != null) {
            return PortalRenderContext.getUnobliquedProjection();
        }
        return projectionMatrix;
    }

    @ModifyVariable(method = "renderSky", at = @At("HEAD"), argsOnly = true)
    private Matrix4f portalgun$unobliqueSky(Matrix4f projectionMatrix) {
        if (PortalRenderContext.isRenderingPortal() && PortalRenderContext.getUnobliquedProjection() != null) {
            return PortalRenderContext.getUnobliquedProjection();
        }
        return projectionMatrix;
    }

    @ModifyVariable(method = "renderClouds", at = @At("HEAD"), argsOnly = true)
    private Matrix4f portalgun$unobliqueClouds(Matrix4f projectionMatrix) {
        if (PortalRenderContext.isRenderingPortal() && PortalRenderContext.getUnobliquedProjection() != null) {
            return PortalRenderContext.getUnobliquedProjection();
        }
        return projectionMatrix;
    }
}
