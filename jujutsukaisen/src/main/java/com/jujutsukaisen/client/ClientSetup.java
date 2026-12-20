package com.jujutsukaisen.client;

import com.jujutsukaisen.JujutsuKaisenMod;
import com.jujutsukaisen.capability.JujutsuDataClient;
import com.jujutsukaisen.client.animation.ClientAnimationEvents;
import com.jujutsukaisen.client.animation.JujutsuPlayerAnimator;
import com.jujutsukaisen.client.camera.CameraEffectsManager;
import com.jujutsukaisen.client.camera.ClientCameraEvents;
import com.jujutsukaisen.client.domain.ClientDomainState;
import com.jujutsukaisen.client.domain.DomainAtmosphereRenderer;
import com.jujutsukaisen.client.hud.JujutsuHudOverlay;
import com.jujutsukaisen.client.input.ClientInputHandler;
import com.jujutsukaisen.client.input.ModKeyMappings;
import com.jujutsukaisen.client.render.CursedVfxRenderer;
import com.jujutsukaisen.client.render.MalevolentShrineRenderer;
import com.jujutsukaisen.client.render.TextureAssets;
import com.jujutsukaisen.client.render.VfxBurstManager;
import com.jujutsukaisen.registry.ModEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = JujutsuKaisenMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            TextureAssets.ensureInitialized();
            JujutsuPlayerAnimator.register();
            MinecraftForge.EVENT_BUS.register(ClientInputHandler.class);
            MinecraftForge.EVENT_BUS.register(ClientCameraEvents.class);
            MinecraftForge.EVENT_BUS.register(ClientAnimationEvents.class);
            MinecraftForge.EVENT_BUS.register(DomainAtmosphereRenderer.class);
            MinecraftForge.EVENT_BUS.addListener(ClientSetup::onLoggingOut);
        });
    }

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        ModKeyMappings.register(event);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.CURSED_VFX.get(), CursedVfxRenderer::new);
        event.registerEntityRenderer(ModEntities.MALEVOLENT_SHRINE.get(), MalevolentShrineRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("jujutsu_hud", JujutsuHudOverlay.INSTANCE);
    }

    private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        JujutsuDataClient.clear();
        CameraEffectsManager.clear();
        VfxBurstManager.clear();
        JujutsuPlayerAnimator.clearCache();
        ClientDomainState.clear();
    }

    private ClientSetup() {}
}
