package com.hastemod.client;

import com.hastemod.HasteMod;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = HasteMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class HasteKeybinds {
    public static final String CATEGORY = "key.categories.hastemod";

    public static final KeyMapping KEY_BOARD = new KeyMapping(
            "key.hastemod.board", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);
    public static final KeyMapping KEY_GRAPPLE = new KeyMapping(
            "key.hastemod.grapple", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY);
    public static final KeyMapping KEY_HOURGLASS = new KeyMapping(
            "key.hastemod.hourglass", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, CATEGORY);
    public static final KeyMapping KEY_OVERDRIVE = new KeyMapping(
            "key.hastemod.overdrive", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, CATEGORY);
    public static final KeyMapping KEY_TOGGLE = new KeyMapping(
            "key.hastemod.toggle", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, CATEGORY);

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(KEY_BOARD);
        event.register(KEY_GRAPPLE);
        event.register(KEY_HOURGLASS);
        event.register(KEY_OVERDRIVE);
        event.register(KEY_TOGGLE);
    }
}
