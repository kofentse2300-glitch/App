package com.webslinger.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public final class Keys {
    private Keys() {}

    public static final String CATEGORY = "key.categories.webslinger";

    /** Hold to swing, release to let go. */
    public static final KeyMapping SWING = new KeyMapping("key.webslinger.swing",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);
    /** Web Zip: yank yourself to the targeted point. */
    public static final KeyMapping ZIP = new KeyMapping("key.webslinger.zip",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORY);
    /** Web Ball: impact web grenade. */
    public static final KeyMapping BALL = new KeyMapping("key.webslinger.ball",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, CATEGORY);
    /** Spider-Sense: highlight nearby hostile mobs. */
    public static final KeyMapping SENSE = new KeyMapping("key.webslinger.sense",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, CATEGORY);
}
