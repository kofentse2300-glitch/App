package com.yonkofruits.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.yonkofruits.YonkoFruitsMod;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = YonkoFruitsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class YonkoKeybinds {
    public static final String CATEGORY = "key.categories.yonkofruits";

    public static final KeyMapping CYCLE_FORM = new KeyMapping("key.yonkofruits.cycle_form", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);
    public static final KeyMapping TOGGLE_FLIGHT = new KeyMapping("key.yonkofruits.toggle_flight", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, CATEGORY);
    public static final KeyMapping ABILITY_1 = new KeyMapping("key.yonkofruits.ability_1", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, CATEGORY);
    public static final KeyMapping ABILITY_2 = new KeyMapping("key.yonkofruits.ability_2", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, CATEGORY);
    public static final KeyMapping ABILITY_3 = new KeyMapping("key.yonkofruits.ability_3", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, CATEGORY);
    public static final KeyMapping ABILITY_4 = new KeyMapping("key.yonkofruits.ability_4", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORY);
    public static final KeyMapping ABILITY_5 = new KeyMapping("key.yonkofruits.ability_5", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY);
    public static final KeyMapping ABILITY_6 = new KeyMapping("key.yonkofruits.ability_6", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, CATEGORY);

    public static final KeyMapping[] ABILITY_KEYS = {ABILITY_1, ABILITY_2, ABILITY_3, ABILITY_4, ABILITY_5, ABILITY_6};

    private YonkoKeybinds() {}

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(CYCLE_FORM);
        event.register(TOGGLE_FLIGHT);
        for (KeyMapping km : ABILITY_KEYS) {
            event.register(km);
        }
    }
}
