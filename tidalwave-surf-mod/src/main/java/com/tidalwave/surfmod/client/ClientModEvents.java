package com.tidalwave.surfmod.client;

import com.tidalwave.surfmod.TidalWaveMod;
import com.tidalwave.surfmod.entity.AbstractSurfboardEntity;
import com.tidalwave.surfmod.network.ModNetwork;
import com.tidalwave.surfmod.network.SurfInputPacket;
import com.tidalwave.surfmod.registry.ModEntities;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class ClientModEvents {

    @Mod.EventBusSubscriber(modid = TidalWaveMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ModBusClient {

        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(SurfPlayerAnimator::registerFactory);
        }

        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntities.SURFBOARD.get(), SurfboardGeoRenderer::new);
            event.registerEntityRenderer(ModEntities.BIZARRE_SURFBOARD.get(), SurfboardGeoRenderer::new);
        }

        @SubscribeEvent
        public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
            event.register(SurfKeybindings.TRICK_KEY);
            event.register(SurfKeybindings.BARREL_TUCK_KEY);
            event.register(SurfKeybindings.PUMP_KEY);
        }

        @SubscribeEvent
        public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("surf_hud", SurfHudOverlay.OVERLAY);
        }
    }

    @Mod.EventBusSubscriber(modid = TidalWaveMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static class ForgeBusClient {

        private static boolean trickToggle = false;

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || mc.player == null) return;

            SurfPlayerAnimator.clearDismounted(mc.level);

            if (mc.player.getVehicle() instanceof AbstractSurfboardEntity) {
                if (mc.screen != null) {
                    // keep the board from carrying on with the last held keys while a menu is open
                    ModNetwork.CHANNEL.sendToServer(new SurfInputPacket(0.0f, 0.0f, false, false, 0));
                    return;
                }
                float forward = 0.0f;
                if (mc.options.keyUp.isDown()) forward += 1.0f;
                if (mc.options.keyDown.isDown()) forward -= 1.0f;

                float steer = 0.0f;
                if (mc.options.keyLeft.isDown()) steer -= 1.0f;
                if (mc.options.keyRight.isDown()) steer += 1.0f;

                boolean pump = SurfKeybindings.PUMP_KEY.isDown();
                // Shift is vanilla's dismount key, so tucking is only on the Barrel key (C by default)
                boolean barrelTuck = SurfKeybindings.BARREL_TUCK_KEY.isDown();

                int trickReq = 0;
                if (SurfKeybindings.TRICK_KEY.consumeClick()) {
                    trickToggle = !trickToggle;
                    trickReq = trickToggle ? 1 : 2;
                }

                ModNetwork.CHANNEL.sendToServer(new SurfInputPacket(forward, steer, pump, barrelTuck, trickReq));
            }
        }

        @SubscribeEvent
        public static void onRenderLevelStage(RenderLevelStageEvent event) {
            WaveSurfaceRenderer.renderOceanWaves(event);
            BizarreBlockWaveRenderer.renderBlockWaves(event);
        }
    }

    private ClientModEvents() {}
}
