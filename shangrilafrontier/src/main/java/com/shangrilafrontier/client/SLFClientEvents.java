package com.shangrilafrontier.client;

import com.shangrilafrontier.ShangriLaFrontierMod;
import com.shangrilafrontier.core.SLFRegion;
import com.shangrilafrontier.network.SLFNetwork;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Method;
import java.util.Comparator;
import java.util.List;

@Mod.EventBusSubscriber(modid = ShangriLaFrontierMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class SLFClientEvents {
    private static boolean camChecked = false;
    private static Method camSetPos = null;
    private static int ostTicker = 0;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        SLFClientState.tickVisuals();
        SLFCutsceneEngine.tick();

        // Smooth animation blend weights for running, walking, jumping, crouching
        float spd = (float) player.getDeltaMovement().horizontalDistance();
        float walkTgt = spd > 0.02f ? 1f : 0f;
        float sprintTgt = player.isSprinting() ? 1f : 0f;
        float crouchTgt = player.isCrouching() ? 1f : 0f;
        float airTgt = player.onGround() ? 0f : 1f;
        SLFClientState.animWalkBlend = Mth.lerp(0.20f, SLFClientState.animWalkBlend, walkTgt);
        SLFClientState.animSprintBlend = Mth.lerp(0.18f, SLFClientState.animSprintBlend, sprintTgt);
        SLFClientState.animCrouchBlend = Mth.lerp(0.22f, SLFClientState.animCrouchBlend, crouchTgt);
        SLFClientState.animAirBlend = Mth.lerp(0.24f, SLFClientState.animAirBlend, airTgt);
        SLFClientState.animPhase += 0.14f + spd * 1.4f;

        float fovTarget = player.isSprinting() ? 9.5f : (SLFClientState.animAirBlend * 3.5f);
        SLFClientState.smoothFov = Mth.lerp(0.12f, SLFClientState.smoothFov, fovTarget);

        // Region music theme switcher
        ostTicker++;
        if (ostTicker % 80 == 0 && !SLFCutsceneEngine.active) {
            SLFRegion reg = SLFRegion.at(player.getX(), player.getZ());
            SLFMusicEngine.setTheme(reg.musicThemeId);
        }

        // Keybinds
        if (SLFClientModEvents.KEY_SKILL_TREE.consumeClick()) {
            SLFSkillTreeScreen.open();
        }
        if (SLFClientModEvents.KEY_QUEST_LOG.consumeClick()) {
            SLFQuestLogScreen.open();
        }
        if (SLFClientModEvents.KEY_RPG_CAMERA.consumeClick()) {
            SLFClientState.rpgCameraEnabled = !SLFClientState.rpgCameraEnabled;
            mc.options.setCameraType(SLFClientState.rpgCameraEnabled ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON);
            player.displayClientMessage(Component.literal("\u00a7b[Camera] " + (SLFClientState.rpgCameraEnabled ? "RPG 3rd-Person ON" : "Standard Camera")), true);
        }
        if (SLFClientModEvents.KEY_ABILITY_R.consumeClick()) {
            SLFNetwork.CHANNEL.sendToServer(new SLFNetwork.UseAbilityC2S(1));
            SLFClientState.animSwingProgress = 1.0f;
        }
        if (SLFClientModEvents.KEY_ABILITY_G.consumeClick()) {
            SLFNetwork.CHANNEL.sendToServer(new SLFNetwork.UseAbilityC2S(2));
            SLFClientState.animSwingProgress = 1.0f;
        }
        if (SLFClientModEvents.KEY_ABILITY_Z.consumeClick()) {
            SLFNetwork.CHANNEL.sendToServer(new SLFNetwork.UseAbilityC2S(3));
        }
        if (SLFClientModEvents.KEY_ABILITY_C.consumeClick()) {
            SLFNetwork.CHANNEL.sendToServer(new SLFNetwork.UseAbilityC2S(4));
            SLFClientState.animSwingProgress = 1.0f;
        }
        if (SLFClientModEvents.KEY_LOCK_ON.consumeClick()) {
            cycleLockOn(player);
        }
        if (SLFClientModEvents.KEY_MUSIC.consumeClick()) {
            SLFMusicEngine.toggle();
            player.displayClientMessage(Component.literal("\u00a7b[OST] " + (SLFClientState.musicEnabled ? "Anime Soundtrack ON" : "Muted")), true);
        }
        if (SLFClientState.lockTarget != null && (!SLFClientState.lockTarget.isAlive() || player.distanceTo(SLFClientState.lockTarget) > 36f)) {
            SLFClientState.lockTarget = null;
        }
    }

    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        if (SLFCutsceneEngine.active && event.getAction() == GLFW.GLFW_PRESS) {
            if (event.getKey() == GLFW.GLFW_KEY_SPACE || event.getKey() == GLFW.GLFW_KEY_ENTER || event.getKey() == GLFW.GLFW_KEY_ESCAPE) {
                SLFCutsceneEngine.advance();
            }
        }
    }

    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        // Apply smooth lean, crouch coil, jump tuck, and combat twist on player pose
        float sprintLean = SLFClientState.animSprintBlend * 14f;
        float swingTwist = SLFClientState.animSwingProgress * (SLFClientState.animComboHand == 0 ? 18f : -18f);
        float crouchDrop = SLFClientState.animCrouchBlend * -0.14f;
        event.getPoseStack().translate(0, crouchDrop, 0);
        event.getPoseStack().mulPose(com.mojang.math.Axis.XP.rotationDegrees(sprintLean * 0.25f));
        event.getPoseStack().mulPose(com.mojang.math.Axis.YP.rotationDegrees(swingTwist));
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;

        float pt = (float) event.getPartialTick();
        if (SLFCutsceneEngine.active) {
            float p = SLFCutsceneEngine.getProgress();
            double angle = Math.toRadians(player.getYRot() + 145f + p * 85f);
            double dist = 5.4 - Math.sin(p * Math.PI) * 1.1;
            Vec3 focus = player.getEyePosition(pt).add(0, 0.2, 0);
            Vec3 cam = new Vec3(focus.x + Math.sin(angle) * dist, focus.y + 0.9 + Math.sin(p * Math.PI) * 0.7, focus.z - Math.cos(angle) * dist);
            if (setCameraPos(event.getCamera(), cam.x, cam.y, cam.z)) {
                aimAt(event, cam, focus);
                event.setRoll((float) Math.sin(p * Math.PI * 2.0) * 2.4f);
            }
            return;
        }

        if (SLFClientState.rpgCameraEnabled && mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK) {
            Vec3 focus = player.getEyePosition(pt).add(0, 0.22, 0);
            if (SLFClientState.lockTarget != null && SLFClientState.lockTarget.isAlive()) {
                focus = focus.lerp(SLFClientState.lockTarget.position().add(0, SLFClientState.lockTarget.getBbHeight() * 0.55, 0), 0.28);
            }
            float yaw = player.getViewYRot(pt);
            float pitch = player.getViewXRot(pt);
            double radY = Math.toRadians(yaw);
            double radP = Math.toRadians(pitch);
            // Over-the-shoulder RPG framing (back 3.8m, right 0.68m, up 0.35m)
            double backX = Math.sin(radY) * Math.cos(radP) * 3.8;
            double backY = Math.sin(radP) * 3.2 + 0.38;
            double backZ = -Math.cos(radY) * Math.cos(radP) * 3.8;
            double sideX = Math.cos(radY) * 0.68;
            double sideZ = Math.sin(radY) * 0.68;
            Vec3 desired = new Vec3(focus.x + backX + sideX, focus.y + backY, focus.z + backZ + sideZ);
            BlockHitResult hit = mc.level.clip(new ClipContext(focus, desired, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
            Vec3 finalPos = hit.getType() == HitResult.Type.BLOCK ? focus.lerp(hit.getLocation(), 0.85) : desired;
            if (setCameraPos(event.getCamera(), finalPos.x, finalPos.y, finalPos.z)) {
                aimAt(event, finalPos, focus);
            }
        }

        if (SLFClientState.cameraShake > 0.02f) {
            float sh = SLFClientState.cameraShake * 2.2f;
            event.setRoll(event.getRoll() + (float) Math.sin(System.nanoTime() * 0.00000005) * sh);
        }
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        if (SLFCutsceneEngine.active) {
            float p = SLFCutsceneEngine.getProgress();
            event.setFOV(event.getFOV() - 8f * (float) Math.sin(p * Math.PI));
        } else if (SLFClientState.smoothFov > 0.05f) {
            event.setFOV(event.getFOV() + SLFClientState.smoothFov);
        }
    }

    @SubscribeEvent
    public static void onHudOverlay(RenderGuiOverlayEvent.Post event) {
        SLFHudOverlay.render(event.getGuiGraphics(), event.getWindow().getGuiScaledWidth(), event.getWindow().getGuiScaledHeight());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        SLFClientState.clear();
        SLFCutsceneEngine.finish();
        SLFMusicEngine.stop();
    }

    private static void cycleLockOn(LocalPlayer player) {
        List<LivingEntity> list = player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(28.0),
            e -> e != player && e.isAlive() && e.getBbHeight() > 0.4f);
        list.sort(Comparator.comparingDouble(player::distanceToSqr));
        if (list.isEmpty()) {
            SLFClientState.lockTarget = null;
            return;
        }
        int idx = SLFClientState.lockTarget == null ? -1 : list.indexOf(SLFClientState.lockTarget);
        SLFClientState.lockTarget = list.get((idx + 1) % list.size());
    }

    private static void aimAt(ViewportEvent.ComputeCameraAngles event, Vec3 cam, Vec3 target) {
        double dx = target.x - cam.x;
        double dy = target.y - cam.y;
        double dz = target.z - cam.z;
        double h = Math.sqrt(dx * dx + dz * dz);
        event.setYaw((float) Math.toDegrees(Math.atan2(-dx, dz)));
        event.setPitch(Mth.clamp((float) Math.toDegrees(-Math.atan2(dy, Math.max(0.001, h))), -75f, 75f));
    }

    private static boolean setCameraPos(Camera cam, double x, double y, double z) {
        if (!camChecked) {
            camChecked = true;
            try {
                camSetPos = ObfuscationReflectionHelper.findMethod(Camera.class, "m_90584_", double.class, double.class, double.class);
            } catch (Throwable t1) {
                try {
                    camSetPos = Camera.class.getDeclaredMethod("setPosition", double.class, double.class, double.class);
                    camSetPos.setAccessible(true);
                } catch (Throwable t2) {
                    camSetPos = null;
                }
            }
        }
        if (camSetPos == null) return false;
        try {
            camSetPos.invoke(cam, x, y, z);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private SLFClientEvents() {}
}
