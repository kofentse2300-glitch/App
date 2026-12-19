package com.inkwellforge.client;

import com.inkwellforge.InkwellForgeMod;
import com.inkwellforge.client.hud.InkwellClientState;
import com.inkwellforge.client.hud.InkwellStageOverlay;
import com.inkwellforge.client.render.CupBossGeoRenderer;
import com.inkwellforge.client.render.SimpleInkProjectileRenderer;
import com.inkwellforge.core.ParallaxMath;
import com.inkwellforge.network.C2SActionPacket;
import com.inkwellforge.network.InkwellNetwork;
import com.inkwellforge.registry.InkwellEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class InkwellClientEvents {

    @Mod.EventBusSubscriber(modid = InkwellForgeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ModBus {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(InkwellPlayerAnimator::register);
        }

        @SubscribeEvent
        public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
            event.register(InkwellKeybinds.PARRY);
            event.register(InkwellKeybinds.DASH);
            event.register(InkwellKeybinds.EX_SHOT);
            event.register(InkwellKeybinds.SUPER_ART);
            event.register(InkwellKeybinds.CYCLE_WEAPON);
        }

        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(InkwellEntities.BARON_ROOT.get(),
                    ctx -> new CupBossGeoRenderer<>(ctx, "baron_root"));
            event.registerEntityRenderer(InkwellEntities.BRASS_AUTOMATON.get(),
                    ctx -> new CupBossGeoRenderer<>(ctx, "brass_automaton"));
            event.registerEntityRenderer(InkwellEntities.KING_ROLLER.get(),
                    ctx -> new CupBossGeoRenderer<>(ctx, "king_roller"));
            event.registerEntityRenderer(InkwellEntities.INK_SHOT.get(),
                    ctx -> new SimpleInkProjectileRenderer<>(ctx, false));
            event.registerEntityRenderer(InkwellEntities.BOSS_PROJECTILE.get(),
                    ctx -> new SimpleInkProjectileRenderer<>(ctx, true));
        }

        @SubscribeEvent
        public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "inkwell_stage", InkwellStageOverlay.INSTANCE);
        }
    }

    @Mod.EventBusSubscriber(modid = InkwellForgeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static class ForgeBus {
        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            InkwellClientState.clientTick();

            if (mc.player == null) {
                InkwellPlayerAnimator.clearCache();
                return;
            }

            // Keybind dispatch
            while (InkwellKeybinds.PARRY.consumeClick()) {
                InkwellNetwork.CHANNEL.sendToServer(new C2SActionPacket(C2SActionPacket.Action.PARRY));
            }
            while (InkwellKeybinds.DASH.consumeClick()) {
                InkwellNetwork.CHANNEL.sendToServer(new C2SActionPacket(C2SActionPacket.Action.DASH));
            }
            while (InkwellKeybinds.EX_SHOT.consumeClick()) {
                InkwellNetwork.CHANNEL.sendToServer(new C2SActionPacket(C2SActionPacket.Action.EX_SHOT));
            }
            while (InkwellKeybinds.SUPER_ART.consumeClick()) {
                InkwellNetwork.CHANNEL.sendToServer(new C2SActionPacket(C2SActionPacket.Action.SUPER_ART));
            }
            while (InkwellKeybinds.CYCLE_WEAPON.consumeClick()) {
                InkwellNetwork.CHANNEL.sendToServer(new C2SActionPacket(C2SActionPacket.Action.CYCLE_WEAPON));
            }

            // Fluid PlayerAnimator 1.0.1+ locomotion updates
            updateLocomotion(mc.player);
        }

        private static void updateLocomotion(AbstractClientPlayer p) {
            if (!InkwellClientState.inArena && p.getDeltaMovement().horizontalDistanceSqr() < 0.002 && p.onGround()) {
                InkwellPlayerAnimator.updateLocomotion(p, null);
                return;
            }
            Vec3 vel = p.getDeltaMovement();
            String anim;
            if (!p.onGround()) {
                anim = vel.y > 0.05 ? "cup_jump" : "cup_fall";
            } else if (p.isShiftKeyDown()) {
                anim = "cup_duck";
            } else if (vel.horizontalDistanceSqr() > 0.003) {
                anim = "cup_run";
            } else {
                anim = "cup_idle";
            }
            InkwellPlayerAnimator.updateLocomotion(p, anim);
        }

        @SubscribeEvent
        public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
            // Subtle comic shake on parry / phase transition / EX blast
            if (InkwellClientState.shakeTicks > 0) {
                float mag = ParallaxMath.computeShakeAmount(InkwellClientState.shakeTicks, 14, 2.8f);
                event.setPitch(event.getPitch() + (float) Math.sin(InkwellClientState.stageTime * 60.0f) * mag);
                event.setYaw(event.getYaw() + (float) Math.cos(InkwellClientState.stageTime * 53.0f) * mag);
                event.setRoll((float) Math.sin(InkwellClientState.stageTime * 48.0f) * mag * 0.4f);
            }
        }
    }

    private InkwellClientEvents() {}
}
