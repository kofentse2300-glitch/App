package com.abyssalvoyage.client;

import com.abyssalvoyage.AbyssalVoyageMod;
import com.abyssalvoyage.client.anim.AbyssalVoyagePlayerAnimations;
import com.abyssalvoyage.client.gui.AbyssalVoyageHudOverlays;
import com.abyssalvoyage.client.render.CustomShipRenderer;
import com.abyssalvoyage.client.render.DeepseaBobberRenderer;
import com.abyssalvoyage.client.render.GeoEntitySimpleRenderer;
import com.abyssalvoyage.client.render.HarpoonRenderer;
import com.abyssalvoyage.client.render.ShipSelectionRenderer;
import com.abyssalvoyage.client.render.TranqDartRenderer;
import com.abyssalvoyage.client.shader.AbyssalVoyageShaderLoader;
import com.abyssalvoyage.client.shader.OceanSurfaceRenderer;
import com.abyssalvoyage.entity.CustomShipEntity;
import com.abyssalvoyage.item.TranqSniperItem;
import com.abyssalvoyage.network.ModNetwork;
import com.abyssalvoyage.network.ReelPulsePacket;
import com.abyssalvoyage.network.ShipControlPacket;
import com.abyssalvoyage.registry.ModEntities;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = AbyssalVoyageMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AbyssalVoyageClient {
    private AbyssalVoyageClient() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(AbyssalVoyagePlayerAnimations::register);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.CUSTOM_SHIP.get(), CustomShipRenderer::new);
        event.registerEntityRenderer(ModEntities.KRAKEN_TENTACLE.get(), ctx -> new GeoEntitySimpleRenderer<>(ctx, "kraken_tentacle"));
        event.registerEntityRenderer(ModEntities.KRAKEN.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.MEGALODON.get(), ctx -> new GeoEntitySimpleRenderer<>(ctx, "megalodon"));
        event.registerEntityRenderer(ModEntities.GIANT_PIRANHA.get(), ctx -> new GeoEntitySimpleRenderer<>(ctx, "giant_piranha"));
        event.registerEntityRenderer(ModEntities.ABYSSAL_MANTA.get(), ctx -> new GeoEntitySimpleRenderer<>(ctx, "abyssal_manta"));
        event.registerEntityRenderer(ModEntities.DEEPSEA_BOBBER.get(), DeepseaBobberRenderer::new);
        event.registerEntityRenderer(ModEntities.TRANQ_DART.get(), TranqDartRenderer::new);
        event.registerEntityRenderer(ModEntities.HARPOON.get(), HarpoonRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterKeybinds(RegisterKeyMappingsEvent event) {
        event.register(AbyssalVoyageKeybinds.REEL_FISH);
        event.register(AbyssalVoyageKeybinds.TETHER);
    }

    @SubscribeEvent
    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("abyssalvoyage_hud", AbyssalVoyageHudOverlays.OCEAN_HUD);
    }

    @SubscribeEvent
    public static void onRegisterShaders(RegisterShadersEvent event) {
        AbyssalVoyageShaderLoader.onRegisterShaders(event);
    }

    @Mod.EventBusSubscriber(modid = AbyssalVoyageMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class ForgeEvents {
        private ForgeEvents() {}

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.screen != null) return;

            // Spam [R] fishing reel input
            while (AbyssalVoyageKeybinds.REEL_FISH.consumeClick()) {
                if (ClientFishingState.get().active()) {
                    ModNetwork.sendToServer(new ReelPulsePacket());
                }
            }

            if (AbyssalVoyageKeybinds.TETHER.isDown()) ModNetwork.sendToServer(new com.abyssalvoyage.network.TetherPullPacket());

            // the diving suit pushes off the water when swimming forward
            if (mc.player.isInWater() && mc.options.keyUp.isDown() && !mc.player.isPassenger()
                    && mc.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(com.abyssalvoyage.registry.ModItems.DIVING_SUIT.get())) {
                mc.player.setDeltaMovement(mc.player.getDeltaMovement().add(mc.player.getLookAngle().scale(0.055)));
                mc.level.addParticle(net.minecraft.core.particles.ParticleTypes.BUBBLE, mc.player.getX(), mc.player.getY() + 0.4, mc.player.getZ(), 0, 0.05, 0);
            }

            // Ship helm WASD input streaming
            if (mc.player.getVehicle() instanceof CustomShipEntity) {
                float throttle = 0f;
                float steer = 0f;
                if (mc.options.keyUp.isDown()) throttle += 1f;
                if (mc.options.keyDown.isDown()) throttle -= 1f;
                if (mc.options.keyLeft.isDown()) steer -= 1f;
                if (mc.options.keyRight.isDown()) steer += 1f;
                float dive = 0f;
                if (mc.options.keyJump.isDown()) dive += 1f;
                if (mc.options.keySprint.isDown()) dive -= 1f;
                ModNetwork.sendToServer(new ShipControlPacket(throttle, steer, dive));
            }
        }

        @SubscribeEvent
        public static void onRenderLevel(RenderLevelStageEvent event) {
            com.abyssalvoyage.client.render.CustomShipRenderer.renderStage(event);
            OceanSurfaceRenderer.render(event);
            ShipSelectionRenderer.render(event);
        }

        @SubscribeEvent
        public static void onLoggingOut(net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) {
            com.abyssalvoyage.client.render.CustomShipRenderer.clear();
            OceanSurfaceRenderer.release();
        }

        @SubscribeEvent
        public static void onComputeFov(ComputeFovModifierEvent event) {
            if (event.getPlayer().isUsingItem() && event.getPlayer().getUseItem().getItem() instanceof TranqSniperItem) {
                event.setNewFovModifier(0.28f);
            }
        }
    }
}
