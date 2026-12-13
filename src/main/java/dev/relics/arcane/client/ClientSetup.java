package dev.relics.arcane.client;

import dev.relics.arcane.ArcaneRelics;
import dev.relics.arcane.Shake;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

public final class ClientSetup {
    @Mod.EventBusSubscriber(modid = ArcaneRelics.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBus {
        @SubscribeEvent
        public static void keys(net.minecraftforge.client.event.RegisterKeyMappingsEvent e) {
            for (var k : Keys.MOVES) e.register(k);
        }

        @SubscribeEvent
        public static void hud(net.minecraftforge.client.event.RegisterGuiOverlaysEvent e) {
            e.registerAboveAll("moves", (gui, graphics, partial, width, height) -> Keys.hud(graphics, width, height));
        }

        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
            e.registerEntityRenderer(ArcaneRelics.SLASH.get(), EffectRenderer::new);
            e.registerEntityRenderer(ArcaneRelics.GLOBE.get(), EffectRenderer::new);
            e.registerEntityRenderer(ArcaneRelics.DOME.get(), EffectRenderer::new);
            e.registerEntityRenderer(ArcaneRelics.SINGULARITY.get(), EffectRenderer::new);
            e.registerEntityRenderer(ArcaneRelics.SHOCKWAVE.get(), EffectRenderer::new);
            e.registerEntityRenderer(ArcaneRelics.STASIS.get(), EffectRenderer::new);
            e.registerEntityRenderer(ArcaneRelics.BEAM.get(), EffectRenderer::new);
            e.registerEntityRenderer(ArcaneRelics.METEOR.get(), EffectRenderer::new);
            e.registerEntityRenderer(ArcaneRelics.BOULDER.get(), EffectRenderer::new);
            e.registerEntityRenderer(ArcaneRelics.FRAGMENT.get(), EffectRenderer::new);
            e.registerEntityRenderer(ArcaneRelics.SEVERED.get(), EffectRenderer::new);
            e.registerBlockEntityRenderer(ArcaneRelics.SLICED_ENTITY.get(), SlicedRenderer::new);
        }
    }

    @Mod.EventBusSubscriber(modid = ArcaneRelics.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class ForgeBus {
        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent e) {
            if (e.phase == TickEvent.Phase.END && !Minecraft.getInstance().isPaused()) {
                Shake.amount *= 0.82f;
                Keys.tick();
            }
        }

        @SubscribeEvent
        public static void camera(ViewportEvent.ComputeCameraAngles e) {
            float a = Shake.amount;
            if (a < 0.05f) return;
            double t = e.getCamera().getEntity().tickCount + e.getPartialTick();
            e.setYaw(e.getYaw() + (float) Math.sin(t * 2.3) * a * 0.6f);
            e.setPitch(e.getPitch() + (float) Math.cos(t * 3.1) * a * 0.6f);
            e.setRoll(e.getRoll() + (float) Math.sin(t * 1.7) * a * 0.8f);
        }
    }
}
