package com.deepwake.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class DeepwakeKeybinds {
    public static final KeyMapping REEL_FISH = new KeyMapping(
            "key.deepwake.reel_fish",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            "key.categories.deepwake"
    );

    private DeepwakeKeybinds() {}
}
