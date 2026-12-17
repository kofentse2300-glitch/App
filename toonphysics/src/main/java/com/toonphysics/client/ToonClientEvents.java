package com.toonphysics.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.toonphysics.client.particle.ToonSpriteParticle;
import com.toonphysics.client.render.DoodleCreatureRenderer;
import com.toonphysics.client.render.DoodlePropRenderer;
import com.toonphysics.client.render.PaintedPortalRenderer;
import com.toonphysics.client.render.RugPullBlockRenderer;
import com.toonphysics.core.EntityCartoonState;
import com.toonphysics.core.PaintedPortalPhysics;
import com.toonphysics.core.PocketPhysicsMode;
import com.toonphysics.network.AbilityActionC2SPacket;
import com.toonphysics.network.ToonNetwork;
import com.toonphysics.registry.ModEntities;
import com.toonphysics.registry.ModParticles;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.event.RenderBlockScreenEffectEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import org.lwjgl.glfw.GLFW;

public final class ToonClientEvents {
    public static KeyMapping KEY_MALLET;
    public static KeyMapping KEY_RUG_PULL;
    public static KeyMapping KEY_STRETCH_HANG;
    public static KeyMapping KEY_STUDIO_GUI;

    private ToonClientEvents() {}

    public static void register(IEventBus modBus, IEventBus forgeBus) {
        modBus.addListener(ToonClientEvents::onRegisterKeys);
        modBus.addListener(ToonClientEvents::onRegisterRenderers);
        modBus.addListener(ToonClientEvents::onRegisterParticles);

        forgeBus.addListener(ToonClientEvents::onClientTick);
        forgeBus.addListener(ToonClientEvents::onBlockScreenEffect);
        forgeBus.addListener(ToonClientEvents::onCameraAngles);
        forgeBus.addListener(ToonClientEvents::onRenderGui);
        forgeBus.addListener(ToonClientEvents::onLoggingOut);
    }

    private static void onRegisterKeys(RegisterKeyMappingsEvent e) {
        KEY_MALLET = new KeyMapping("key.toonphysics.mallet", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.toonphysics");
        KEY_RUG_PULL = new KeyMapping("key.toonphysics.rug_pull", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.toonphysics");
        KEY_STRETCH_HANG = new KeyMapping("key.toonphysics.stretch_hang", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, "key.categories.toonphysics");
        KEY_STUDIO_GUI = new KeyMapping("key.toonphysics.studio_gui", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.toonphysics");
        e.register(KEY_MALLET);
        e.register(KEY_RUG_PULL);
        e.register(KEY_STRETCH_HANG);
        e.register(KEY_STUDIO_GUI);
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModEntities.RUG_PULL_BLOCK.get(), RugPullBlockRenderer::new);
        e.registerEntityRenderer(ModEntities.PAINTED_PORTAL.get(), PaintedPortalRenderer::new);
        e.registerEntityRenderer(ModEntities.DOODLE_CREATURE.get(), DoodleCreatureRenderer::new);
        e.registerEntityRenderer(ModEntities.DOODLE_PROP.get(), DoodlePropRenderer::new);
    }

    private static void onRegisterParticles(RegisterParticleProvidersEvent e) {
        e.registerSpriteSet(ModParticles.TOON_STAR.get(), s -> new ToonSpriteParticle.Provider(s, ToonSpriteParticle.Style.STAR));
        e.registerSpriteSet(ModParticles.TOON_POW.get(), s -> new ToonSpriteParticle.Provider(s, ToonSpriteParticle.Style.POW));
        e.registerSpriteSet(ModParticles.TOON_DUST.get(), s -> new ToonSpriteParticle.Provider(s, ToonSpriteParticle.Style.DUST));
        e.registerSpriteSet(ModParticles.TOON_INK.get(), s -> new ToonSpriteParticle.Provider(s, ToonSpriteParticle.Style.INK));
        e.registerSpriteSet(ModParticles.TOON_SWEAT.get(), s -> new ToonSpriteParticle.Provider(s, ToonSpriteParticle.Style.SWEAT));
        e.registerSpriteSet(ModParticles.TOON_RING.get(), s -> new ToonSpriteParticle.Provider(s, ToonSpriteParticle.Style.RING));
    }

    private static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) return;
        ClientCartoonState.tickAll();

        LocalPlayer p = mc.player;
        if (p == null) return;

        if (mc.screen == null) {
            while (KEY_MALLET != null && KEY_MALLET.consumeClick()) {
                ToonNetwork.CHANNEL.sendToServer(new AbilityActionC2SPacket(AbilityActionC2SPacket.TOGGLE_MALLET));
            }
            while (KEY_RUG_PULL != null && KEY_RUG_PULL.consumeClick()) {
                int act = p.isCrouching() ? AbilityActionC2SPacket.RUG_RESTORE : AbilityActionC2SPacket.RUG_PULL;
                ToonNetwork.CHANNEL.sendToServer(new AbilityActionC2SPacket(act));
            }
            while (KEY_STRETCH_HANG != null && KEY_STRETCH_HANG.consumeClick()) {
                ToonNetwork.CHANNEL.sendToServer(new AbilityActionC2SPacket(AbilityActionC2SPacket.Z_ABILITY));
            }
            while (KEY_STUDIO_GUI != null && KEY_STUDIO_GUI.consumeClick()) {
                ClientScreenOpener.openStudioForLookedOrSelf();
            }
        }

        // Smooth local prediction for wheel-legs, coyote hover & custom pocket physics
        EntityCartoonState st = ClientCartoonState.getOrCreate(p.getId());
        if (p.isSprinting() && !p.isInWater() && !p.getAbilities().flying) {
            st.wheelSpinTicks = Math.max(st.wheelSpinTicks, 3);
        }
        if (st.coyoteTicksLeft > 0) {
            st.coyoteTicksLeft--;
            Vec3 v = p.getDeltaMovement();
            p.setDeltaMovement(v.x, Math.sin(p.tickCount * 0.9) * 0.012, v.z);
        } else if (st.coyoteGulpTicks > 0) {
            st.coyoteGulpTicks--;
            p.setDeltaMovement(0, 0, 0);
        } else if (st.activePocketMode != PocketPhysicsMode.NORMAL && !p.getAbilities().flying && !p.onGround()) {
            double counter = 0.08 * (1.0 - st.activePocketMode.gravityScale);
            p.setDeltaMovement(p.getDeltaMovement().add(0, counter, 0));
        }
        if (st.activePocketMode != PocketPhysicsMode.NORMAL && st.activePocketMode.speedScale > 1.01F && p.onGround()) {
            float boost = (st.activePocketMode.speedScale - 1.0F) * 0.06F;
            Vec3 v = p.getDeltaMovement();
            p.setDeltaMovement(v.x * (1.0 + boost), v.y, v.z * (1.0 + boost));
        }
        // Subtle landing squash kick on client immediately
        if (!st.wasOnGround && p.onGround() && st.lastVy < -0.3) {
            st.impulseScale((float) st.lastVy * 4.8F, 0.55F);
        }
        st.wasOnGround = p.onGround();
        st.lastVy = p.getDeltaMovement().y;
    }

    private static void onBlockScreenEffect(RenderBlockScreenEffectEvent e) {
        if (PaintedPortalPhysics.isInsideDoorway(e.getPlayer())) {
            e.setCanceled(true);
        }
    }

    private static void onCameraAngles(ViewportEvent.ComputeCameraAngles e) {
        if (ClientCartoonState.cameraKickTicks > 0) {
            float decay = ClientCartoonState.cameraKickTicks / 7.0F;
            float amp = ClientCartoonState.cameraKickIntensity * decay;
            double t = e.getPartialTick() + ClientCartoonState.cameraKickTicks * 1.7;
            e.setRoll(e.getRoll() + (float) Math.sin(t * 9.0) * amp * 4.5F);
            e.setPitch(e.getPitch() + (float) Math.cos(t * 7.5) * amp * 2.8F);
        }
    }

    private static void onRenderGui(RenderGuiEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        if (!ClientCartoonState.globalProfile.showHudHints) return;
        GuiGraphics g = e.getGuiGraphics();
        int h = e.getWindow().getGuiScaledHeight();
        EntityCartoonState st = ClientCartoonState.peek(mc.player.getId());

        String hint = "R Mallet   G Rug Pull   Z Boing/Hang   K Studio";
        int w = mc.font.width(hint) + 12;
        g.fill(8, h - 22, 8 + w, h - 8, 0xAA16181E);
        g.drawString(mc.font, hint, 14, h - 19, 0xFFF7F1E1, false);

        if (st != null && st.activePocketMode != PocketPhysicsMode.NORMAL) {
            String zone = "Studio: " + st.activePocketMode.label;
            int zw = mc.font.width(zone) + 12;
            g.fill(8, h - 38, 8 + zw, h - 24, 0xCC1D4ED8);
            g.drawString(mc.font, zone, 14, h - 35, 0xFFFFFFFF, false);
        }
    }

    private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut e) {
        ClientCartoonState.clear();
        PaintedPortalPhysics.clearAll();
    }
}
