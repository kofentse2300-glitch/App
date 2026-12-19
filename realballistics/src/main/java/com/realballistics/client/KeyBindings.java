package com.realballistics.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

public final class KeyBindings {
    public static final String CATEGORY = "key.categories.realballistics";

    public static final KeyMapping RELOAD = new KeyMapping(
            "key.realballistics.reload", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);
    public static final KeyMapping SHADER_MENU = new KeyMapping(
            "key.realballistics.shader_menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, CATEGORY);
    public static final KeyMapping FIRE_MODE = new KeyMapping(
            "key.realballistics.fire_mode", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY);

    private KeyBindings() {}

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(RELOAD);
        event.register(SHADER_MENU);
        event.register(FIRE_MODE);
    }
}
