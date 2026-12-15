package dev.saint.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.saint.SaintFrontier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

public final class ClientEvents {
    public static final KeyMapping SHADER = new KeyMapping("key.saintfrontier.shader", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.saintfrontier");

    @Mod.EventBusSubscriber(modid = SaintFrontier.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBus {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent e) {
            e.register(SHADER);
        }
    }

    @Mod.EventBusSubscriber(modid = SaintFrontier.ID, value = Dist.CLIENT)
    public static final class ForgeBus {
        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return;
            while (SHADER.consumeClick()) ShaderLoader.cycle();
            ShaderLoader.tick();
            ClientTest.tick();
        }
    }
}
