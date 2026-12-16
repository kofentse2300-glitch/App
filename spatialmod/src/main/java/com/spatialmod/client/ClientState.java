package com.spatialmod.client;

import com.spatialmod.ability.Ability;
import net.minecraft.client.Minecraft;

public final class ClientState {
    private static final long[] COOLDOWN_END = new long[Ability.values().length];
    private static final int[] COOLDOWN_TOTAL = new int[Ability.values().length];
    public static float shake;
    public static float flash;

    private ClientState() {
    }

    public static void setCooldown(int ability, int ticks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || ability < 0 || ability >= COOLDOWN_END.length) return;
        COOLDOWN_END[ability] = mc.level.getGameTime() + ticks;
        COOLDOWN_TOTAL[ability] = ticks;
    }

    /** 0 = ready, 1 = just used */
    public static float cooldownFraction(int ability) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || COOLDOWN_TOTAL[ability] <= 0) return 0;
        long left = COOLDOWN_END[ability] - mc.level.getGameTime();
        if (left <= 0) return 0;
        return Math.min(1.0F, left / (float) COOLDOWN_TOTAL[ability]);
    }

    public static void addShake(float s) {
        shake = Math.max(shake, Math.min(3.0F, s));
    }

    public static void addFlash(float f) {
        flash = Math.max(flash, Math.min(1.0F, f));
    }

    public static void tick() {
        shake *= 0.9F;
        if (shake < 0.002F) shake = 0;
        flash *= 0.86F;
        if (flash < 0.01F) flash = 0;
    }
}
