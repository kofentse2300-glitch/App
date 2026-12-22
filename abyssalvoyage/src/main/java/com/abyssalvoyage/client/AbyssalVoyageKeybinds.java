package com.abyssalvoyage.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class AbyssalVoyageKeybinds {
    public static final KeyMapping REEL_FISH = new KeyMapping(
            "key.abyssalvoyage.reel_fish",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            "key.categories.abyssalvoyage"
    );

    public static final KeyMapping TETHER = new KeyMapping(
            "key.abyssalvoyage.tether",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Z,
            "key.categories.abyssalvoyage"
    );

    private AbyssalVoyageKeybinds() {}
}
