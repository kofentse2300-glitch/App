package com.abyssalvoyage.client;

import com.abyssalvoyage.AbyssalVoyageMod;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

/** Overworld sky with a bright blue moonlight floor, so nights at sea stay readable. */
@Mod.EventBusSubscriber(modid = AbyssalVoyageMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MoonlitSea extends DimensionSpecialEffects.OverworldEffects {
    @SubscribeEvent
    public static void register(RegisterDimensionSpecialEffectsEvent event) {
        event.register(new ResourceLocation("overworld"), new MoonlitSea());
    }

    @Override
    public void adjustLightmapColors(ClientLevel level, float partialTicks, float skyDarken, float blockFlicker,
                                     float skyLight, int pixelX, int pixelY, Vector3f colors) {
        // only where the open sky reaches, so caves and the deep stay dark
        float open = Math.max(0, pixelY - 7) / 8f;
        colors.set(Math.max(colors.x(), 0.30f * open), Math.max(colors.y(), 0.36f * open), Math.max(colors.z(), 0.52f * open));
    }
}
