package com.apexsupercars.client;

import com.apexsupercars.ApexSupercarsMod;
import com.apexsupercars.ModConfig;
import com.apexsupercars.entity.SupercarEntity;
import com.apexsupercars.network.CarInputPacket;
import com.apexsupercars.network.DismountCarPacket;
import com.apexsupercars.network.ModNetwork;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

@Mod.EventBusSubscriber(modid = ApexSupercarsMod.MODID, value = Dist.CLIENT)
public final class ClientForgeEvents {
    private static final Set<Integer> FLATTENED_PUSHED = new HashSet<>();
    private static Vec3 chaseCamPos = null;
    private static float chaseCamYaw = 0f;
    private static boolean chaseInit = false;

    private static Method cameraSetPosVec3 = null;
    private static Field cameraPosField = null;
    private static boolean cameraReflectionChecked = false;

    private ClientForgeEvents() {}

    /**
     * Suppress vanilla Shift sneak-dismount & Space jump while inside a supercar so
     * Space = Drive, Shift = Reverse/Brake, and J = Exit Car.
     */
    @SubscribeEvent
    public static void onMovementInputUpdate(MovementInputUpdateEvent event) {
        if (event.getEntity().getVehicle() instanceof SupercarEntity) {
            event.getInput().shiftKeyDown = false;
            event.getInput().jumping = false;
        }
    }

    /**
     * While seated inside the supercar, Right Click triggers 4+ block Wall Climb
     * instead of swinging held items or interacting with world blocks.
     */
    @SubscribeEvent
    public static void onInteractionTriggered(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getVehicle() instanceof SupercarEntity && event.isUseItem()) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();

        FlattenedMobTracker.tick();
        SupercarSoundManager.tick(mc);

        while (ClientModEvents.KEY_WIND_TOGGLE.consumeClick()) {
            boolean next = !ModConfig.CLIENT.windEffectEnabled.get();
            ModConfig.CLIENT.windEffectEnabled.set(next);
            if (mc.player != null) {
                mc.player.displayClientMessage(Component.literal("Corner Wind Streaks [R]: " + (next ? "ON" : "OFF")), true);
            }
        }

        while (ClientModEvents.KEY_CHEAT_MENU.consumeClick()) {
            if (mc.player != null && mc.screen == null) {
                mc.setScreen(new SupercarCheatScreen());
            }
        }

        while (ClientModEvents.KEY_EXIT_CAR.consumeClick()) {
            if (mc.player != null && mc.player.getVehicle() instanceof SupercarEntity) {
                ModNetwork.CHANNEL.sendToServer(new DismountCarPacket());
            }
        }

        if (mc.player != null && mc.player.getVehicle() instanceof SupercarEntity car && car.getControllingPassenger() == mc.player) {
            boolean driveHeld = ClientModEvents.KEY_DRIVE.isDown() || mc.options.keyJump.isDown();
            boolean reverseHeld = ClientModEvents.KEY_REVERSE.isDown() || mc.options.keyShift.isDown();

            float throttle = 0f;
            if (driveHeld) throttle += 1f;
            if (reverseHeld) throttle -= 1f;

            float steer = 0f;
            if (mc.options.keyLeft.isDown()) steer += 1f;
            if (mc.options.keyRight.isDown()) steer -= 1f;

            boolean nitro = ClientModEvents.KEY_NITRO.isDown();
            boolean climb = mc.options.keyUse.isDown(); // Right Click engages vertical wall climb
            boolean brake = reverseHeld && car.getSpeed() > 0.25f;
            boolean horn = ClientModEvents.KEY_HORN.isDown();

            ModNetwork.CHANNEL.sendToServer(new CarInputPacket(throttle, steer, brake, nitro, climb, horn));
        } else {
            chaseInit = false;
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        FlattenedMobTracker.clear();
        SupercarSoundManager.stop();
        FLATTENED_PUSHED.clear();
        chaseInit = false;
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getVehicle() instanceof SupercarEntity
                && ModConfig.CLIENT.hideHandInCockpit.get()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onComputeFov(ComputeFovModifierEvent event) {
        if (event.getPlayer().getVehicle() instanceof SupercarEntity car) {
            float absSpd = Math.abs(car.getSpeed());
            float nitroExtra = car.isNitroActive() ? 0.08f : 0f;
            float boostFov = 1.0f + Mth.clamp(absSpd - 0.5f, 0f, 3.0f) * 0.065f + nitroExtra;
            event.setNewFovModifier(event.getNewFovModifier() * boostFov);
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        if (!(mc.player.getVehicle() instanceof SupercarEntity car)) {
            chaseInit = false;
            return;
        }

        Camera cam = event.getCamera();
        float pt = (float) event.getPartialTick();

        if (!cam.isDetached()) {
            // Position 1st-person camera directly inside cockpit behind steering wheel & digital cluster
            Vec3 carPos = car.getPosition(pt);
            float carYaw = Mth.rotLerp(pt, car.yRotO, car.getYRot());
            double rad = Math.toRadians(carYaw);
            double lx = 0.34;
            double lz = 0.04;
            double wx = lx * Math.cos(rad) - lz * Math.sin(rad);
            double wz = lx * Math.sin(rad) + lz * Math.cos(rad);
            double eyeY = 0.99 + Mth.lerp(pt, car.prevSuspensionBob, car.suspensionBob);
            applyCameraPosition(cam, carPos.add(wx, eyeY, wz));
            event.setPitch(Mth.clamp(event.getPitch() + car.getCarPitch() * 0.45f, -65f, 65f));
            event.setRoll(car.getCarRoll() * 0.25f);
            chaseInit = false;
            return;
        }

        if (mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT) {
            return;
        }

        Vec3 carPos = car.getPosition(pt);
        float carYaw = Mth.rotLerp(pt, car.yRotO, car.getYRot());
        float absSpd = Math.abs(car.getSpeed());

        if (!chaseInit || chaseCamPos == null) {
            chaseCamYaw = carYaw;
            double rad = Math.toRadians(chaseCamYaw);
            double dist = ModConfig.CLIENT.cameraChaseDistance.get();
            chaseCamPos = carPos.add(Math.sin(rad) * dist, 2.2, -Math.cos(rad) * dist);
            chaseInit = true;
        }

        float lag = ModConfig.CLIENT.cameraChaseLag.get().floatValue();
        float yawDiff = Mth.wrapDegrees(carYaw - chaseCamYaw);
        chaseCamYaw = Mth.wrapDegrees(chaseCamYaw + yawDiff * Math.min(0.45f, lag * 0.75f));

        double dynamicDist = ModConfig.CLIENT.cameraChaseDistance.get() + Math.min(2.6, absSpd * 0.72) + (car.isNitroActive() ? 0.55 : 0.0);
        double pitchDeg = Mth.clamp(event.getPitch(), -20f, 55f);
        double yawRad = Math.toRadians(chaseCamYaw);
        double pitchRad = Math.toRadians(pitchDeg);

        double horizDist = dynamicDist * Math.cos(pitchRad);
        double vertOffset = 1.65 + dynamicDist * Math.sin(pitchRad) + (car.isClimbingWall() ? 1.2 : 0.0);

        Vec3 anchor = carPos.add(0, 1.15, 0);
        Vec3 desiredPos = anchor.add(Math.sin(yawRad) * horizDist, vertOffset - 1.15, -Math.cos(yawRad) * horizDist);

        double catchRate = Mth.clamp(lag + absSpd * 0.04, 0.08, 0.42);
        chaseCamPos = chaseCamPos.lerp(desiredPos, catchRate);

        HitResult hit = mc.level.clip(new ClipContext(anchor, chaseCamPos, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, car));
        Vec3 finalPos = hit.getType() == HitResult.Type.MISS ? chaseCamPos : hit.getLocation().lerp(anchor, 0.15);

        applyCameraPosition(cam, finalPos);
        event.setYaw(chaseCamYaw);
        event.setRoll(car.getCarRoll() * 0.22f);
    }

    private static void applyCameraPosition(Camera cam, Vec3 pos) {
        if (!cameraReflectionChecked) {
            cameraReflectionChecked = true;
            for (Method m : Camera.class.getDeclaredMethods()) {
                Class<?>[] params = m.getParameterTypes();
                if (m.getReturnType() == void.class && params.length == 1 && params[0] == Vec3.class) {
                    m.setAccessible(true);
                    cameraSetPosVec3 = m;
                    break;
                }
            }
            for (Field f : Camera.class.getDeclaredFields()) {
                if (f.getType() == Vec3.class) {
                    f.setAccessible(true);
                    cameraPosField = f;
                    break;
                }
            }
        }
        try {
            if (cameraSetPosVec3 != null) {
                cameraSetPosVec3.invoke(cam, pos);
            } else if (cameraPosField != null) {
                cameraPosField.set(cam, pos);
            }
        } catch (Throwable ignored) {
        }
    }

    @SubscribeEvent
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        int id = event.getEntity().getId();
        float amt = FlattenedMobTracker.getFlattenAmount(id);
        if (amt > 0.01f) {
            PoseStack ps = event.getPoseStack();
            ps.pushPose();
            float sxz = Mth.lerp(amt, 1.0f, 1.65f);
            float sy = Mth.lerp(amt, 1.0f, 0.14f);
            ps.scale(sxz, sy, sxz);
            FLATTENED_PUSHED.add(id);
        }
    }

    @SubscribeEvent
    public static void onRenderLivingPost(RenderLivingEvent.Post<?, ?> event) {
        int id = event.getEntity().getId();
        if (FLATTENED_PUSHED.remove(id)) {
            event.getPoseStack().popPose();
        }
    }
}
