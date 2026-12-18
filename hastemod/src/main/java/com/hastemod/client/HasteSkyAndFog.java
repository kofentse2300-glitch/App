package com.hastemod.client;

import com.hastemod.HasteMod;
import com.hastemod.core.HasteRunState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = HasteMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class HasteSkyAndFog {

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        HasteRunState state = HasteClientController.STATE;
        if (!state.active) return;
        int horizon = state.biome.skyHorizon;
        event.setRed(((horizon >> 16) & 0xFF) / 255.0f);
        event.setGreen(((horizon >> 8) & 0xFF) / 255.0f);
        event.setBlue((horizon & 0xFF) / 255.0f);
    }
}
