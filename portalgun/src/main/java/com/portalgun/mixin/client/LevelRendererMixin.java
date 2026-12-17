package com.portalgun.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.portalgun.client.PortalRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.PostChain;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Ensures the off-screen portal camera pass:
 * 1. Uses the un-obliqued projection matrix for frustum culling, sky, and clouds
 *    (so chunks and the sky/sun/moon are never clipped by the oblique near plane).
 * 2. Temporarily pauses the Fabulous transparency chain so all rendering writes
 *    directly into the bound portal framebuffer without corrupting the main frame.
 * 3. Forces a clean chunk visibility refresh on the next main pass.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @Shadow @Nullable private PostChain transparencyChain;
    @Shadow private double lastCameraX;
    @Shadow private double lastCameraY;
    @Shadow private double lastCameraZ;
    @Shadow private double lastCameraRotX;
    @Shadow private double lastCameraRotY;

    @Shadow public abstract void needsUpdate();

    @Unique @Nullable private PostChain portalgun$savedTransparencyChain;
    @Unique private boolean portalgun$didSwapChain;
    @Unique private double portalgun$savedCamX, portalgun$savedCamY, portalgun$savedCamZ;
    @Unique private double portalgun$savedRotX, portalgun$savedRotY;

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
        this.portalgun$didSwapChain = true;
        this.portalgun$savedCamX = this.lastCameraX;
        this.portalgun$savedCamY = this.lastCameraY;
        this.portalgun$savedCamZ = this.lastCameraZ;
        this.portalgun$savedRotX = this.lastCameraRotX;
        this.portalgun$savedRotY = this.lastCameraRotY;
        // Force fresh chunk visibility computation for the virtual portal camera position
        this.lastCameraX = Double.MIN_VALUE;
        this.needsUpdate();
    }

    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void portalgun$afterRenderLevel(PoseStack poseStack, float partialTick, long finishNanoTime,
                                            boolean renderBlockOutline, Camera camera,
                                            GameRenderer gameRenderer, LightTexture lightTexture,
                                            Matrix4f projectionMatrix, CallbackInfo ci) {
        if (this.portalgun$didSwapChain) {
            this.transparencyChain = this.portalgun$savedTransparencyChain;
            this.portalgun$savedTransparencyChain = null;
            this.portalgun$didSwapChain = false;
            // Restore & mark dirty so the subsequent main render pass rebuilds for the player's camera
            this.lastCameraX = Double.MIN_VALUE;
            this.lastCameraY = this.portalgun$savedCamY;
            this.lastCameraZ = this.portalgun$savedCamZ;
            this.lastCameraRotX = this.portalgun$savedRotX;
            this.lastCameraRotY = this.portalgun$savedRotY;
            this.needsUpdate();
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
