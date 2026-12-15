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

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("general");
        ENABLED = b.comment("Master switch for the post-process shader pack.").define("enabled", true);
        ACTIVE_PACK = b.comment("Id of the active shader pack (folder or .zip name inside <gamedir>/animeshaders). 'built-in' = bundled pack.")
                .define("activePack", "built-in");
        b.pop();
        b.push("look");
        OUTLINE = b.comment("Ink outline strength (0 = off).").defineInRange("outline", 1.0, 0.0, 2.0);
        CEL_BANDS = b.comment("Number of cel-shading brightness bands.").defineInRange("celBands", 5.0, 2.0, 12.0);
        SATURATION = b.comment("Colour saturation multiplier.").defineInRange("saturation", 1.2, 0.5, 2.0);
        GLOW = b.comment("Bloom amount.").defineInRange("glow", 0.5, 0.0, 2.0);
        b.pop();
        b.push("wind");
        WORLD_WIND = b.comment("Sway grass/flowers/ferns and leaves in the world.").define("worldWind", true);
        WIND_STRENGTH = b.comment("Wind strength multiplier.").defineInRange("strength", 1.0, 0.0, 3.0);
        WIND_DIRECTION_DEGREES = b.comment("Base wind direction in degrees (0 = towards +X/east, 90 = towards +Z/south). It drifts around this over time.")
                .defineInRange("baseDirection", 20.0, 0.0, 360.0);
        STREAKS = b.comment("Screen-space anime wind streaks (0 = off).").defineInRange("streaks", 1.0, 0.0, 2.0);
        PETALS = b.comment("Drifting petals overlay (0 = off).").defineInRange("petals", 1.0, 0.0, 2.0);
        b.pop();
        SPEC = b.build();
    }

    private AnimeConfig() {}
}
