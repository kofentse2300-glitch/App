package com.mythicfruits.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class KeyBindings {
    public static final String CATEGORY = "key.categories.mythicfruits";
    public static final KeyMapping ABILITY_1 = new KeyMapping("key.mythicfruits.ability_1", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, CATEGORY);
    public static final KeyMapping ABILITY_2 = new KeyMapping("key.mythicfruits.ability_2", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, CATEGORY);
    public static final KeyMapping ABILITY_3 = new KeyMapping("key.mythicfruits.ability_3", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, CATEGORY);
    public static final KeyMapping ABILITY_4 = new KeyMapping("key.mythicfruits.ability_4", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORY);
    public static final KeyMapping ABILITY_5 = new KeyMapping("key.mythicfruits.ability_5", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);
    public static final KeyMapping FORM_NEXT = new KeyMapping("key.mythicfruits.form_next", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY);
    public static final KeyMapping FORM_PREV = new KeyMapping("key.mythicfruits.form_prev", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, CATEGORY);
    public static final KeyMapping AURA_TOGGLE = new KeyMapping("key.mythicfruits.aura_toggle", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, CATEGORY);

    public static final KeyMapping[] ALL = new KeyMapping[]{
            ABILITY_1, ABILITY_2, ABILITY_3, ABILITY_4, ABILITY_5, FORM_NEXT, FORM_PREV, AURA_TOGGLE
    };

    private KeyBindings() {}
}
