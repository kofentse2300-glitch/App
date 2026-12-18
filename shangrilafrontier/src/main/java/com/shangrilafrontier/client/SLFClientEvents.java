package com.shangrilafrontier.client;

import com.shangrilafrontier.ShangriLaFrontierMod;
import com.shangrilafrontier.core.SLFRegion;
import com.shangrilafrontier.entity.EmulNpcEntity;
import com.shangrilafrontier.entity.VysacheNpcEntity;
import com.shangrilafrontier.network.SLFNetwork;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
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

        // Smooth animation blend channels for walking, running, jumping, crouching
        float spd = (float) player.getDeltaMovement().horizontalDistance();
        SLFClientState.animWalkBlend = Mth.lerp(0.22f, SLFClientState.animWalkBlend, spd > 0.02f ? 1f : 0f);
        SLFClientState.animSprintBlend = Mth.lerp(0.18f, SLFClientState.animSprintBlend, player.isSprinting() ? 1f : 0f);
        SLFClientState.animCrouchBlend = Mth.lerp(0.24f, SLFClientState.animCrouchBlend, player.isCrouching() ? 1f : 0f);
        SLFClientState.animAirBlend = Mth.lerp(0.24f, SLFClientState.animAirBlend, player.onGround() ? 0f : 1f);
        SLFClientState.animPhase += 0.14f + spd * 1.6f;

        float fovTarget = player.isSprinting() ? 11.0f : (SLFClientState.animAirBlend * 3.5f);
        SLFClientState.smoothFov = Mth.lerp(0.14f, SLFClientState.smoothFov, fovTarget);

        // Region soundtrack theme switching
        ostTicker++;
        if (ostTicker % 80 == 0 && !SLFCutsceneEngine.active) {
            SLFRegion reg = SLFRegion.at(player.getX(), player.getZ());
            SLFMusicEngine.setTheme(reg.musicThemeId);
        }

        // Detect nearest Emul or Vysache NPC for [F / RMB] talk prompt
        Entity closestNpc = null;
        double bestDist = 4.8 * 4.8;
        for (Entity en : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(4.8),
            e -> e instanceof EmulNpcEntity || e instanceof VysacheNpcEntity)) {
            double d = en.distanceToSqr(player);
            if (d < bestDist) {
                bestDist = d;
                closestNpc = en;
            }
        }
        if (closestNpc != null) {
            SLFClientState.nearbyNpcId = closestNpc.getId();
            SLFClientState.nearbyNpcPrompt = closestNpc instanceof EmulNpcEntity
                ? "[F / RMB] Talk to Emul"
                : "[F / RMB] Open Vysache's Forge";
        } else {
            SLFClientState.nearbyNpcId = -1;
            SLFClientState.nearbyNpcPrompt = "";
        }

        // Keybinds
        if (SLFClientModEvents.KEY_INTERACT.consumeClick()) {
            if (SLFClientState.nearbyNpcId != -1) {
                SLFNetwork.CHANNEL.sendToServer(new SLFNetwork.InteractNpcC2S(SLFClientState.nearbyNpcId));
            } else {
                // Convenient fallback: press F anytime to check Emul's advice if no NPC is right next to you
                SLFDialogueScreen.open(SLFClientState.storyStage >= 2 ? "emul_colossi" : "emul_intro");
            }
        }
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
            SLFClientState.triggerAbilityAnim(1, 0.55f);
        }
        if (SLFClientModEvents.KEY_ABILITY_G.consumeClick()) {
            SLFNetwork.CHANNEL.sendToServer(new SLFNetwork.UseAbilityC2S(2));
            SLFClientState.triggerAbilityAnim(2, 0.9f);
        }
        if (SLFClientModEvents.KEY_ABILITY_Z.consumeClick()) {
            SLFNetwork.CHANNEL.sendToServer(new SLFNetwork.UseAbilityC2S(3));
            SLFClientState.triggerAbilityAnim(3, 0.7f);
        }
        if (SLFClientModEvents.KEY_ABILITY_C.consumeClick()) {
            SLFNetwork.CHANNEL.sendToServer(new SLFNetwork.UseAbilityC2S(4));
            SLFClientState.triggerAbilityAnim(4, 1.0f);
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
            if (event.getKey() == GLFW.GLFW_KEY_SPACE || event.getKey() == GLFW.GLFW_KEY_ENTER) {
                SLFCutsceneEngine.advance();
            } else if (event.getKey() == GLFW.GLFW_KEY_ESCAPE) {
                SLFCutsceneEngine.skip();
            }
        }
    }

    @SubscribeEvent
    public static void onMouseButton(InputEvent.MouseButton.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || SLFCutsceneEngine.active) return;
        if (event.getButton() == GLFW.GLFW_MOUSE_BUTTON_LEFT && event.getAction() == GLFW.GLFW_PRESS) {
            // Immediate responsive anime slash animation + local slash arc on every left-click swing
            SLFClientState.animSwingProgress = 1.0f;
            SLFClientState.animComboHand = 1 - SLFClientState.animComboHand;
            Vec3 ahead = mc.player.getEyePosition().add(mc.player.getLookAngle().scale(2.1)).add(0, -0.35, 0);
            float yaw = (float) Math.toRadians(mc.player.getYRot() + 90f);
            SLFAnimeVfxEngine.spawn(SLFAnimeVfxEngine.VfxType.SLASH_ARC,
                ahead.x, ahead.y, ahead.z, yaw,
                SLFClientState.animComboHand == 0 ? 0.35f : -0.35f,
                0xFF7CEEFF, 0.92f, 11);
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;
        float pt = (float) event.getPartialTick();

        SLFCutsceneEngine.Shot shot = SLFCutsceneEngine.currentShot();
        if (shot != null) {
            float p = SLFCutsceneEngine.getShotProgress();
            // Smooth ease-in-out cubic curve for filmic camera sweeps
            float ease = p < 0.5f ? 4f * p * p * p : 1f - (float) Math.pow(-2f * p + 2f, 3) / 2f;
            float yawDeg = Mth.lerp(ease, shot.yawStart(), shot.yawEnd());
            double rad = Math.toRadians(player.getYRot() + yawDeg);
            Vec3 focus = player.getEyePosition(pt).add(0, 0.1, 0);
            double dist = shot.camDist();
            Vec3 cam = new Vec3(
                focus.x + Math.sin(rad) * dist,
                focus.y + shot.camHeight(),
                focus.z - Math.cos(rad) * dist
            );
            if (setCameraPos(event.getCamera(), cam.x, cam.y, cam.z)) {
                aimAt(event, cam, focus);
                event.setRoll(shot.roll() * Mth.sin(p * (float) Math.PI));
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
            float sh = SLFClientState.cameraShake * 2.5f;
            event.setRoll(event.getRoll() + (float) Math.sin(System.nanoTime() * 0.00000005) * sh);
        }
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        if (SLFCutsceneEngine.active) {
            float p = SLFCutsceneEngine.getShotProgress();
            event.setFOV(event.getFOV() - 10f * (float) Math.sin(p * Math.PI));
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
