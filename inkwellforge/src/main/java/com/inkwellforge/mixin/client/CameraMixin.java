package com.inkwellforge.mixin.client;

import com.inkwellforge.client.hud.InkwellClientState;
import com.inkwellforge.core.ParallaxMath;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forces a locked 2D side-scrolling Cuphead camera perspective whenever the player
 * is inside the Inkwell Forge boss arena, overriding both 1st-person and 3rd-person.
 */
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
    private void inkwellforge$forceSideView(
            BlockGetter level, Entity cameraEntity, boolean isDetached, boolean thirdPersonReverse,
            float partialTick, CallbackInfo ci
    ) {
        if (!InkwellClientState.inArena || cameraEntity == null) {
            return;
        }
        int centerX = InkwellClientState.activeBoss.getArenaOffsetX();
        double playerX = Mth.lerp(partialTick, cameraEntity.xo, cameraEntity.getX());
        double playerY = Mth.lerp(partialTick, cameraEntity.yo, cameraEntity.getY());

        // Frame the whole 2D stage clearly with gentle horizontal follow clamped inside the arena
        double camX = Mth.clamp(Mth.lerp(0.55, centerX, playerX), centerX - 4.5, centerX + 4.5);
        double camY = Mth.clamp(playerY + 3.2, 83.8, 87.5);
        double camZ = 18.0; // Stage rail is at z = 0.5

        if (InkwellClientState.shakeTicks > 0) {
            float mag = ParallaxMath.computeShakeAmount(InkwellClientState.shakeTicks, 14, 0.32f);
            camX += Math.sin(InkwellClientState.stageTime * 68.0f) * mag;
            camY += Math.cos(InkwellClientState.stageTime * 57.0f) * mag;
        }

        // Detached = true guarantees the player model always renders in full 3D rubber-hose view!
        this.detached = true;
        // Yaw 180 faces North (-Z), keeping West (-X, Player) on LEFT and East (+X, Boss) on RIGHT!
        this.setRotation(180.0f, 3.0f);
        this.setPosition(camX, camY, camZ);
    }
}
