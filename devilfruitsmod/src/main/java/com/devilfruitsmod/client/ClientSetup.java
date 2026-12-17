package com.devilfruitsmod.client;

import com.devilfruitsmod.DevilFruitsMod;
import com.devilfruitsmod.client.hud.DevilFruitHud;
import com.devilfruitsmod.client.render.LuffyFormRenderLayer;
import com.devilfruitsmod.item.StrawHatItem;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = DevilFruitsMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientSetup {
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            NikaPlayerAnimator.register();
            StrawHatItem.isHatHoldingClient = ClientState::isHatHolding;
        });
    }

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(ModKeyMappings.TRANSFORM);
        event.register(ModKeyMappings.ABILITY_R);
        event.register(ModKeyMappings.ABILITY_G);
        event.register(ModKeyMappings.ABILITY_Z);
        event.register(ModKeyMappings.ABILITY_C);
        event.register(ModKeyMappings.ABILITY_X);
        event.register(ModKeyMappings.ABILITY_V);
    }

    @SubscribeEvent
    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("devil_fruit_hud", DevilFruitHud.HUD_OVERLAY);
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : new String[]{"default", "slim"}) {
            LivingEntityRenderer<?, ?> renderer = event.getSkin(skin);
            if (renderer instanceof PlayerRenderer pr) {
                pr.addLayer(new LuffyFormRenderLayer(pr));
            }
        }
    }

    private ClientSetup() {}
}
