package com.tacticalarmory.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.tacticalarmory.TacticalArmoryMod;
import com.tacticalarmory.client.anim.TacticalPlayerAnimator;
import com.tacticalarmory.client.hud.TacticalHudOverlay;
import com.tacticalarmory.client.render.CollapsedStructureRenderer;
import com.tacticalarmory.client.render.RagdollCorpseRenderer;
import com.tacticalarmory.client.shader.TacticalShaderLoader;
import com.tacticalarmory.registry.ModEntities;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = TacticalArmoryMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    public static final KeyMapping KEY_RELOAD = new KeyMapping(
            "key.tacticalarmory.reload", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.tacticalarmory");
    public static final KeyMapping KEY_SHADER_MENU = new KeyMapping(
            "key.tacticalarmory.shader_menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, "key.categories.tacticalarmory");
    public static final KeyMapping KEY_INSPECT = new KeyMapping(
            "key.tacticalarmory.inspect", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.tacticalarmory");

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        MinecraftForge.EVENT_BUS.register(new ClientEvents());
        event.enqueueWork(() -> {
            TacticalPlayerAnimator.registerLayers();
            TacticalShaderLoader.initializeAndScan();
        });
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(KEY_RELOAD);
        event.register(KEY_SHADER_MENU);
        event.register(KEY_INSPECT);
    }

    @SubscribeEvent
    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.COLLAPSED_STRUCTURE.get(), CollapsedStructureRenderer::new);
        event.registerEntityRenderer(ModEntities.RAGDOLL_CORPSE.get(), RagdollCorpseRenderer::new);
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("tactical_hud", new TacticalHudOverlay());
    }

    private ClientSetup() {}
}
