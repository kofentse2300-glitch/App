package com.apexsupercars.client;

import com.apexsupercars.ApexSupercarsMod;
import com.apexsupercars.ModEntities;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = ApexSupercarsMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    public static final String CATEGORY = "key.categories.apexsupercars";
    public static final KeyMapping KEY_DRIVE = key("drive", GLFW.GLFW_KEY_SPACE);
    public static final KeyMapping KEY_REVERSE = key("reverse", GLFW.GLFW_KEY_LEFT_SHIFT);
    public static final KeyMapping KEY_NITRO = key("nitro", GLFW.GLFW_KEY_C);
    public static final KeyMapping KEY_WIND_TOGGLE = key("wind_toggle", GLFW.GLFW_KEY_R);
    public static final KeyMapping KEY_EXIT_CAR = key("exit_car", GLFW.GLFW_KEY_J);
    public static final KeyMapping KEY_HORN = key("horn", GLFW.GLFW_KEY_H);
    public static final KeyMapping KEY_CHEAT_MENU = key("cheat_menu", GLFW.GLFW_KEY_K);

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.apexsupercars." + name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, code, CATEGORY);
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(KEY_DRIVE);
        event.register(KEY_REVERSE);
        event.register(KEY_NITRO);
        event.register(KEY_WIND_TOGGLE);
        event.register(KEY_EXIT_CAR);
        event.register(KEY_HORN);
        event.register(KEY_CHEAT_MENU);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.APEX_SUPERCAR.get(), SupercarRenderer::new);
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("apex_supercar_hud", (gui, g, pt, w, h) -> SupercarHudOverlay.render(g, w, h));
    }
}
