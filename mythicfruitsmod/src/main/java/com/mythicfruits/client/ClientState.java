package com.mythicfruits.client;

import com.mythicfruits.core.FruitType;

public final class ClientState {
    private static FruitType fruit = FruitType.NONE;
    private static int formIndex = 0;
    private static float stamina = 100.0f;
    private static boolean auraActive = true;
    private static int[] cooldowns = new int[5];

    private static float shakeIntensity = 0.0f;
    private static String bannerText = "";
    private static int bannerTicks = 0;
    private static int bannerColor = 0xFFFFFF;

    private ClientState() {}

    public static void update(FruitType f, int form, float stam, boolean aura, int[] cds) {
        fruit = f == null ? FruitType.NONE : f;
        formIndex = form;
        stamina = stam;
        auraActive = aura;
        if (cds != null && cds.length == 5) cooldowns = cds;
    }

    public static void triggerBanner(String text, int color, int durationTicks) {
        if (text == null || text.isEmpty()) return;
        bannerText = text;
        bannerColor = color;
        bannerTicks = durationTicks;
    }

    public static void addShake(float amount) {
        shakeIntensity = Math.min(2.5f, Math.max(shakeIntensity, amount));
    }

    public static void clientTick() {
        if (shakeIntensity > 0.01f) shakeIntensity *= 0.84f;
        else shakeIntensity = 0.0f;
        if (bannerTicks > 0) bannerTicks--;
    }

    public static FruitType getFruit() { return fruit; }
    public static int getFormIndex() { return formIndex; }
    public static float getStamina() { return stamina; }
    public static boolean isAuraActive() { return auraActive; }
    public static int getCooldown(int slot) { return (slot >= 0 && slot < cooldowns.length) ? cooldowns[slot] : 0; }
    public static float getShakeIntensity() { return shakeIntensity; }
    public static String getBannerText() { return bannerText; }
    public static int getBannerTicks() { return bannerTicks; }
    public static int getBannerColor() { return bannerColor; }
}
