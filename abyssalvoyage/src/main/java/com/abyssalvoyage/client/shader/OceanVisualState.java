package com.abyssalvoyage.client.shader;

import com.abyssalvoyage.AbyssalVoyageMod;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;

/** Shared flags between the ocean surface renderer and the water-hiding mixin. */
public final class OceanVisualState {
    private static volatile boolean enabled = true;

    private OceanVisualState() {}

    public static boolean isEnabled() {
        return enabled;
    }

    /** True when the vanilla flat water faces must not be drawn (our animated surface replaces them). */
    public static boolean hideVanillaWater() {
        if (!enabled) return false;
        Minecraft mc = Minecraft.getInstance();
        return mc != null && mc.level != null && mc.level.dimension() == Level.OVERWORLD;
    }

    public static void setEnabled(boolean value, String reason) {
        if (enabled == value) return;
        enabled = value;
        AbyssalVoyageMod.LOGGER.warn("Ocean surface renderer {} ({})", value ? "enabled" : "disabled", reason);
        Minecraft mc = Minecraft.getInstance();
        if (mc != null) mc.execute(() -> {
            if (mc.levelRenderer != null) mc.levelRenderer.allChanged();
        });
    }
}
