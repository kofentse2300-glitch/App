package com.ninjagomod.client;

import com.ninjagomod.NinjagoMod;
import com.ninjagomod.client.particle.NinjagoElementParticle;
import com.ninjagomod.client.render.ElementalProjectileRenderer;
import com.ninjagomod.client.render.FourArmsLayer;
import com.ninjagomod.client.render.LegoNpcRenderer;
import com.ninjagomod.client.render.LordGarmadonRenderer;
import com.ninjagomod.client.render.SpinjitzuTornadoRenderer;
import com.ninjagomod.client.screen.NinjagoBookScreen;
import com.ninjagomod.network.C2SUseAbilityPacket;
import com.ninjagomod.network.ModNetwork;
import com.ninjagomod.registry.ModEntities;
import com.ninjagomod.registry.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class ClientModEvents {

    @Mod.EventBusSubscriber(modid = NinjagoMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ModBusClient {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(NinjagoPlayerAnimator::registerFactory);
        }

        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntities.SPINJITZU_TORNADO.get(), SpinjitzuTornadoRenderer::new);
            event.registerEntityRenderer(ModEntities.ELEMENTAL_PROJECTILE.get(), ElementalProjectileRenderer::new);
            event.registerEntityRenderer(ModEntities.LEGO_NPC.get(), LegoNpcRenderer::new);
            event.registerEntityRenderer(ModEntities.LORD_GARMADON.get(), LordGarmadonRenderer::new);
        }

        @SubscribeEvent
        public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
            for (String skin : event.getSkins()) {
                PlayerRenderer renderer = event.getPlayerRenderer(skin);
                if (renderer != null) {
                    renderer.addLayer(new FourArmsLayer(renderer));
                }
            }
        }

        @SubscribeEvent
        public static void onRegisterParticles(RegisterParticleProvidersEvent event) {
            event.registerSpriteSet(ModParticles.FIRE_SPIN.get(), NinjagoElementParticle.Provider::new);
            event.registerSpriteSet(ModParticles.LIGHTNING_ARC.get(), NinjagoElementParticle.Provider::new);
            event.registerSpriteSet(ModParticles.EARTH_SHARD.get(), NinjagoElementParticle.Provider::new);
            event.registerSpriteSet(ModParticles.ICE_CRYSTAL.get(), NinjagoElementParticle.Provider::new);
            event.registerSpriteSet(ModParticles.GOLDEN_ENERGY.get(), NinjagoElementParticle.Provider::new);
            event.registerSpriteSet(ModParticles.DARKNESS_RIFT.get(), NinjagoElementParticle.Provider::new);
        }

        @SubscribeEvent
        public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
            event.register(NinjagoKeybindings.ABILITY_R);
            event.register(NinjagoKeybindings.ABILITY_Z);
            event.register(NinjagoKeybindings.ABILITY_G);
            event.register(NinjagoKeybindings.SPINJITZU_C);
            event.register(NinjagoKeybindings.OPEN_BOOK_K);
        }

        @SubscribeEvent
        public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("ninjago_hud", NinjagoHudOverlay.OVERLAY);
        }
    }

    @Mod.EventBusSubscriber(modid = NinjagoMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static class ForgeBusClient {
        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || mc.player == null) return;

            NinjagoPlayerAnimator.tick(mc.level);
            CutsceneManager.tick();

            if (mc.screen != null) return;

            if (NinjagoKeybindings.ABILITY_R.consumeClick()) {
                ModNetwork.CHANNEL.sendToServer(new C2SUseAbilityPacket(C2SUseAbilityPacket.Slot.ABILITY_R));
            }
            if (NinjagoKeybindings.ABILITY_Z.consumeClick()) {
                ModNetwork.CHANNEL.sendToServer(new C2SUseAbilityPacket(C2SUseAbilityPacket.Slot.ABILITY_Z));
            }
            if (NinjagoKeybindings.ABILITY_G.consumeClick()) {
                ModNetwork.CHANNEL.sendToServer(new C2SUseAbilityPacket(C2SUseAbilityPacket.Slot.ABILITY_G));
            }
            if (NinjagoKeybindings.SPINJITZU_C.consumeClick()) {
                ModNetwork.CHANNEL.sendToServer(new C2SUseAbilityPacket(C2SUseAbilityPacket.Slot.SPINJITZU_C));
            }
            if (NinjagoKeybindings.OPEN_BOOK_K.consumeClick()) {
                mc.setScreen(new NinjagoBookScreen());
            }
        }

        @SubscribeEvent
        public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
            CutsceneManager.onCameraAngles(event);
        }
    }

    private ClientModEvents() {}
}
