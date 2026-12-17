package com.rigstudio.mixin.client;

import com.rigstudio.client.StudioCameraController;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    private boolean detached;

    @Shadow
    protected abstract void setRotation(float yRot, float xRot);

    @Shadow
    protected abstract void setPosition(double x, double y, double z);

    @Inject(
            method = "setup(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;ZZF)V",
            at = @At("TAIL")
    )
    private void rigstudio$applyStudioOrbit(
            BlockGetter level, Entity cameraEntity, boolean isDetached, boolean thirdPersonReverse,
            float partialTick, CallbackInfo ci
    ) {
        if (!StudioCameraController.isActive()) {
            return;
        }
        StudioCameraController.CameraPose pose = StudioCameraController.computePose(partialTick);
        if (pose == null) {
            return;
        }
        this.detached = true;
        this.setRotation(pose.yaw(), pose.pitch());
        this.setPosition(pose.x(), pose.y(), pose.z());
    }
}
