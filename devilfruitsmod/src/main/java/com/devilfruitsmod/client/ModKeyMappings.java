package com.devilfruitsmod.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public final class ModKeyMappings {
    private static final String CATEGORY = "key.category.devilfruitsmod";

    public static final KeyMapping TRANSFORM = key("key.devilfruitsmod.transform", GLFW.GLFW_KEY_J);
    public static final KeyMapping ABILITY_R = key("key.devilfruitsmod.ability_r", GLFW.GLFW_KEY_R);
    public static final KeyMapping ABILITY_G = key("key.devilfruitsmod.ability_g", GLFW.GLFW_KEY_G);
    public static final KeyMapping ABILITY_Z = key("key.devilfruitsmod.ability_z", GLFW.GLFW_KEY_Z);
    public static final KeyMapping ABILITY_C = key("key.devilfruitsmod.ability_c", GLFW.GLFW_KEY_C);
    public static final KeyMapping ABILITY_X = key("key.devilfruitsmod.ability_x", GLFW.GLFW_KEY_X);
    public static final KeyMapping ABILITY_V = key("key.devilfruitsmod.ability_v", GLFW.GLFW_KEY_V);

    private static KeyMapping key(String name, int glfw) {
        return new KeyMapping(name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, glfw, CATEGORY);
    }

    private ModKeyMappings() {}
}
