package com.jujutsukaisen.client.input;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

public final class ModKeyMappings {
    public static final String CATEGORY = "key.categories.jujutsukaisen";

    public static final KeyMapping ABILITY_R = create("key.jujutsukaisen.ability_r", GLFW.GLFW_KEY_R);
    public static final KeyMapping ABILITY_Z = create("key.jujutsukaisen.ability_z", GLFW.GLFW_KEY_Z);
    public static final KeyMapping ABILITY_G = create("key.jujutsukaisen.ability_g", GLFW.GLFW_KEY_G);
    public static final KeyMapping ABILITY_X = create("key.jujutsukaisen.ability_x", GLFW.GLFW_KEY_X);
    public static final KeyMapping STATE_O = create("key.jujutsukaisen.state_o", GLFW.GLFW_KEY_O);
    public static final KeyMapping DOMAIN_C = create("key.jujutsukaisen.domain_c", GLFW.GLFW_KEY_C);

    private static KeyMapping create(String key, int keyCode) {
        return new KeyMapping(key, InputConstants.Type.KEYSYM, keyCode, CATEGORY);
    }

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(ABILITY_R);
        event.register(ABILITY_Z);
        event.register(ABILITY_G);
        event.register(ABILITY_X);
        event.register(STATE_O);
        event.register(DOMAIN_C);
    }

    private ModKeyMappings() {}
}
