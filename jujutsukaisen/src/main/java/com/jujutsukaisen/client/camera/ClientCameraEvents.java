package com.jujutsukaisen.client.camera;

import com.jujutsukaisen.client.render.ProceduralVfxRenderer;
import com.jujutsukaisen.client.render.VfxBurstManager;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class ClientCameraEvents {

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        CameraEffectsManager.tick();
        if (!CameraEffectsManager.isHitStopActive()) {
            VfxBurstManager.tick();
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        CameraEffectsManager.applyCameraAngles(event);
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        CameraEffectsManager.applyFov(event);
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            ProceduralVfxRenderer.renderAll(event.getPoseStack(), event.getPartialTick());
        }
    }

    private ClientCameraEvents() {}
}
