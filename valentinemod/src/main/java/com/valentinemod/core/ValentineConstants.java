package com.valentinemod.core;

public final class ValentineConstants {
    public static final String MOD_ID = "valentinemod";

    // Colors (RGB packed ints)
    public static final int COLOR_ROSE_PINK = 0xFF6B9D;
    public static final int COLOR_BLUSH_SKY = 0xFFD9E6;
    public static final int COLOR_ROSE_FOG = 0xF7C6D4;
    public static final int COLOR_ROSE_WATER = 0xF08FB0;
    public static final int COLOR_ROSE_WATER_FOG = 0xD96D94;
    public static final int COLOR_CUPID_GOLD = 0xFFD166;
    public static final int COLOR_CHARM_AURA = 0xFF4F8B;
    public static final int COLOR_GRACE_AURA = 0xFFE08A;

    // Gameplay tuning
    public static final int RAPIER_COMBO_WINDOW_TICKS = 36;
    public static final int RAPIER_FLOURISH_COOLDOWN_TICKS = 70;
    public static final int BOUQUET_COOLDOWN_TICKS = 160;
    public static final int EMOTE_COOLDOWN_TICKS = 80;
    public static final int SANCTUARY_CHECK_INTERVAL_TICKS = 20;

    // Animation keys (match assets/valentinemod/player_animation/*.json)
    public static final String ANIM_CUPID_BOW_DRAW = "cupid_bow_draw";
    public static final String ANIM_CUPID_HOVER_SHOT = "cupid_hover_shot";
    public static final String ANIM_RAPIER_SLASH_1 = "rapier_slash_1";
    public static final String ANIM_RAPIER_SLASH_2 = "rapier_slash_2";
    public static final String ANIM_RAPIER_FLOURISH = "rapier_flourish";
    public static final String ANIM_BOUQUET_PRESENT = "bouquet_present";
    public static final String ANIM_BLOW_KISS = "blow_kiss_emote";

    // VFX IDs
    public static final int VFX_HEART_BURST = 1;
    public static final int VFX_PETAL_SWEEP = 2;
    public static final int VFX_GOLDEN_SPARKLE = 3;
    public static final int VFX_HEART_RING = 4;
    public static final int VFX_KISS_TRAIL = 5;

    private ValentineConstants() {}
}
