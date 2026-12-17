package com.grandlinefruits.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public final class ModKeybinds {
    public static final String CATEGORY = "key.categories.grandlinefruits";

    public static final KeyMapping TRANSFORM = new KeyMapping(
            "key.grandlinefruits.transform", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, CATEGORY);

    public static final KeyMapping ABILITY_R = new KeyMapping(
            "key.grandlinefruits.ability_r", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);

    public static final KeyMapping ABILITY_G = new KeyMapping(
            "key.grandlinefruits.ability_g", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY);

    public static final KeyMapping ABILITY_Z = new KeyMapping(
            "key.grandlinefruits.ability_z", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, CATEGORY);

    public static final KeyMapping ABILITY_C = new KeyMapping(
            "key.grandlinefruits.ability_c", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, CATEGORY);

    public static final KeyMapping ABILITY_X = new KeyMapping(
            "key.grandlinefruits.ability_x", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, CATEGORY);

    private ModKeybinds() {}
}
