package com.webslinger.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.webslinger.WebSlingerMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * First-person "Spider-Man" head and body motion:
 *  - camera roll into the swing and pitch sway from vertical speed,
 *  - FOV stretch with speed, a jerk when the web fires/releases, a dip on hard landings,
 *  - arms raised toward the web line plus wrist-flick recoil when shooting.
 * All values are smoothed per tick and interpolated per frame, so it stays smooth at any FPS.
 */
@Mod.EventBusSubscriber(modid = WebSlingerMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class CameraEffects {
    private CameraEffects() {}

    private static float roll, rollO, pitch, pitchO, fov, fovO, hand, handO, recoil, recoilO, kick, kickO;
    private static double lastVy;
    private static boolean wasGround = true;

    public static void kick(float pitchDegrees) { kick += pitchDegrees; }
    public static void fireRecoil() { recoil = 1.0F; }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        rollO = roll; pitchO = pitch; fovO = fov; handO = hand; recoilO = recoil; kickO = kick;

        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) { roll = pitch = fov = hand = recoil = kick = 0.0F; return; }

        boolean cam = ClientConfig.CAMERA_EFFECTS.get();
        float strength = ClientConfig.cameraStrength();
        boolean swinging = ClientSwingHandler.isSwinging();
        boolean zipping = ClientSwingHandler.isZipping();
        boolean active = swinging || zipping;

        Vec3 v = p.getDeltaMovement();
        double yaw = Math.toRadians(p.getYRot());
        double lateral = v.x * -Math.cos(yaw) + v.z * -Math.sin(yaw);   // + = moving to the right
        double speed = v.length();

        float tRoll = (cam && active) ? (float) Mth.clamp(lateral * 30.0, -14.0, 14.0) * strength : 0.0F;
        float tPitch = (cam && active) ? (float) Mth.clamp(-v.y * 3.5, -5.0, 5.0) * strength : 0.0F;
        boolean fast = speed > 0.7 && (active || !p.onGround());
        float tFov = (cam && fast) ? (float) Mth.clamp((speed - 0.5) * 22.0, 0.0, 24.0) * strength : 0.0F;
        roll += (tRoll - roll) * 0.18F;
        pitch += (tPitch - pitch) * 0.15F;
        fov += (tFov - fov) * 0.12F;
        kick *= 0.72F;
        recoil *= 0.62F;

        float tHand = 0.0F;
        if (ClientConfig.HAND_ANIMATION.get()) {
            tHand = swinging ? 1.0F : zipping ? 0.85F : ClientSwingHandler.isClinging() ? 0.45F : 0.0F;
        }
        hand += (tHand - hand) * 0.25F;

        boolean ground = p.onGround();
        if (cam && ground && !wasGround && lastVy < -0.55) {
            kick += (float) Mth.clamp(-lastVy * 5.0, 2.0, 9.0) * strength;   // landing impact
        }
        wasGround = ground;
        lastVy = v.y;
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles e) {
        float t = (float) e.getPartialTick();
        float r = Mth.lerp(t, rollO, roll);
        float pt = Mth.lerp(t, pitchO, pitch) + Mth.lerp(t, kickO, kick);
        if (r == 0.0F && pt == 0.0F) return;
        e.setRoll(e.getRoll() + r);
        e.setPitch(e.getPitch() + pt);
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov e) {
        if (!e.usedConfiguredFov()) return;
        float f = Mth.lerp((float) e.getPartialTick(), fovO, fov);
        if (f > 0.01F) e.setFOV(e.getFOV() + f);
    }

    /**
     * The pose stack is shared by both hands for the frame and popped by vanilla afterwards, so we
     * transform once on the main-hand event and it applies to both arms (a symmetrical shooting pose).
     */
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent e) {
        if (e.getHand() != InteractionHand.MAIN_HAND) return;
        float t = e.getPartialTick();
        float a = Mth.lerp(t, handO, hand);
        float rc = Mth.lerp(t, recoilO, recoil);
        if (a < 0.002F && rc < 0.002F) return;

        PoseStack ps = e.getPoseStack();
        ps.translate(0.12F * a, 0.30F * a, -0.10F * a + 0.10F * rc);
        ps.mulPose(Axis.XP.rotationDegrees(-32.0F * a + 12.0F * rc));
        ps.mulPose(Axis.ZP.rotationDegrees(-10.0F * a));
        if (a > 0.1F) {
            LocalPlayer p = Minecraft.getInstance().player;
            if (p != null) {
                ps.mulPose(Axis.ZP.rotationDegrees((float) Math.sin((p.tickCount + t) * 0.3) * 1.2F * a));
            }
        }
    }
}
