package com.toonphysics.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.toonphysics.client.particle.ToonSpriteParticle;
import com.toonphysics.client.render.DoodleCreatureRenderer;
import com.toonphysics.client.render.DoodlePropRenderer;
import com.toonphysics.client.render.PaintedPortalRenderer;
import com.toonphysics.client.render.RugPullBlockRenderer;
import com.toonphysics.core.CartoonMath;
import com.toonphysics.core.EntityCartoonState;
import com.toonphysics.core.PaintedPortalPhysics;
import com.toonphysics.core.PocketPhysicsMode;
import com.toonphysics.item.GiantMalletItem;
import com.toonphysics.network.AbilityActionC2SPacket;
import com.toonphysics.network.ToonNetwork;
import com.toonphysics.registry.ModEntities;
import com.toonphysics.registry.ModParticles;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.event.RenderBlockScreenEffectEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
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
        forgeBus.addListener(ToonClientEvents::onComputeFov);
        forgeBus.addListener(ToonClientEvents::onRenderHand);
        forgeBus.addListener(ToonClientEvents::onRenderLevelStage);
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
        EntityCartoonState st = ClientCartoonState.getOrCreate(p.getId());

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

        boolean sprinting = p.isSprinting() && !p.isInWater() && !p.getAbilities().flying;
        if (sprinting) {
            if (!st.wasSprinting && p.onGround()) {
                // Crisp client-predicted roadrunner peel-out surge!
                Vec3 fwd = p.getLookAngle().multiply(1, 0, 1);
                if (fwd.lengthSqr() > 1e-4) {
                    p.setDeltaMovement(p.getDeltaMovement().add(fwd.normalize().scale(0.32)));
                }
                st.peelOutTicks = 4;
            }
            st.wheelSpinTicks = Math.max(st.wheelSpinTicks, 4);
        }
        st.wasSprinting = sprinting;

        // Zero-latency client-predicted Coyote-Time ledge walk-off!
        if (p.onGround() || p.isInWater() || p.onClimbable() || p.getAbilities().flying) {
            st.coyoteTriggered = false;
            if (p.onGround()) st.groundCoyoteGrace = 4;
        } else {
            if (st.groundCoyoteGrace > 0) st.groundCoyoteGrace--;
            boolean jumping = p.input != null && p.input.jumping;
            if (st.wasOnGround && !st.coyoteTriggered && !jumping && !p.isCrouching()
                    && p.getDeltaMovement().y <= 0.06 && hasDropBelowClient(p.level(), p.blockPosition(), 2)) {
                st.coyoteTriggered = true;
                st.coyoteTicksLeft = 18 + st.activePocketMode.extraCoyoteTicks;
                st.wheelSpinTicks = Math.max(st.wheelSpinTicks, st.coyoteTicksLeft + 4);
                ToonNetwork.CHANNEL.sendToServer(new AbilityActionC2SPacket(AbilityActionC2SPacket.COYOTE_START));
            }
        }

        // Keep horizontal speed intact during coyote hang so you actually sprint 2-3 blocks out into thin air!
        if (st.coyoteTicksLeft > 0) {
            st.coyoteTicksLeft--;
            Vec3 v = p.getDeltaMovement();
            p.setDeltaMovement(v.x, Math.sin(p.tickCount * 1.1) * 0.018, v.z);
        } else if (st.coyoteGulpTicks > 0) {
            st.coyoteGulpTicks--;
            p.setDeltaMovement(0, 0, 0);
        } else if (st.airStompTicks < 0) {
            p.setDeltaMovement(0, 0.02, 0);
        } else if (st.activePocketMode != PocketPhysicsMode.NORMAL && !p.getAbilities().flying && !p.onGround()) {
            double counter = 0.08 * (1.0 - st.activePocketMode.gravityScale);
            p.setDeltaMovement(p.getDeltaMovement().add(0, counter, 0));
        }

        if (st.activePocketMode != PocketPhysicsMode.NORMAL && st.activePocketMode.speedScale > 1.01F && p.onGround()) {
            float boost = (st.activePocketMode.speedScale - 1.0F) * 0.065F;
            Vec3 v = p.getDeltaMovement();
            p.setDeltaMovement(v.x * (1.0 + boost), v.y, v.z * (1.0 + boost));
        }

        // Juicy immediate landing squash impulse
        if (!st.wasOnGround && p.onGround() && st.lastVy < -0.28) {
            st.impulseScale((float) st.lastVy * 6.5F, 0.42F);
        }

        // Speedlines & playful Dutch roll tilt in first person!
        Vec3 mv = p.getDeltaMovement();
        double hSpd = Math.hypot(mv.x, mv.z);
        float wantSpeed = (sprinting && hSpd > 0.22) || st.airStompTicks > 0 || mv.y > 0.85 || mv.y < -0.95 ? 1.0F : 0.0F;
        ClientCartoonState.speedlineAlpha += (wantSpeed - ClientCartoonState.speedlineAlpha) * 0.24F;

        float strafe = p.input != null ? p.input.leftImpulse : 0.0F;
        float wantRoll = sprinting ? (-strafe * 3.8F) : 0.0F;
        ClientCartoonState.dutchRoll += (wantRoll - ClientCartoonState.dutchRoll) * 0.22F;

        if (sprinting) {
            ClientCartoonState.fovTarget = Math.max(ClientCartoonState.fovTarget, 11.0F);
        } else if (st.airStompTicks > 0) {
            ClientCartoonState.fovTarget = Math.max(ClientCartoonState.fovTarget, 16.0F);
        } else if (p.isUsingItem() && p.getUseItem().getItem() instanceof GiantMalletItem) {
            float ch = CartoonMath.clamp(p.getTicksUsingItem() / (float) GiantMalletItem.MAX_CHARGE_TICKS, 0.0F, 1.0F);
            ClientCartoonState.fovTarget = -ch * 8.0F; // Dramatic zoom-in while charging GIGA-mallet!
        }

        st.wasOnGround = p.onGround();
        st.lastVy = mv.y;
    }

    private static boolean hasDropBelowClient(Level level, BlockPos pos, int minBlocks) {
        for (int i = 1; i <= minBlocks; i++) {
            if (!level.getBlockState(pos.below(i)).getCollisionShape(level, pos.below(i)).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static void onBlockScreenEffect(RenderBlockScreenEffectEvent e) {
        if (PaintedPortalPhysics.isInsideDoorway(e.getPlayer())) {
            e.setCanceled(true);
        }
    }

    private static void onCameraAngles(ViewportEvent.ComputeCameraAngles e) {
        float roll = e.getRoll() + ClientCartoonState.dutchRoll;
        float pitch = e.getPitch();
        if (ClientCartoonState.cameraKickTicks > 0) {
            float decay = ClientCartoonState.cameraKickTicks / 8.0F;
            float amp = ClientCartoonState.cameraKickIntensity * decay;
            double t = e.getPartialTick() + ClientCartoonState.cameraKickTicks * 1.9;
            roll += (float) Math.sin(t * 9.5) * amp * 5.8F;
            pitch += (float) Math.cos(t * 8.0) * amp * 4.2F;
        }
        e.setRoll(roll);
        e.setPitch(pitch);
    }

    private static void onComputeFov(ViewportEvent.ComputeFov e) {
        if (!e.usedConfiguredFov()) return;
        double fov = e.getFOV() + ClientCartoonState.fovOffset;
        e.setFOV(CartoonMath.clamp(fov, 35.0, 130.0));
    }

    /** First-person exaggerated mallet wind-up, charge tremble, slam heave & bouncy walk bob! */
    private static void onRenderHand(RenderHandEvent e) {
        if (e.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(e.getItemStack().getItem() instanceof GiantMalletItem)) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) return;
        PoseStack ps = e.getPoseStack();
        EntityCartoonState st = ClientCartoonState.peek(p.getId());
        float pt = e.getPartialTick();

        if (p.isUsingItem()) {
            float ch = CartoonMath.clamp((p.getTicksUsingItem() + pt) / (float) GiantMalletItem.MAX_CHARGE_TICKS, 0.0F, 1.0F);
            ps.translate(-0.18F * ch, 0.36F * ch, 0.14F * ch);
            ps.mulPose(Axis.XP.rotationDegrees(-22.0F * ch));
            ps.mulPose(Axis.ZP.rotationDegrees(16.0F * ch));
        } else if (st != null && st.malletSlamTicks > 0) {
            float u = CartoonMath.clamp(1.0F - ((st.malletSlamTicks - pt) / 12.0F), 0.0F, 1.0F);
            if (u < 0.38F) {
                float w = u / 0.38F;
                ps.translate(-0.22F * w, 0.42F * w, 0.18F * w);
            } else if (u < 0.70F) {
                float s = (u - 0.38F) / 0.32F;
                ps.translate(-0.34F * (1.0F - s * 0.4F), -0.32F * s, -0.45F * s);
            }
        } else if (st != null && st.malletWhackTicks > 0) {
            float u = CartoonMath.clamp(1.0F - ((st.malletWhackTicks - pt) / 8.0F), 0.0F, 1.0F);
            float sweep = u < 0.35F ? (u / 0.35F) : (1.0F - (u - 0.35F) / 0.65F);
            ps.translate(-0.78F * sweep, 0.06F * sweep, -0.28F * sweep);
            ps.mulPose(Axis.YP.rotationDegrees(58.0F * sweep));
        }
    }

    private static void onRenderLevelStage(RenderLevelStageEvent e) {
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            ComicPopManager.renderAll(e.getPoseStack(), e.getCamera(), e.getPartialTick());
        }
    }

    private static void onRenderGui(RenderGuiEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.options.hideGui) return;
        GuiGraphics g = e.getGuiGraphics();
        int w = e.getWindow().getGuiScaledWidth();
        int h = e.getWindow().getGuiScaledHeight();

        // 1. Crisp radial anime/cartoon speedlines around screen edges when blazing fast!
        if (ClientCartoonState.speedlineAlpha > 0.05F) {
            drawSpeedlines(g, w, h, p.tickCount, ClientCartoonState.speedlineAlpha);
        }

        // 2. Brief crisp comic radial white/gold impact border flash on big slams!
        if (ClientCartoonState.flashTicks > 0) {
            int a = Math.min(115, ClientCartoonState.flashTicks * 38);
            int col = (a << 24) | 0xFFF7D6;
            int t = 10 + ClientCartoonState.flashTicks * 4;
            g.fill(0, 0, w, t, col);
            g.fill(0, h - t, w, h, col);
            g.fill(0, t, t, h - t, col);
            g.fill(w - t, t, w, h - t, col);
        }

        // 3. Giant Mallet hold-to-charge meter right below crosshair!
        if (p.isUsingItem() && p.getUseItem().getItem() instanceof GiantMalletItem) {
            float ch = CartoonMath.clamp(p.getTicksUsingItem() / (float) GiantMalletItem.MAX_CHARGE_TICKS, 0.0F, 1.0F);
            int bw = 72, bh = 7;
            int bx = (w - bw) / 2, by = h / 2 + 16;
            g.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, 0xEE141218);
            g.fill(bx, by, bx + bw, by + bh, 0xAA2B303A);
            int fillCol = ch >= 0.96F ? ((p.tickCount % 4 < 2) ? 0xFFFF3B30 : 0xFFFFE033) : 0xFFFFC11E;
            g.fill(bx, by, bx + Math.round(bw * ch), by + bh, fillCol);
            if (ch >= 0.96F) {
                g.drawCenteredString(mc.font, "GIGA!", w / 2, by + 10, 0xFFFFE033);
            }
        }

        if (!ClientCartoonState.globalProfile.showHudHints) return;
        EntityCartoonState st = ClientCartoonState.peek(p.getId());

        // 4. Compact 4-tile ability keybind bar with live cooldown bars (bottom-left)
        int x = 8;
        int y = h - 22;
        x = drawKeyTile(g, mc, x, y, "R", "Mallet", st == null ? 0 : st.slamCooldown, 16, 0xFFE52B2B);
        x = drawKeyTile(g, mc, x, y, "G", "Rug Pull", st == null ? 0 : st.rugPullCooldown, 36, 0xFFFFC11E);
        String zLbl = p.onGround() ? (st != null && st.boingChain > 0 ? "Boing x" + Math.min(3, st.boingChain + 1) : "Boing") : "Stomp";
        x = drawKeyTile(g, mc, x, y, "Z", zLbl, st == null ? 0 : st.boingCooldown, 10, 0xFF38BDF8);
        drawKeyTile(g, mc, x, y, "K", "Studio", 0, 1, 0xFF22C55E);

        if (st != null && st.activePocketMode != PocketPhysicsMode.NORMAL) {
            String zone = "Studio: " + st.activePocketMode.label + "  (Sneak+Click exit to switch)";
            int zw = mc.font.width(zone) + 12;
            g.fill(8, y - 16, 8 + zw, y - 3, 0xDD1D4ED8);
            g.renderOutline(8, y - 16, zw, 13, 0xFF141218);
            g.drawString(mc.font, zone, 14, y - 13, 0xFFFFFFFF, false);
        }
    }

    private static int drawKeyTile(GuiGraphics g, Minecraft mc, int x, int y,
                                   String key, String label, int cd, int cdMax, int accent) {
        String text = key + " " + label;
        int tw = mc.font.width(text) + 10;
        g.fill(x, y, x + tw, y + 14, 0xCC141218);
        if (cd > 0 && cdMax > 0) {
            float frac = CartoonMath.clamp((float) cd / cdMax, 0.0F, 1.0F);
            g.fill(x, y + 11, x + Math.round(tw * frac), y + 14, 0xAA64748B);
        } else {
            g.fill(x, y + 12, x + tw, y + 14, accent);
        }
        g.drawString(mc.font, key, x + 5, y + 3, accent, false);
        g.drawString(mc.font, label, x + 5 + mc.font.width(key + " "), y + 3, cd > 0 ? 0xFF94A3B8 : 0xFFFFF8E8, false);
        return x + tw + 4;
    }

    private static void drawSpeedlines(GuiGraphics g, int w, int h, int tick, float alpha) {
        int a = (int) (CartoonMath.clamp(alpha, 0.0F, 1.0F) * 145.0F);
        int col = (a << 24) | 0xFFFDF5;
        int lines = 16;
        for (int i = 0; i < lines; i++) {
            double ang = (Math.PI * 2.0 * i) / lines + (tick % 3) * 0.13;
            float cx = w * 0.5F, cy = h * 0.5F;
            float rx = w * 0.54F, ry = h * 0.54F;
            float inner = ((i + tick) % 2 == 0) ? 0.68F : 0.78F;
            int x0 = (int) (cx + Math.cos(ang) * rx * inner);
            int y0 = (int) (cy + Math.sin(ang) * ry * inner);
            int x1 = (int) (cx + Math.cos(ang) * rx);
            int y1 = (int) (cy + Math.sin(ang) * ry);
            // Draw crisp 5-step tapering comic streak
            for (int s = 0; s < 5; s++) {
                float u = s / 5.0F;
                int px = (int) CartoonMath.lerp(x0, x1, u);
                int py = (int) CartoonMath.lerp(y0, y1, u);
                int sz = 1 + (s >= 3 ? 1 : 0);
                g.fill(px - sz, py - sz, px + sz + 1, py + sz + 1, col);
            }
        }
    }

    private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut e) {
        ClientCartoonState.clear();
        PaintedPortalPhysics.clearAll();
    }
}
