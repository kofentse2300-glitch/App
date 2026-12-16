package com.spatialmod.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.spatialmod.ModEntities;
import com.spatialmod.SpatialMod;
import com.spatialmod.ability.Ability;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = SpatialMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {
    public static final String CATEGORY = "key.categories.spatialmanipulation";
    public static final KeyMapping KEY_RIFT = key("rift", GLFW.GLFW_KEY_R);
    public static final KeyMapping KEY_SINGULARITY = key("singularity", GLFW.GLFW_KEY_Z);
    public static final KeyMapping KEY_PRISON = key("prison", GLFW.GLFW_KEY_G);
    public static final KeyMapping KEY_SHATTER = key("shatter", GLFW.GLFW_KEY_C);

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.spatialmanipulation." + name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, code, CATEGORY);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent e) {
        e.enqueueWork(ClientAnims::armPose);
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent e) {
        e.register(KEY_RIFT);
        e.register(KEY_SINGULARITY);
        e.register(KEY_PRISON);
        e.register(KEY_SHATTER);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModEntities.CHUNK.get(), SeveredChunkRenderer::new);
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent e) {
        e.registerAboveAll("spatial_hud", (gui, g, pt, w, h) -> SpatialHud.render(g, w, h));
    }
}
