package com.realballistics.client;

import com.realballistics.RealBallistics;
import com.realballistics.client.hud.GunHudOverlay;
import com.realballistics.client.shader.RBShaderLoader;
import com.realballistics.registry.ModEntities;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class ClientSetup {
    private ClientSetup() {}

    public static void init(IEventBus modEventBus) {
        modEventBus.addListener(ClientSetup::onClientSetup);
        modEventBus.addListener(ClientSetup::onRegisterRenderers);
        modEventBus.addListener(KeyBindings::register);
        modEventBus.addListener(ClientSetup::onRegisterOverlays);

        MinecraftForge.EVENT_BUS.register(FirstPersonAnimator.class);
        MinecraftForge.EVENT_BUS.register(TracerRenderer.class);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(RBShaderLoader::init);
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.FALLING_STRUCTURE.get(), StructureEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.SETTLED_DEBRIS.get(), StructureEntityRenderer::new);
    }

    private static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll(RealBallistics.MOD_ID + "_hud", GunHudOverlay.INSTANCE);
    }
}
