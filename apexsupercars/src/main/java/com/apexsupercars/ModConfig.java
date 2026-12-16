package com.apexsupercars;

import net.minecraftforge.common.ForgeConfigSpec;

public final class ModConfig {
    public static final ForgeConfigSpec CLIENT_SPEC;
    public static final Client CLIENT;

    public static final ForgeConfigSpec COMMON_SPEC;
    public static final Common COMMON;

    static {
        ForgeConfigSpec.Builder cb = new ForgeConfigSpec.Builder();
        CLIENT = new Client(cb);
        CLIENT_SPEC = cb.build();

        ForgeConfigSpec.Builder sb = new ForgeConfigSpec.Builder();
        COMMON = new Common(sb);
        COMMON_SPEC = sb.build();
    }

    public static final class Client {
        public final ForgeConfigSpec.BooleanValue windEffectEnabled;
        public final ForgeConfigSpec.DoubleValue cameraChaseDistance;
        public final ForgeConfigSpec.DoubleValue cameraChaseLag;
        public final ForgeConfigSpec.BooleanValue hideHandInCockpit;

        Client(ForgeConfigSpec.Builder b) {
            b.push("visuals");
            windEffectEnabled = b.comment("Show dynamic wind streaks at the screen corners at high speed")
                    .define("windEffectEnabled", true);
            cameraChaseDistance = b.comment("Third-person follow camera base distance")
                    .defineInRange("cameraChaseDistance", 5.2, 3.0, 10.0);
            cameraChaseLag = b.comment("Third-person camera catch-up lag smoothing factor (lower = more cinematic lag)")
                    .defineInRange("cameraChaseLag", 0.16, 0.04, 0.90);
            hideHandInCockpit = b.comment("Hide first-person player hand while gripping the steering wheel")
                    .define("hideHandInCockpit", true);
            b.pop();
        }
    }

    public static final class Common {
        public final ForgeConfigSpec.DoubleValue baseTopSpeed;
        public final ForgeConfigSpec.DoubleValue boostTopSpeed;
        public final ForgeConfigSpec.DoubleValue fuelBurnRate;
        public final ForgeConfigSpec.BooleanValue wallClimbDefault;
        public final ForgeConfigSpec.DoubleValue maxHealth;

        Common(ForgeConfigSpec.Builder b) {
            b.push("vehicle");
            baseTopSpeed = b.comment("Normal top speed in blocks/tick (2.6 = 52 blocks/sec)")
                    .defineInRange("baseTopSpeed", 2.65, 0.5, 6.0);
            boostTopSpeed = b.comment("Boosted top speed in blocks/tick (4.1 = 82 blocks/sec)")
                    .defineInRange("boostTopSpeed", 4.10, 1.0, 8.0);
            fuelBurnRate = b.comment("Fuel units burned per tick at full throttle")
                    .defineInRange("fuelBurnRate", 0.025, 0.0, 0.5);
            wallClimbDefault = b.comment("Allow climbing 4+ block vertical walls")
                    .define("wallClimbDefault", true);
            maxHealth = b.comment("Maximum HP of the supercar (150.0 = 75 hearts)")
                    .defineInRange("maxHealth", 150.0, 20.0, 500.0);
            b.pop();
        }
    }
}
