package com.deepwake.client;

import com.deepwake.DeepwakeMod;
import com.deepwake.client.anim.DeepwakePlayerAnimations;
import com.deepwake.client.gui.DeepwakeHudOverlays;
import com.deepwake.client.render.CustomShipRenderer;
import com.deepwake.client.render.DeepseaBobberRenderer;
import com.deepwake.client.render.GeoEntitySimpleRenderer;
import com.deepwake.client.render.HarpoonRenderer;
import com.deepwake.client.render.ShipSelectionRenderer;
import com.deepwake.client.render.TranqDartRenderer;
import com.deepwake.client.shader.DeepwakeShaderLoader;
import com.deepwake.client.shader.OceanSurfaceRenderer;
import com.deepwake.entity.CustomShipEntity;
import com.deepwake.item.TranqSniperItem;
import com.deepwake.network.ModNetwork;
import com.deepwake.network.ReelPulsePacket;
import com.deepwake.network.ShipControlPacket;
import com.deepwake.registry.ModEntities;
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

@Mod.EventBusSubscriber(modid = DeepwakeMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class DeepwakeClient {
    private DeepwakeClient() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(DeepwakePlayerAnimations::register);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.CUSTOM_SHIP.get(), CustomShipRenderer::new);
        event.registerEntityRenderer(ModEntities.KRAKEN_TENTACLE.get(), ctx -> new GeoEntitySimpleRenderer<>(ctx, "kraken_tentacle"));
        event.registerEntityRenderer(ModEntities.MEGALODON.get(), ctx -> new GeoEntitySimpleRenderer<>(ctx, "megalodon"));
        event.registerEntityRenderer(ModEntities.GIANT_PIRANHA.get(), ctx -> new GeoEntitySimpleRenderer<>(ctx, "giant_piranha"));
        event.registerEntityRenderer(ModEntities.ABYSSAL_MANTA.get(), ctx -> new GeoEntitySimpleRenderer<>(ctx, "abyssal_manta"));
        event.registerEntityRenderer(ModEntities.DEEPSEA_BOBBER.get(), DeepseaBobberRenderer::new);
        event.registerEntityRenderer(ModEntities.TRANQ_DART.get(), TranqDartRenderer::new);
        event.registerEntityRenderer(ModEntities.HARPOON.get(), HarpoonRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterKeybinds(RegisterKeyMappingsEvent event) {
        event.register(DeepwakeKeybinds.REEL_FISH);
    }

    @SubscribeEvent
    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("deepwake_hud", DeepwakeHudOverlays.OCEAN_HUD);
    }

    @SubscribeEvent
    public static void onRegisterShaders(RegisterShadersEvent event) {
        DeepwakeShaderLoader.onRegisterShaders(event);
    }

    @Mod.EventBusSubscriber(modid = DeepwakeMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class ForgeEvents {
        private ForgeEvents() {}

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.screen != null) return;

            // Spam [R] fishing reel input
            while (DeepwakeKeybinds.REEL_FISH.consumeClick()) {
                if (ClientFishingState.get().active()) {
                    ModNetwork.sendToServer(new ReelPulsePacket());
                }
            }

            // Ship helm WASD input streaming
            if (mc.player.getVehicle() instanceof CustomShipEntity) {
                float throttle = 0f;
                float steer = 0f;
                if (mc.options.keyUp.isDown()) throttle += 1f;
                if (mc.options.keyDown.isDown()) throttle -= 1f;
                if (mc.options.keyLeft.isDown()) steer -= 1f;
                if (mc.options.keyRight.isDown()) steer += 1f;
                ModNetwork.sendToServer(new ShipControlPacket(throttle, steer));
            }
        }

        @SubscribeEvent
        public static void onRenderLevel(RenderLevelStageEvent event) {
            OceanSurfaceRenderer.render(event);
            ShipSelectionRenderer.render(event);
        }

        @SubscribeEvent
        public static void onComputeFov(ComputeFovModifierEvent event) {
            if (event.getPlayer().isUsingItem() && event.getPlayer().getUseItem().getItem() instanceof TranqSniperItem) {
                event.setNewFovModifier(0.28f);
            }
        }
    }
}
