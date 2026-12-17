package com.miraculousmod.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public final class ModKeyMappings {
    private static final String CAT = "key.categories.miraculousmod";

    public static final KeyMapping TRANSFORM = new KeyMapping(
        "key.miraculousmod.transform", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, CAT);
    public static final KeyMapping ABILITY_R = new KeyMapping(
        "key.miraculousmod.ability_r", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CAT);
    public static final KeyMapping ABILITY_Z = new KeyMapping(
        "key.miraculousmod.ability_z", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, CAT);
    public static final KeyMapping ABILITY_G = new KeyMapping(
        "key.miraculousmod.ability_g", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CAT);
}
