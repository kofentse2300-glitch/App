package com.miraculousmod.client;

import com.miraculousmod.MiraculousMod;
import com.miraculousmod.client.vfx.ClientVfxManager;
import com.miraculousmod.client.vfx.MiraculousVfxRenderer;
import com.miraculousmod.core.MiraculousType;
import com.miraculousmod.network.C2SAbilityPacket;
import com.miraculousmod.network.C2STransformPacket;
import com.miraculousmod.network.ModNetwork;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MiraculousMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientEvents {
    private static boolean wasJumpDown = false;
    private static CameraType savedCameraType = null;
    private static boolean inCutsceneCamera = false;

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
                ClientVfxManager.clear();
                MiraculousPlayerAnimator.clearCache();
            }
            savedCameraType = null;
            inCutsceneCamera = false;
            wasJumpDown = false;
            return;
        }

        // Switch cleanly to front third-person during full transformation cutscene, then restore!
        if (ClientState.isFullTransformCutscene()) {
            if (!inCutsceneCamera) {
                savedCameraType = mc.options.getCameraType();
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                inCutsceneCamera = true;
            }
        } else if (inCutsceneCamera) {
            if (savedCameraType != null) mc.options.setCameraType(savedCameraType);
            savedCameraType = null;
            inCutsceneCamera = false;
        }

        // Keybindings (C, R, Z, G)
        if (mc.screen == null) {
            while (ModKeyMappings.TRANSFORM.consumeClick()) {
                ModNetwork.sendToServer(new C2STransformPacket());
            }
            while (ModKeyMappings.ABILITY_R.consumeClick()) {
                ModNetwork.sendToServer(new C2SAbilityPacket(C2SAbilityPacket.SLOT_R));
            }
            while (ModKeyMappings.ABILITY_Z.consumeClick()) {
                ModNetwork.sendToServer(new C2SAbilityPacket(C2SAbilityPacket.SLOT_Z));
            }
            while (ModKeyMappings.ABILITY_G.consumeClick()) {
                ModNetwork.sendToServer(new C2SAbilityPacket(C2SAbilityPacket.SLOT_G));
            }

            // Air-jump / wall-kick & Bee/Butterfly hover pulse
            boolean jumpDown = mc.options.keyJump.isDown();
            if (ClientState.activeType != null && !ClientState.isFullTransformCutscene()) {
                if (jumpDown && !wasJumpDown && !player.onGround() && !player.isInWater()) {
                    ModNetwork.sendToServer(new C2SAbilityPacket(C2SAbilityPacket.ACTION_AIR_JUMP));
                }
                if (jumpDown && !player.onGround() && (ClientState.activeType == MiraculousType.BEE || ClientState.activeType == MiraculousType.BUTTERFLY)) {
                    ModNetwork.sendToServer(new C2SAbilityPacket(C2SAbilityPacket.ACTION_HOVER_PULSE));
                }
            }
            wasJumpDown = jumpDown;
        }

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
            } else if (acp.isSprinting() || horizSpeed > 0.032) {
                MiraculousPlayerAnimator.updateLocomotion(acp, type.getRunAnim());
            } else {
                MiraculousPlayerAnimator.updateLocomotion(acp, null);
            }
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (ClientState.isFullTransformCutscene()) {
            float progress = 1.0f - ((float) ClientState.cutsceneTicks - (float) event.getPartialTick()) / ClientState.cutsceneTotal;
            progress = Mth.clamp(progress, 0f, 1f);
            // ComputeCameraAngles rotates the camera in place after THIRD_PERSON_FRONT positions it.
            // Keep the hero framed dead-center with dramatic sway, slight low-angle tilt, and Dutch roll.
            float yawSway = Mth.sin(progress * Mth.PI * 2f) * 7.5f;
            float pitchTilt = -5.5f + Mth.sin(progress * Mth.PI * 1.5f) * 4.5f;
            float roll = Mth.sin(progress * Mth.PI * 3f) * 3.8f;
            event.setYaw(event.getYaw() + yawSway);
            event.setPitch(Mth.clamp(event.getPitch() + pitchTilt, -38f, 38f));
            event.setRoll(roll);
            return;
        }
        if (ClientState.shakeTicks > 0 && ClientState.shakeIntensity > 0.01f) {
            float decay = (float) ClientState.shakeTicks / ClientState.shakeMaxTicks;
            float amp = ClientState.shakeIntensity * decay;
            double t = (Minecraft.getInstance().level != null ? Minecraft.getInstance().level.getGameTime() : 0) + event.getPartialTick();
            event.setYaw(event.getYaw() + (float) Math.sin(t * 2.9) * amp);
            event.setPitch(event.getPitch() + (float) Math.cos(t * 3.7) * amp * 0.7f);
            event.setRoll(event.getRoll() + (float) Math.sin(t * 4.3) * amp * 0.5f);
        }
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        if (ClientState.isFullTransformCutscene()) {
            float progress = 1.0f - (float) ClientState.cutsceneTicks / ClientState.cutsceneTotal;
            // Dramatic zoom-in during reveal, crisp hero-pose punch-out at 0.75
            float punch = progress < 0.72f ? -12f * Mth.sin((progress / 0.72f) * Mth.PI * 0.5f)
                : 10f * Mth.sin(((progress - 0.72f) / 0.28f) * Mth.PI);
            event.setFOV(event.getFOV() + punch);
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            MiraculousVfxRenderer.renderAll(event.getPoseStack(), event.getPartialTick());
        }
    }
}
