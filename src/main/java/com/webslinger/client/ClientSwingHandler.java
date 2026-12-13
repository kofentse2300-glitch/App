package com.webslinger.client;

import com.webslinger.SuitUtil;
import com.webslinger.WebSlingerMod;
import com.webslinger.network.AbilityPacket;
import com.webslinger.network.ModNetwork;
import com.webslinger.network.SwingPacket;
import com.webslinger.physics.SwingPhysics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

/**
 * The local player's movement abilities: web swinging (R), web zip (V) and wall cling (Shift on a wall
 * while wearing the suit). Runs on the client because player movement is client-authoritative.
 */
@Mod.EventBusSubscriber(modid = WebSlingerMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientSwingHandler {
    private ClientSwingHandler() {}

    private static final double MAX_RANGE = 48.0;
    private static final double ZIP_RANGE = 48.0;
    private static final double ZIP_SPEED = 1.9;
    private static final double BODY_Y = 0.9;

    private static boolean swinging;
    private static boolean swingKeyDown;
    private static Vec3 anchor = Vec3.ZERO;
    private static double ropeLen;
    private static int groundTicks, sinceWrap, sinceStart, rePathTicks;

    private static int zipTicks, zipCooldown;
    private static Vec3 zipTarget = Vec3.ZERO;

    private static boolean clinging;

    private static final SwingPhysics.Out OUT = new SwingPhysics.Out();

    // ---------- state for renderers / camera ----------
    public static boolean isSwinging() { return swinging; }
    public static boolean isZipping() { return zipTicks > 0; }
    public static boolean isClinging() { return clinging; }
    public static Vec3 anchor() { return anchor; }
    public static Vec3 zipTarget() { return zipTarget; }

    public static void forceStopFromServer() {
        if (swinging && sinceStart > 10) {
            swinging = false;
        }
    }

    public static void reset() {
        swinging = false; swingKeyDown = false; zipTicks = 0; clinging = false;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
        reset();
        ClientSwingData.clear();
    }

    // ---------- input ----------
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) { reset(); return; }

        boolean canAct = mc.screen == null && !mc.isPaused() && p.isAlive() && !p.isSpectator();
        if (zipCooldown > 0) zipCooldown--;

        boolean down = Keys.SWING.isDown();
        if (canAct && down && !swingKeyDown && !swinging) startSwing(p);
        if ((!down || !canAct) && swinging) stopSwing(p, true);
        swingKeyDown = down;

        while (Keys.ZIP.consumeClick()) { if (canAct) startZip(p); }
        while (Keys.BALL.consumeClick()) {
            if (canAct && SuitUtil.canSling(p)) {
                ModNetwork.CHANNEL.sendToServer(new AbilityPacket(AbilityPacket.WEB_BALL));
                CameraEffects.fireRecoil();
            }
        }
        while (Keys.SENSE.consumeClick()) {
            if (canAct && SuitUtil.canSling(p)) {
                ModNetwork.CHANNEL.sendToServer(new AbilityPacket(AbilityPacket.SPIDER_SENSE));
                CameraEffects.kick(-2.0F);
            }
        }
    }

    // ---------- per-tick movement (runs after vanilla movement for this tick) ----------
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.side != LogicalSide.CLIENT) return;
        Minecraft mc = Minecraft.getInstance();
        if (e.player != mc.player || mc.player == null) return;
        LocalPlayer p = mc.player;

        if (swinging) tickSwing(p);
        else if (zipTicks > 0) tickZip(p);
        tickCling(p);
    }

    // ---------- swinging ----------
    private static Vec3 center(LocalPlayer p) {
        return new Vec3(p.getX(), p.getY() + BODY_Y, p.getZ());
    }

    private static Vec3 viewVector(float pitchDeg, float yawDeg) {
        float f = pitchDeg * ((float) Math.PI / 180F);
        float f1 = -yawDeg * ((float) Math.PI / 180F);
        float f2 = Mth.cos(f1), f3 = Mth.sin(f1), f4 = Mth.cos(f), f5 = Mth.sin(f);
        return new Vec3(f3 * f4, -f5, f2 * f4);
    }

    /** Auto-aim: try the crosshair first, then progressively more upward rays, accept the first anchor above us. */
    private static Vec3 findAnchor(LocalPlayer p) {
        Vec3 eye = p.getEyePosition();
        float[] offsets = {0F, -10F, -20F, -32F, -45F};
        for (float off : offsets) {
            float pitch = Mth.clamp(p.getXRot() + off, -89F, 89F);
            Vec3 end = eye.add(viewVector(pitch, p.getYRot()).scale(MAX_RANGE));
            BlockHitResult hit = p.level().clip(new ClipContext(eye, end,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            if (hit.getType() != HitResult.Type.BLOCK) continue;
            Vec3 loc = hit.getLocation();
            if (loc.distanceTo(eye) < 4.0) continue;
            if (loc.y < eye.y + 1.5) continue;
            return loc;
        }
        return null;
    }

    private static void startSwing(LocalPlayer p) {
        if (!SuitUtil.canSling(p)) {
            p.displayClientMessage(Component.translatable("msg.webslinger.no_shooters"), true);
            return;
        }
        if (p.isInWaterOrBubble() || p.isPassenger() || p.isFallFlying() || p.getAbilities().flying) return;
        Vec3 hit = findAnchor(p);
        if (hit == null) {
            p.displayClientMessage(Component.translatable("msg.webslinger.no_anchor"), true);
            return;
        }
        zipTicks = 0;
        anchor = hit;
        ropeLen = Math.max(SwingPhysics.MIN_LEN, center(p).distanceTo(anchor));
        swinging = true;
        groundTicks = 0; sinceWrap = 0; sinceStart = 0;
        if (p.onGround()) {
            Vec3 v = p.getDeltaMovement();
            p.setDeltaMovement(v.x, Math.max(v.y, 0.30), v.z); // little hop so we leave the ground
        }
        p.fallDistance = 0.0F;
        ModNetwork.CHANNEL.sendToServer(new SwingPacket(true, anchor.x, anchor.y, anchor.z));
        shootEffects(p);
    }

    private static void shootEffects(LocalPlayer p) {
        CameraEffects.fireRecoil();
        CameraEffects.kick(-3.0F);
        p.level().playLocalSound(p.getX(), p.getY(), p.getZ(), SoundEvents.CROSSBOW_SHOOT,
                SoundSource.PLAYERS, 0.5F, 1.8F, false);
    }

    private static void stopSwing(LocalPlayer p, boolean boost) {
        if (!swinging) return;
        swinging = false;
        Vec3 v = p.getDeltaMovement();
        if (boost && v.length() > 0.45) {
            // Letting go at the bottom/upswing of the arc flings you onward, like in the films.
            double up = v.y > 0 ? 0.10 : 0.0;
            p.setDeltaMovement(v.x * 1.10, v.y * 1.10 + up, v.z * 1.10);
        }
        ModNetwork.CHANNEL.sendToServer(new SwingPacket(false, 0, 0, 0));
        CameraEffects.kick(2.0F);
    }

    private static void tickSwing(LocalPlayer p) {
        sinceStart++;
        if (!p.isAlive() || p.isInWaterOrBubble() || p.isPassenger() || p.isFallFlying() || p.getAbilities().flying) {
            stopSwing(p, false);
            return;
        }
        if (p.onGround()) {
            if (++groundTicks > 8) { stopSwing(p, false); return; }
        } else {
            groundTicks = 0;
        }

        Vec3 v = p.getDeltaMovement();
        double yaw = Math.toRadians(p.getYRot());
        double fwd = p.input.forwardImpulse, left = p.input.leftImpulse;
        double wishX = -Math.sin(yaw) * fwd + Math.cos(yaw) * left;
        double wishZ = Math.cos(yaw) * fwd + Math.sin(yaw) * left;

        SwingPhysics.step(p.getX(), p.getY() + BODY_Y, p.getZ(), v.x, v.y, v.z,
                anchor.x, anchor.y, anchor.z, ropeLen, wishX, wishZ,
                p.input.jumping, p.input.shiftKeyDown, OUT);
        ropeLen = OUT.len;
        if (OUT.cx != 0.0 || OUT.cy != 0.0 || OUT.cz != 0.0) {
            p.move(MoverType.SELF, new Vec3(OUT.cx, OUT.cy, OUT.cz));
        }
        p.setDeltaMovement(OUT.vx, OUT.vy, OUT.vz);
        p.fallDistance = 0.0F;

        if (++sinceWrap >= 4) { sinceWrap = 0; wrapRope(p); }
    }

    /** If a corner is between us and the anchor, the web wraps around it and the corner becomes the new anchor. */
    private static void wrapRope(LocalPlayer p) {
        if (!swinging) return;
        Vec3 c = center(p);
        Vec3 dir = anchor.subtract(c);
        double d = dir.length();
        if (d < 2.0) return;
        Vec3 to = anchor.subtract(dir.scale(0.25 / d));
        BlockHitResult hit = p.level().clip(new ClipContext(c, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (hit.getType() != HitResult.Type.BLOCK) return;
        Vec3 loc = hit.getLocation();
        if (loc.distanceTo(c) < 1.0) return;
        Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
        Vec3 newAnchor = loc.add(normal.scale(0.08));
        double newLen = c.distanceTo(newAnchor);
        if (newLen < SwingPhysics.MIN_LEN) { stopSwing(p, true); return; }
        anchor = newAnchor;
        ropeLen = newLen;
        ModNetwork.CHANNEL.sendToServer(new SwingPacket(true, anchor.x, anchor.y, anchor.z));
    }

    // ---------- web zip ----------
    private static void startZip(LocalPlayer p) {
        if (zipCooldown > 0 || zipTicks > 0) return;
        if (!SuitUtil.canSling(p)) {
            p.displayClientMessage(Component.translatable("msg.webslinger.no_shooters"), true);
            return;
        }
        if (p.isInWaterOrBubble() || p.isPassenger() || p.isFallFlying() || p.getAbilities().flying) return;
        Vec3 eye = p.getEyePosition();
        Vec3 dir = p.getViewVector(1.0F);
        BlockHitResult hit = p.level().clip(new ClipContext(eye, eye.add(dir.scale(ZIP_RANGE)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (hit.getType() != HitResult.Type.BLOCK || hit.getLocation().distanceTo(eye) < 3.0) {
            p.displayClientMessage(Component.translatable("msg.webslinger.no_anchor"), true);
            return;
        }
        if (swinging) stopSwing(p, false);
        zipTarget = hit.getLocation();
        zipTicks = 18;
        zipCooldown = 24;
        ModNetwork.CHANNEL.sendToServer(new AbilityPacket(AbilityPacket.ZIP));
        shootEffects(p);
    }

    private static void tickZip(LocalPlayer p) {
        Vec3 c = center(p);
        Vec3 d = zipTarget.subtract(c);
        double dist = d.length();
        Vec3 v = p.getDeltaMovement();
        if (dist < 2.4 || --zipTicks <= 0 || p.isInWaterOrBubble()) {
            // Arrive with a pop so you can vault onto the ledge you zipped to.
            if (dist < 3.5) p.setDeltaMovement(v.x * 0.5, 0.45, v.z * 0.5);
            zipTicks = 0;
            return;
        }
        Vec3 want = d.scale(ZIP_SPEED / dist);
        p.setDeltaMovement(v.lerp(want, 0.4));
        p.fallDistance = 0.0F;
    }

    // ---------- wall cling (suit only): Shift against a wall ----------
    private static void tickCling(LocalPlayer p) {
        clinging = false;
        if (swinging || zipTicks > 0) return;
        if (!SuitUtil.wearingSuit(p) || !p.isShiftKeyDown()) return;
        if (p.getAbilities().flying || p.isInWaterOrBubble() || p.isPassenger() || p.isFallFlying()) return;

        boolean nearWall = !p.level().noCollision(p, p.getBoundingBox().inflate(0.12, -0.05, 0.12));
        Vec3 v = p.getDeltaMovement();
        if (p.horizontalCollision && p.input.forwardImpulse > 0) {
            clinging = true;
            p.setDeltaMovement(v.x * 0.5, 0.13, v.z * 0.5);          // crawl up
        } else if (!p.onGround() && nearWall) {
            clinging = true;
            double y = p.input.forwardImpulse < 0 ? -0.13 : 0.0;     // hold, or slide down with S
            p.setDeltaMovement(v.x * 0.5, y, v.z * 0.5);
        }
        if (clinging) p.fallDistance = 0.0F;
    }
}
