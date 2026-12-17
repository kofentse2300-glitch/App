package com.miraculousmod.client;

import com.miraculousmod.MiraculousMod;
import com.miraculousmod.client.hud.MiraculousHudOverlay;
import com.miraculousmod.client.render.SentimonsterRenderer;
import com.miraculousmod.client.render.SimpleProjectileRenderers;
import com.miraculousmod.registry.ModEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = MiraculousMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(MiraculousPlayerAnimator::register);
    }

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(ModKeyMappings.TRANSFORM);
        event.register(ModKeyMappings.ABILITY_R);
        event.register(ModKeyMappings.ABILITY_Z);
        event.register(ModKeyMappings.ABILITY_G);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.SENTIMONSTER.get(), SentimonsterRenderer::new);
        event.registerEntityRenderer(ModEntities.THROWN_SHIELD.get(), SimpleProjectileRenderers.ShieldRenderer::new);
        event.registerEntityRenderer(ModEntities.AKUMA.get(), SimpleProjectileRenderers.AkumaRenderer::new);
        event.registerEntityRenderer(ModEntities.FEATHER_PROJECTILE.get(), SimpleProjectileRenderers.FeatherRenderer::new);
        event.registerEntityRenderer(ModEntities.MIRAGE_DECOY.get(), SimpleProjectileRenderers.DecoyRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "miraculous_hud", MiraculousHudOverlay.INSTANCE);
    }
}
