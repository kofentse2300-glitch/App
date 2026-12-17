package com.rigstudio.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Manages the detached 360-degree orbit camera around the entity currently edited in Studio Mode.
 */
public final class StudioCameraController {
    public record CameraPose(double x, double y, double z, float yaw, float pitch) {
    }

    private static boolean active = false;
    private static int targetEntityId = -1;
    private static float yaw = 180.0F;
    private static float pitch = 14.0F;
    private static float distance = 3.8F;
    private static float offsetY = 0.0F;

    private StudioCameraController() {
    }

    public static void enter(LivingEntity entity) {
        if (entity == null) {
            return;
        }
        active = true;
        targetEntityId = entity.getId();
        // Start slightly angled in front-3/4 view of the entity
        yaw = Mth.wrapDegrees(entity.yBodyRot + 155.0F);
        pitch = 12.0F;
        distance = Mth.clamp(entity.getBbHeight() * 2.1F, 2.2F, 8.5F);
        offsetY = 0.0F;
    }

    public static void exit() {
        active = false;
        targetEntityId = -1;
    }

    public static boolean isActive() {
        return active && targetEntityId >= 0;
    }

    public static void orbit(double dx, double dy) {
        yaw = Mth.wrapDegrees(yaw + (float) dx * 0.55F);
        pitch = Mth.clamp(pitch + (float) dy * 0.45F, -80.0F, 80.0F);
    }

    public static void panVertical(double dy) {
        offsetY = Mth.clamp(offsetY + (float) dy * 0.015F, -2.5F, 3.5F);
    }

    public static void zoom(double scrollDelta) {
        distance = Mth.clamp(distance - (float) scrollDelta * 0.35F, 1.2F, 14.0F);
    }

    public static CameraPose computePose(float partialTick) {
        if (!isActive()) {
            return null;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return null;
        }
        Entity e = mc.level.getEntity(targetEntityId);
        if (e == null || !e.isAlive()) {
            exit();
            return null;
        }
        Vec3 base = e.getPosition(partialTick);
        double focusX = base.x;
        double focusY = base.y + e.getBbHeight() * 0.55D + offsetY;
        double focusZ = base.z;

        double yawRad = Math.toRadians(yaw);
        double pitchRad = Math.toRadians(pitch);
        double cx = focusX + Math.sin(yawRad) * Math.cos(pitchRad) * distance;
        double cy = focusY + Math.sin(pitchRad) * distance;
        double cz = focusZ - Math.cos(yawRad) * Math.cos(pitchRad) * distance;
        return new CameraPose(cx, cy, cz, yaw, pitch);
    }
}
