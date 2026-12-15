package com.animeshaders;

import net.minecraftforge.common.ForgeConfigSpec;

public final class AnimeConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.BooleanValue ENABLED;
    public static final ForgeConfigSpec.ConfigValue<String> ACTIVE_PACK;
    public static final ForgeConfigSpec.DoubleValue OUTLINE;
    public static final ForgeConfigSpec.DoubleValue CEL_BANDS;
    public static final ForgeConfigSpec.DoubleValue SATURATION;
    public static final ForgeConfigSpec.DoubleValue GLOW;
    public static final ForgeConfigSpec.BooleanValue WORLD_WIND;
    public static final ForgeConfigSpec.DoubleValue WIND_STRENGTH;
    public static final ForgeConfigSpec.DoubleValue WIND_DIRECTION_DEGREES;
    public static final ForgeConfigSpec.DoubleValue STREAKS;
    public static final ForgeConfigSpec.DoubleValue PETALS;
    public static final ForgeConfigSpec.DoubleValue POSTERIZE;
    public static final ForgeConfigSpec.DoubleValue PAINT;
    public static final ForgeConfigSpec.DoubleValue WIND_PARTICLES;
    public static final ForgeConfigSpec.BooleanValue ANIME_WATER;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("general");
        ENABLED = b.comment("Master switch for the post-process shader pack.").define("enabled", true);
        ACTIVE_PACK = b.comment("Id of the active shader pack (folder or .zip name inside <gamedir>/animeshaders). 'built-in' = bundled pack.")
                .define("activePack", "built-in");
        b.pop();
        b.push("look");
        OUTLINE = b.comment("Ink outline strength (0 = off).").defineInRange("outlineStrength", 0.7, 0.0, 2.0);
        POSTERIZE = b.comment("Colour levels per channel for the painted look (lower = flatter).").defineInRange("posterizeLevels", 7.0, 3.0, 16.0);
        PAINT = b.comment("Painted/flat colour strength (0 = off).").defineInRange("paint", 0.65, 0.0, 1.0);
        ANIME_WATER = b.comment("Toon water with drawn wave lines.").define("animeWater", true);
        CEL_BANDS = b.comment("Number of cel-shading brightness bands.").defineInRange("celBands", 5.0, 2.0, 12.0);
        SATURATION = b.comment("Colour saturation multiplier.").defineInRange("saturation", 1.2, 0.5, 2.0);
        GLOW = b.comment("Bloom amount.").defineInRange("bloom", 0.35, 0.0, 2.0);
        b.pop();
        b.push("wind");
        WORLD_WIND = b.comment("Sway grass/flowers/ferns and leaves in the world.").define("worldWind", true);
        WIND_STRENGTH = b.comment("Wind strength multiplier.").defineInRange("strength", 1.0, 0.0, 3.0);
        WIND_DIRECTION_DEGREES = b.comment("Base wind direction in degrees (0 = towards +X/east, 90 = towards +Z/south). It drifts around this over time.")
                .defineInRange("baseDirection", 20.0, 0.0, 360.0);
        STREAKS = b.comment("OLD flat screen-overlay wind streaks (0 = off, recommended).").defineInRange("screenStreaks", 0.0, 0.0, 2.0);
        WIND_PARTICLES = b.comment("In-world wind streak ribbons and drifting petals (0 = off, 1 = normal).").defineInRange("windParticles", 1.0, 0.0, 3.0);
        PETALS = b.comment("OLD flat screen-overlay petals (0 = off, recommended).").defineInRange("screenPetals", 0.0, 0.0, 2.0);
        b.pop();
        SPEC = b.build();
    }

    private AnimeConfig() {}
}
