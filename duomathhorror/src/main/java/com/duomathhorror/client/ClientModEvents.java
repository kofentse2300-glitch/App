package com.duomathhorror.client;

import com.duomathhorror.client.gui.DuolingoHorrorHudOverlay;
import com.duomathhorror.client.model.DuolingoBirdModel;
import com.duomathhorror.client.renderer.DuolingoBirdRenderer;
import com.duomathhorror.registry.ModEntities;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.IEventBus;

public class ClientModEvents {
    public static void register(IEventBus modBus) {
        modBus.addListener(ClientModEvents::registerLayers);
        modBus.addListener(ClientModEvents::registerRenderers);
        modBus.addListener(ClientModEvents::registerOverlays);
    }

    private static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(DuolingoBirdModel.LAYER_LOCATION, DuolingoBirdModel::createBodyLayer);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.DUOLINGO_BIRD.get(), DuolingoBirdRenderer::new);
    }

    private static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("duolingo_horror_hud", DuolingoHorrorHudOverlay.HUD_OVERLAY);
    }
}
