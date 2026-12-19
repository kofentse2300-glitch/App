package com.thirdarm.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public final class ModKeyBindings {
    public static final String CATEGORY = "key.categories.thirdarm";

    public static final KeyMapping STOP_PETTING = new KeyMapping(
            "key.thirdarm.stop_petting",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            CATEGORY
    );

    private ModKeyBindings() {}
}
