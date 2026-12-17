package com.rigstudio.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

public final class RigStudioKeybinds {
    public static final String CATEGORY = "key.categories.rigstudio";

    public static final KeyMapping OPEN_STUDIO = new KeyMapping(
            "key.rigstudio.open_studio", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, CATEGORY);
    public static final KeyMapping OPEN_STUDIO_SELF = new KeyMapping(
            "key.rigstudio.open_studio_self", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, CATEGORY);
    public static final KeyMapping TOGGLE_PLAY = new KeyMapping(
            "key.rigstudio.toggle_play", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, CATEGORY);
    public static final KeyMapping SLOT_1 = new KeyMapping(
            "key.rigstudio.slot_1", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_KP_1, CATEGORY);
    public static final KeyMapping SLOT_2 = new KeyMapping(
            "key.rigstudio.slot_2", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_KP_2, CATEGORY);
    public static final KeyMapping SLOT_3 = new KeyMapping(
            "key.rigstudio.slot_3", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_KP_3, CATEGORY);

    private RigStudioKeybinds() {
    }

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(OPEN_STUDIO);
        event.register(OPEN_STUDIO_SELF);
        event.register(TOGGLE_PLAY);
        event.register(SLOT_1);
        event.register(SLOT_2);
        event.register(SLOT_3);
    }
}
