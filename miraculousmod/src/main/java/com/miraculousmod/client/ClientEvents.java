package com.miraculousmod.client;

import com.miraculousmod.MiraculousMod;
import com.miraculousmod.client.vfx.ClientVfxManager;
import com.miraculousmod.client.vfx.MiraculousVfxRenderer;
import com.miraculousmod.core.MiraculousType;
import com.miraculousmod.network.C2SAbilityPacket;
import com.miraculousmod.network.C2STransformPacket;
import com.miraculousmod.network.ModNetwork;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.lang.reflect.Method;

@Mod.EventBusSubscriber(modid = MiraculousMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientEvents {
    private static CameraType savedCameraType = null;
    private static boolean inCutsceneCamera = false;
    private static boolean camMethodChecked = false;
    private static Method camSetPosMethod = null;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        ClientState.tickClient();
        ClientVfxManager.tick();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            if (ClientState.activeType != null || ClientState.cutsceneTicks > 0 || savedCameraType != null) {
                ClientState.reset();
                ClientMovement.reset();
                ClientVfxManager.clear();
                MiraculousPlayerAnimator.clearCache();
            }
            savedCameraType = null;
            inCutsceneCamera = false;
            return;
        }

        // Switch cleanly to third-person during full transformation cutscene, then restore!
        if (ClientState.isFullTransformCutscene()) {
            if (!inCutsceneCamera) {
                savedCameraType = mc.options.getCameraType();
                ClientState.cutsceneBaseYaw = player.getYRot();
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                inCutsceneCamera = true;
            }
            // Allow pressing Space after tick 14 to snap straight to hero finish
            if (mc.screen == null && !ClientState.cutsceneSkipSent
                && ClientState.getCutsceneElapsed() >= MiraculousType.CUTSCENE_SKIP_TICK
                && mc.options.keyJump.isDown()) {
                ClientState.cutsceneSkipSent = true;
                ModNetwork.sendToServer(new C2SAbilityPacket(C2SAbilityPacket.ACTION_SKIP_CUTSCENE));
            }
        } else if (inCutsceneCamera) {
            if (savedCameraType != null) mc.options.setCameraType(savedCameraType);
            savedCameraType = null;
            inCutsceneCamera = false;
        }

        // Keybindings (C, Z, G — R is handled inside ClientMovement for hold-R sky-swing!)
        if (mc.screen == null) {
            while (ModKeyMappings.TRANSFORM.consumeClick()) {
                ModNetwork.sendToServer(new C2STransformPacket());
            }
            while (ModKeyMappings.ABILITY_Z.consumeClick()) {
                ModNetwork.sendToServer(new C2SAbilityPacket(C2SAbilityPacket.SLOT_Z));
            }
            while (ModKeyMappings.ABILITY_G.consumeClick()) {
                ModNetwork.sendToServer(new C2SAbilityPacket(C2SAbilityPacket.SLOT_G));
            }
        }

        // Smooth client-authoritative movement & sky-swinging
        ClientMovement.tick(mc, player);

        // Drive unique PlayerAnimator locomotion loops for every visible transformed player
        for (AbstractClientPlayer acp : mc.level.players()) {
            MiraculousType type = (acp == player) ? ClientState.activeType : ClientState.getRemoteActive(acp.getId());
            if (type == null || (acp == player && ClientState.isFullTransformCutscene())) {
                MiraculousPlayerAnimator.updateLocomotion(acp, null);
                continue;
            }
            double horizSpeed = acp.getDeltaMovement().horizontalDistanceSqr();
            if (!acp.onGround() && !acp.isInWater() && !acp.isPassenger()) {
                MiraculousPlayerAnimator.updateLocomotion(acp, type.getAirAnim());
            } else if (acp.isSprinting() || horizSpeed > 0.025) {
                MiraculousPlayerAnimator.updateLocomotion(acp, type.getRunAnim());
            } else {
                MiraculousPlayerAnimator.updateLocomotion(acp, null);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        boolean isLocal = mc.player != null && event.getEntity().getId() == mc.player.getId();
        if (ClientState.isElementalBody(event.getEntity().getId(), isLocal)) {
            // Canon: Ryuko physically becomes Wind Dragon / Water Dragon!
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (ClientState.isFullTransformCutscene() && player != null && mc.level != null) {
            float pt = (float) event.getPartialTick();
            float p = 1.0f - ((float) ClientState.cutsceneTicks - pt) / ClientState.cutsceneTotal;
            p = Mth.clamp(p, 0f, 1f);

            // Multi-beat anime 360-degree orbiting choreography:
            // Beat 1 (0.00-0.22): Tight close-up circling near the jewel
            // Beat 2 (0.22-0.62): Sweeping wide 245-deg orbit rising during suit wrap spin
            // Beat 3 (0.62-0.78): Dramatic snap-in close-up on the mask wipe!
            // Beat 4 (0.78-1.00): Heroic low-angle pull-back wide shot!
            float orbitDeg, radius, yOff, roll;
            if (p < 0.22f) {
                float u = smooth(p / 0.22f);
                orbitDeg = Mth.lerp(u, -20f, 38f);
                radius = Mth.lerp(u, 2.35f, 1.95f);
                yOff = Mth.lerp(u, 0.20f, 0.34f);
                roll = Mth.lerp(u, -4f, 6f);
            } else if (p < 0.62f) {
                float u = smooth((p - 0.22f) / 0.40f);
                orbitDeg = Mth.lerp(u, 38f, 295f);
                radius = Mth.lerp(u, 1.95f, 4.15f);
                yOff = Mth.lerp(u, -0.10f, 0.90f);
                roll = Mth.sin(u * Mth.PI) * -9.5f;
            } else if (p < 0.78f) {
                float u = smooth((p - 0.62f) / 0.16f);
                orbitDeg = Mth.lerp(u, 295f, 354f);
                radius = Mth.lerp(u, 4.15f, 1.78f);
                yOff = Mth.lerp(u, 0.65f, 0.36f);
                roll = Mth.lerp(u, 8f, -5f);
            } else {
                float u = easeOut((p - 0.78f) / 0.22f);
                orbitDeg = Mth.lerp(u, 354f, 368f);
                radius = Mth.lerp(u, 1.78f, 4.55f);
                yOff = Mth.lerp(u, 0.36f, -0.45f);
                roll = Mth.lerp(u, -5f, 2.5f);
            }

            double px = Mth.lerp(pt, player.xo, player.getX());
            double py = Mth.lerp(pt, player.yo, player.getY());
            double pz = Mth.lerp(pt, player.zo, player.getZ());
            Vec3 target = new Vec3(px, py + 1.28, pz);

            // Start directly in front of player (baseYaw + 180? No: +Z is yaw 0, so sin(-yaw), cos(-yaw) is forward)
            double rad = Math.toRadians(ClientState.cutsceneBaseYaw + orbitDeg);
            double desiredX = target.x - Math.sin(rad) * radius;
            double desiredZ = target.z + Math.cos(rad) * radius;
            double desiredY = target.y + yOff;
            Vec3 desired = new Vec3(desiredX, desiredY, desiredZ);

            // Keep orbiting camera outside solid walls
            BlockHitResult clip = mc.level.clip(new ClipContext(target, desired, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
            Vec3 camPos = clip.getType() == HitResult.Type.BLOCK
                ? target.lerp(clip.getLocation(), 0.84)
                : desired;

            if (setCameraPosition(event.getCamera(), camPos.x, camPos.y, camPos.z)) {
                double dx = target.x - camPos.x;
                double dy = target.y - camPos.y;
                double dz = target.z - camPos.z;
                double horiz = Math.sqrt(dx * dx + dz * dz);
                float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
                float pitch = (float) Math.toDegrees(-Math.atan2(dy, Math.max(0.001, horiz)));
                event.setYaw(yaw);
                event.setPitch(Mth.clamp(pitch, -65f, 65f));
                event.setRoll(roll);
            } else {
                // Safe fallback sway if a fork altered Camera.setPosition
                event.setYaw(event.getYaw() + Mth.sin(p * Mth.PI * 2f) * 14f);
                event.setPitch(Mth.clamp(event.getPitch() - 8f + Mth.sin(p * Mth.PI * 2f) * 6f, -45f, 45f));
                event.setRoll(roll);
            }
            return;
        }

        if (ClientState.shakeTicks > 0 && ClientState.shakeIntensity > 0.01f) {
            float decay = (float) ClientState.shakeTicks / ClientState.shakeMaxTicks;
            float amp = ClientState.shakeIntensity * decay;
            double t = (mc.level != null ? mc.level.getGameTime() : 0) + event.getPartialTick();
            event.setYaw(event.getYaw() + (float) Math.sin(t * 2.9) * amp);
            event.setPitch(event.getPitch() + (float) Math.cos(t * 3.7) * amp * 0.7f);
            event.setRoll(event.getRoll() + (float) Math.sin(t * 4.3) * amp * 0.5f);
        }
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        if (ClientState.isFullTransformCutscene()) {
            float p = 1.0f - (float) ClientState.cutsceneTicks / ClientState.cutsceneTotal;
            float punch;
            if (p < 0.62f) {
                punch = -8f * Mth.sin((p / 0.62f) * Mth.PI);
            } else if (p < 0.78f) {
                punch = -15f; // Dramatic mask-wipe close-up squeeze
            } else {
                punch = 12f * Mth.sin(((p - 0.78f) / 0.22f) * Mth.PI); // Explosive hero pull-back snap!
            }
            event.setFOV(event.getFOV() + punch);
        } else if (ClientState.smoothSpeedFov > 0.1f) {
            event.setFOV(event.getFOV() + ClientState.smoothSpeedFov);
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            MiraculousVfxRenderer.renderAll(event.getPoseStack(), event.getPartialTick());
        }
    }

    private static boolean setCameraPosition(Camera cam, double x, double y, double z) {
        if (!camMethodChecked) {
            camMethodChecked = true;
            try {
                camSetPosMethod = ObfuscationReflectionHelper.findMethod(Camera.class, "m_90584_", double.class, double.class, double.class);
            } catch (Throwable ignored) {
                try {
                    Method m = Camera.class.getDeclaredMethod("setPosition", double.class, double.class, double.class);
                    m.setAccessible(true);
                    camSetPosMethod = m;
                } catch (Throwable t) {
                    MiraculousMod.LOGGER.debug("Could not bind Camera.setPosition: {}", t.getMessage());
                }
            }
        }
        if (camSetPosMethod == null) return false;
        try {
            camSetPosMethod.invoke(cam, x, y, z);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static float smooth(float t) {
        t = Mth.clamp(t, 0f, 1f);
        return t * t * (3f - 2f * t);
    }

    private static float easeOut(float t) {
        t = Mth.clamp(t, 0f, 1f);
        float u = 1f - t;
        return 1f - u * u * u;
    }
}
