package com.thirdarm.client;

import com.thirdarm.ThirdArmMod;
import com.thirdarm.network.NetworkHandler;
import com.thirdarm.network.StopPettingPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

public final class ClientEvents {
    private ClientEvents() {}

    @Mod.EventBusSubscriber(modid = ThirdArmMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class ModBusEvents {
        @SubscribeEvent
        public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
            event.register(ModKeyBindings.STOP_PETTING);
        }

        @SubscribeEvent
        public static void onRegisterLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
            event.registerLayerDefinition(ThirdArmModel.LAYER_LOCATION, ThirdArmModel::createBodyLayer);
        }

        @SubscribeEvent
        public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
            ThirdArmFirstPersonRenderer.init(event.getEntityModels());
            for (String skinName : event.getSkins()) {
                PlayerRenderer renderer = event.getSkin(skinName);
                if (renderer != null) {
                    renderer.addLayer(new ThirdArmLayer(renderer, event.getEntityModels()));
                }
            }
        }
    }

    @Mod.EventBusSubscriber(modid = ThirdArmMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class ForgeBusEvents {
        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) {
                return;
            }
            while (ModKeyBindings.STOP_PETTING.consumeClick()) {
                if (mc.screen == null && ClientPettingState.isPetting(mc.player.getId())) {
                    NetworkHandler.CHANNEL.sendToServer(new StopPettingPacket());
                }
            }
        }

        @SubscribeEvent
        public static void onRenderHand(RenderHandEvent event) {
            if (event.getHand() == InteractionHand.MAIN_HAND) {
                ThirdArmFirstPersonRenderer.render(
                        event.getPoseStack(),
                        event.getMultiBufferSource(),
                        event.getPackedLight(),
                        event.getPartialTick()
                );
            } else if (event.getHand() == InteractionHand.OFF_HAND && event.getItemStack().isEmpty()) {
                boolean rendered = ThirdArmFirstPersonRenderer.renderEmptyOffHand(
                        event.getPoseStack(),
                        event.getMultiBufferSource(),
                        event.getPackedLight(),
                        event.getEquipProgress(),
                        event.getSwingProgress()
                );
                if (rendered) {
                    event.setCanceled(true);
                }
            }
        }

        @SubscribeEvent
        public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
            ClientPettingState.clear();
        }
    }
}
