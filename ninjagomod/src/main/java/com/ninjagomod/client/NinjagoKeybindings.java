package com.ninjagomod.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public final class NinjagoKeybindings {
    public static final String CATEGORY = "key.categories.ninjagomod";

    public static final KeyMapping ABILITY_R = new KeyMapping(
            "key.ninjagomod.ability_r", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);

    public static final KeyMapping ABILITY_Z = new KeyMapping(
            "key.ninjagomod.ability_z", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, CATEGORY);

    public static final KeyMapping ABILITY_G = new KeyMapping(
            "key.ninjagomod.ability_g", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY);

    public static final KeyMapping SPINJITZU_C = new KeyMapping(
            "key.ninjagomod.spinjitzu_c", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, CATEGORY);

    public static final KeyMapping OPEN_BOOK_K = new KeyMapping(
            "key.ninjagomod.open_book", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, CATEGORY);

    private NinjagoKeybindings() {}
}
