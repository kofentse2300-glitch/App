package com.animeshaders.client;

import com.animeshaders.AnimeConfig;
import com.animeshaders.AnimeShaders;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

public final class ClientEvents {
    private ClientEvents() {}

    static final String CATEGORY = "key.categories.animeshaders";
    static final KeyMapping TOGGLE = new KeyMapping("key.animeshaders.toggle", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_U, CATEGORY);
    static final KeyMapping RELOAD = new KeyMapping("key.animeshaders.reload", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_I, CATEGORY);
    static final KeyMapping NEXT = new KeyMapping("key.animeshaders.next_pack", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, CATEGORY);

    private static void say(String text) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.displayClientMessage(Component.literal(text), true);
    }

    @Mod.EventBusSubscriber(modid = AnimeShaders.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBus {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent e) {
            e.register(TOGGLE);
            e.register(RELOAD);
            e.register(NEXT);
        }

        @SubscribeEvent
        public static void reloadListeners(RegisterClientReloadListenersEvent e) {
            e.registerReloadListener((ResourceManagerReloadListener) rm -> {
                AnimeShaderLoader.INSTANCE.scan();
                AnimeShaderRenderer.INSTANCE.reload();
            });
        }
    }

    @Mod.EventBusSubscriber(modid = AnimeShaders.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class ForgeBus {
        @SubscribeEvent
        public static void renderStage(RenderLevelStageEvent e) {
            if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
                WindController.update(e.getPartialTick());
                WindController.applyToTerrainShaders();
            } else if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
                AnimeShaderRenderer.INSTANCE.render(e.getPartialTick());
            }
        }

        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return;
            WindParticles.tick(Minecraft.getInstance());
            while (TOGGLE.consumeClick()) {
                boolean on = !AnimeConfig.ENABLED.get();
                AnimeConfig.ENABLED.set(on);
                AnimeShaderRenderer.INSTANCE.reload();
                say("Anime Shaders: " + (on ? "ON" : "OFF"));
            }
            while (RELOAD.consumeClick()) {
                AnimeShaderLoader.INSTANCE.scan();
                AnimeShaderRenderer.INSTANCE.reload();
                String err = AnimeShaderRenderer.INSTANCE.error();
                say(err.isEmpty() ? "Shader packs reloaded (" + AnimeShaderLoader.INSTANCE.active().display() + ")"
                        : "Shader error: " + err);
            }
            while (NEXT.consumeClick()) {
                AnimeShaderLoader.Pack p = AnimeShaderLoader.INSTANCE.next();
                AnimeShaderLoader.INSTANCE.setActive(p);
                AnimeShaderRenderer.INSTANCE.reload();
                String err = AnimeShaderRenderer.INSTANCE.error();
                say(err.isEmpty() ? "Shader pack: " + p.display() : "Shader pack '" + p.display() + "' failed: " + err);
            }
        }
    }
}
