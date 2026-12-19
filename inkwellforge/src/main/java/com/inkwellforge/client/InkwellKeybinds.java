package com.inkwellforge.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class InkwellKeybinds {
    public static final String CATEGORY = "key.categories.inkwellforge";

    public static final KeyMapping PARRY = new KeyMapping(
            "key.inkwellforge.parry", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F, CATEGORY);
    public static final KeyMapping DASH = new KeyMapping(
            "key.inkwellforge.dash", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, CATEGORY);
    public static final KeyMapping EX_SHOT = new KeyMapping(
            "key.inkwellforge.ex_shot", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);
    public static final KeyMapping SUPER_ART = new KeyMapping(
            "key.inkwellforge.super_art", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORY);
    public static final KeyMapping CYCLE_WEAPON = new KeyMapping(
            "key.inkwellforge.cycle_weapon", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY);
    public static final KeyMapping CYCLE_SUPER = new KeyMapping(
            "key.inkwellforge.cycle_super", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, CATEGORY);
    public static final KeyMapping LEAVE_STAGE = new KeyMapping(
            "key.inkwellforge.leave_stage", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, CATEGORY);

    private InkwellKeybinds() {}
}
