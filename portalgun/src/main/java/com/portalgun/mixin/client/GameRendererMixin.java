package com.portalgun.mixin.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.portalgun.client.PortalCameraRenderer;
import com.portalgun.client.PortalRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Captures crystal-clear off-screen views of all visible linked portals into
 * dedicated framebuffers right before the main world render pass begins.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Shadow @Final Minecraft minecraft;
    @Shadow @Final private Camera mainCamera;

    @Inject(
        method = "renderLevel",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/vertex/PoseStack;FJZLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;Lorg/joml/Matrix4f;)V"
        )
    )
    private void portalgun$renderPortalViews(float partialTick, long finishNanoTime,
                                             PoseStack poseStack, CallbackInfo ci) {
        if (PortalRenderContext.isRenderingPortal()) {
            return;
        }
        Matrix4f mainProj = new Matrix4f(RenderSystem.getProjectionMatrix());
        PortalCameraRenderer.renderVisiblePortals(
            this.minecraft,
            (GameRenderer) (Object) this,
            this.mainCamera,
            new Matrix4f(poseStack.last().pose()),
            mainProj,
            partialTick,
            finishNanoTime
        );
    }
}
