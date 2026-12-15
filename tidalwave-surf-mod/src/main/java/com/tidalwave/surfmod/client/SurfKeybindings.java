package com.tidalwave.surfmod.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public final class SurfKeybindings {
    public static final String CATEGORY = "key.categories.tidalwave";

    public static final KeyMapping TRICK_KEY = new KeyMapping(
            "key.tidalwave.trick",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            CATEGORY
    );

    public static final KeyMapping BARREL_TUCK_KEY = new KeyMapping(
            "key.tidalwave.barrel_tuck",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_C,
            CATEGORY
    );

    public static final KeyMapping PUMP_KEY = new KeyMapping(
            "key.tidalwave.pump",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_SPACE,
            CATEGORY
    );

    private SurfKeybindings() {}
}
