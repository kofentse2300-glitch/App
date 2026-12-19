package com.valentinemod.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.valentinemod.client.particle.FloatingHeartParticle;
import com.valentinemod.client.particle.GoldenSparkleParticle;
import com.valentinemod.client.particle.HeartRingParticle;
import com.valentinemod.client.particle.RosePetalParticle;
import com.valentinemod.client.render.HeartArrowRenderer;
import com.valentinemod.core.ValentineConstants;
import com.valentinemod.network.C2SEmotePacket;
import com.valentinemod.network.ModNetwork;
import com.valentinemod.registry.ModBlocks;
import com.valentinemod.registry.ModEntities;
import com.valentinemod.registry.ModParticles;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = ValentineConstants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    public static final KeyMapping BLOW_KISS_KEY = new KeyMapping(
            "key.valentinemod.blow_kiss",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_K,
            "key.categories.valentinemod"
    );

    @SubscribeEvent
    public static void onClientSetup(final FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ValentinePlayerAnimator.register();
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.ROSEWOOD_LEAVES.get(), RenderType.cutoutMipped());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.ROSEWOOD_SAPLING.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.ROSE_PETAL_CARPET.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.ROSE_QUARTZ_CLUSTER.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.HEART_LANTERN.get(), RenderType.cutout());
        });
    }

    @SubscribeEvent
    public static void onRegisterRenderers(final EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.HEART_ARROW.get(), HeartArrowRenderer::new);
        event.registerEntityRenderer(ModEntities.THROWN_LOVE_POTION.get(), ThrownItemRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterParticles(final RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.FLOATING_HEART.get(), FloatingHeartParticle.Provider::new);
        event.registerSpriteSet(ModParticles.ROSE_PETAL.get(), RosePetalParticle.Provider::new);
        event.registerSpriteSet(ModParticles.GOLDEN_SPARKLE.get(), GoldenSparkleParticle.Provider::new);
        event.registerSpriteSet(ModParticles.HEART_RING.get(), HeartRingParticle.Provider::new);
    }

    @SubscribeEvent
    public static void onRegisterKeys(final RegisterKeyMappingsEvent event) {
        event.register(BLOW_KISS_KEY);
    }

    @Mod.EventBusSubscriber(modid = ValentineConstants.MOD_ID, value = Dist.CLIENT)
    public static final class ClientForgeEvents {
        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            while (BLOW_KISS_KEY.consumeClick()) {
                ModNetwork.CHANNEL.sendToServer(new C2SEmotePacket((byte) 1));
            }
        }
    }

    private ClientSetup() {}
}
