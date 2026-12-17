package com.toonphysics;

import net.minecraftforge.common.ForgeConfigSpec;

public final class ToonConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.IntValue COYOTE_HANG_TICKS;
    public static final ForgeConfigSpec.IntValue COYOTE_GULP_TICKS;
    public static final ForgeConfigSpec.DoubleValue GLOBAL_SQUASH_MULTIPLIER;
    public static final ForgeConfigSpec.BooleanValue WHEEL_LEGS_ENABLED;
    public static final ForgeConfigSpec.DoubleValue WHEEL_SPEED_BOOST;

    public static final ForgeConfigSpec.DoubleValue MALLET_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue MALLET_SLAM_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue MALLET_SLAM_RADIUS;
    public static final ForgeConfigSpec.IntValue MALLET_SQUASH_TICKS;
    public static final ForgeConfigSpec.IntValue MALLET_SLAM_COOLDOWN;

    public static final ForgeConfigSpec.IntValue RUG_PULL_WIDTH;
    public static final ForgeConfigSpec.IntValue RUG_PULL_LENGTH;
    public static final ForgeConfigSpec.IntValue RUG_PULL_DEPTH;
    public static final ForgeConfigSpec.IntValue RUG_PULL_COOLDOWN;
    public static final ForgeConfigSpec.IntValue RUG_PULL_AUTO_RESTORE_TICKS;

    public static final ForgeConfigSpec.IntValue MAX_WALL_TUNNEL_THICKNESS;
    public static final ForgeConfigSpec.IntValue BOING_COOLDOWN;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.push("physics");
        COYOTE_HANG_TICKS = b.comment("Ticks a player/mob suspends in midair after running off a ledge.")
                .defineInRange("coyoteHangTicks", 18, 0, 80);
        COYOTE_GULP_TICKS = b.comment("Dramatic freeze/stretch ticks before plummeting once coyote time ends.")
                .defineInRange("coyoteGulpTicks", 5, 0, 20);
        GLOBAL_SQUASH_MULTIPLIER = b.comment("Default intensity of squash and stretch deformation.")
                .defineInRange("globalSquashMultiplier", 1.15, 0.0, 3.0);
        WHEEL_LEGS_ENABLED = b.comment("Enable cartoon spinning wheel-of-feet while sprinting.")
                .define("wheelLegsEnabled", true);
        WHEEL_SPEED_BOOST = b.comment("Extra sprint acceleration multiplier during wheel-leg running.")
                .defineInRange("wheelSpeedBoost", 0.025, 0.0, 0.25);
        BOING_COOLDOWN = b.comment("Cooldown in ticks for Z-key elastic boing jump.")
                .defineInRange("boingCooldown", 24, 5, 200);
        b.pop();

        b.push("mallet");
        MALLET_DAMAGE = b.defineInRange("malletDamage", 7.0, 1.0, 100.0);
        MALLET_SLAM_DAMAGE = b.defineInRange("malletSlamDamage", 12.0, 1.0, 150.0);
        MALLET_SLAM_RADIUS = b.defineInRange("malletSlamRadius", 4.2, 1.0, 12.0);
        MALLET_SQUASH_TICKS = b.comment("How long hit mobs stay flattened like pancakes.")
                .defineInRange("malletSquashTicks", 100, 10, 600);
        MALLET_SLAM_COOLDOWN = b.defineInRange("malletSlamCooldown", 28, 5, 200);
        b.pop();

        b.push("rug_pull");
        RUG_PULL_WIDTH = b.defineInRange("rugPullWidth", 5, 1, 9);
        RUG_PULL_LENGTH = b.defineInRange("rugPullLength", 10, 2, 18);
        RUG_PULL_DEPTH = b.defineInRange("rugPullDepth", 2, 1, 4);
        RUG_PULL_COOLDOWN = b.defineInRange("rugPullCooldown", 60, 10, 600);
        RUG_PULL_AUTO_RESTORE_TICKS = b.comment("0 = stay collapsed until Shift+G / restore command; >0 = auto snap back after ticks.")
                .defineInRange("rugPullAutoRestoreTicks", 0, 0, 6000);
        b.pop();

        b.push("doodles");
        MAX_WALL_TUNNEL_THICKNESS = b.comment("If a solid wall behind a painted tunnel is at most this thick, auto-link to its opposite face; otherwise create a Cartoon Pocket Studio.")
                .defineInRange("maxWallTunnelThickness", 14, 1, 48);
        b.pop();

        SPEC = b.build();
    }

    private ToonConfig() {}
}
