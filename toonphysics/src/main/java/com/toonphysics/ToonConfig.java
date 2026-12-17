package com.toonphysics;

import net.minecraftforge.common.ForgeConfigSpec;

public final class ToonConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.IntValue COYOTE_HANG_TICKS;
    public static final ForgeConfigSpec.IntValue COYOTE_GULP_TICKS;
    public static final ForgeConfigSpec.DoubleValue GLOBAL_SQUASH_MULTIPLIER;
    public static final ForgeConfigSpec.BooleanValue WHEEL_LEGS_ENABLED;
    public static final ForgeConfigSpec.DoubleValue WHEEL_SPEED_BOOST;
    public static final ForgeConfigSpec.BooleanValue CARTOON_FALL_BOUNCE;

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
    public static final ForgeConfigSpec.BooleanValue GIVE_STARTER_KIT;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.push("physics");
        COYOTE_HANG_TICKS = b.comment("Ticks a player/mob runs in midair after stepping off a ledge.")
                .defineInRange("coyoteHangTicks", 18, 0, 80);
        COYOTE_GULP_TICKS = b.comment("Dramatic freeze/stretch ticks before plummeting once coyote time ends.")
                .defineInRange("coyoteGulpTicks", 6, 0, 20);
        GLOBAL_SQUASH_MULTIPLIER = b.comment("Default intensity of squash and stretch deformation.")
                .defineInRange("globalSquashMultiplier", 1.55, 0.0, 3.0);
        WHEEL_LEGS_ENABLED = b.comment("Enable cartoon spinning wheel-of-feet while sprinting.")
                .define("wheelLegsEnabled", true);
        WHEEL_SPEED_BOOST = b.comment("Extra sprint speed multiplier during roadrunner wheel-leg running.")
                .defineInRange("wheelSpeedBoost", 0.52, 0.0, 2.0);
        CARTOON_FALL_BOUNCE = b.comment("Cancel lethal fall damage and bounce players like rubber balls (hold Shift to land soft).")
                .define("cartoonFallBounce", true);
        BOING_COOLDOWN = b.comment("Cooldown in ticks for Z-key elastic super-boing jump.")
                .defineInRange("boingCooldown", 10, 2, 120);
        b.pop();

        b.push("mallet");
        MALLET_DAMAGE = b.defineInRange("malletDamage", 8.0, 1.0, 100.0);
        MALLET_SLAM_DAMAGE = b.defineInRange("malletSlamDamage", 13.0, 1.0, 150.0);
        MALLET_SLAM_RADIUS = b.defineInRange("malletSlamRadius", 4.6, 1.5, 12.0);
        MALLET_SQUASH_TICKS = b.comment("How long hit mobs stay flattened like pancakes.")
                .defineInRange("malletSquashTicks", 120, 20, 600);
        MALLET_SLAM_COOLDOWN = b.defineInRange("malletSlamCooldown", 16, 4, 160);
        b.pop();

        b.push("rug_pull");
        RUG_PULL_WIDTH = b.defineInRange("rugPullWidth", 5, 1, 9);
        RUG_PULL_LENGTH = b.defineInRange("rugPullLength", 10, 2, 18);
        RUG_PULL_DEPTH = b.defineInRange("rugPullDepth", 2, 1, 4);
        RUG_PULL_COOLDOWN = b.defineInRange("rugPullCooldown", 36, 8, 400);
        RUG_PULL_AUTO_RESTORE_TICKS = b.comment("0 = stay collapsed until Shift+G; >0 = auto snap back after ticks (default 200 = 10s).")
                .defineInRange("rugPullAutoRestoreTicks", 200, 0, 6000);
        b.pop();

        b.push("doodles");
        MAX_WALL_TUNNEL_THICKNESS = b.comment("Max solid wall thickness to punch a straight tunnel through; thicker walls open a Cartoon Pocket Studio.")
                .defineInRange("maxWallTunnelThickness", 14, 1, 48);
        GIVE_STARTER_KIT = b.comment("Automatically give each player an ACME Ink Brush and Studio Wrench once on first join.")
                .define("giveStarterKit", true);
        b.pop();

        SPEC = b.build();
    }

    private ToonConfig() {}
}
