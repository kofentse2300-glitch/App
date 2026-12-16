package com.ninjagomod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ViewportEvent;

public final class CutsceneManager {
    private static int focusEntityId = -1;
    private static int remainingTicks = 0;

    public static void startCutscene(int entityId, int ticks) {
        focusEntityId = entityId;
        remainingTicks = ticks;
    }

    public static void endCutscene() {
        focusEntityId = -1;
        remainingTicks = 0;
    }

    public static boolean isActive() {
        return remainingTicks > 0;
    }

    public static void tick() {
        if (remainingTicks > 0) {
            remainingTicks--;
            if (remainingTicks == 0) {
                focusEntityId = -1;
            }
        }
    }

    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (remainingTicks <= 0 || focusEntityId < 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        Entity target = mc.level.getEntity(focusEntityId);
        if (target == null) return;

        Vec3 eye = mc.player.getEyePosition((float) event.getPartialTick());
        Vec3 lookAt = target.getEyePosition((float) event.getPartialTick());
        Vec3 diff = lookAt.subtract(eye);
        double horiz = Math.sqrt(diff.x * diff.x + diff.z * diff.z);
        float desiredYaw = (float) (Mth.atan2(diff.z, diff.x) * (180.0 / Math.PI)) - 90.0F;
        float desiredPitch = (float) (-(Mth.atan2(diff.y, horiz) * (180.0 / Math.PI)));

        event.setYaw(Mth.rotLerp(0.35F, event.getYaw(), desiredYaw));
        event.setPitch(Mth.lerp(0.35F, event.getPitch(), desiredPitch));
    }

    private CutsceneManager() {}
}
