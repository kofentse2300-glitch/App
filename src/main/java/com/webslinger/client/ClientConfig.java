package com.webslinger.client;

import net.minecraftforge.common.ForgeConfigSpec;

/** Client config (config/webslinger-client.toml). Everything visual can be dialled down for weak PCs. */
public final class ClientConfig {
    private ClientConfig() {}

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue LOW_END_MODE;
    public static final ForgeConfigSpec.BooleanValue CAMERA_EFFECTS;
    public static final ForgeConfigSpec.DoubleValue CAMERA_STRENGTH;
    public static final ForgeConfigSpec.BooleanValue HAND_ANIMATION;
    public static final ForgeConfigSpec.BooleanValue BODY_LEAN;
    public static final ForgeConfigSpec.BooleanValue FANCY_WEBS;
    public static final ForgeConfigSpec.IntValue WEB_RENDER_DISTANCE;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("performance");
        LOW_END_MODE = b.comment("Master switch for weak PCs: single plain web line, no body lean, halved camera effects.")
                .define("lowEndMode", false);
        FANCY_WEBS = b.comment("Draw twisting silk strands around the main web line (ignored in low-end mode).")
                .define("fancyWebs", true);
        BODY_LEAN = b.comment("Lean the player model into the swing in third person (ignored in low-end mode).")
                .define("bodyLean", true);
        WEB_RENDER_DISTANCE = b.comment("Max distance (blocks) at which other players' webs are drawn.")
                .defineInRange("webRenderDistance", 96, 16, 256);
        b.pop();
        b.push("first_person");
        CAMERA_EFFECTS = b.comment("Camera roll, pitch sway, FOV stretch and landing impact while moving fast.")
                .define("cameraEffects", true);
        CAMERA_STRENGTH = b.comment("Intensity of the camera effects (0 = none, 1 = default, 1.5 = dramatic).")
                .defineInRange("cameraStrength", 1.0, 0.0, 1.5);
        HAND_ANIMATION = b.comment("Raise the arms and add wrist-flick recoil in first person.")
                .define("handAnimation", true);
        b.pop();
        SPEC = b.build();
    }

    public static boolean lowEnd() { return LOW_END_MODE.get(); }
    public static boolean fancyWebs() { return FANCY_WEBS.get() && !lowEnd(); }
    public static boolean bodyLean() { return BODY_LEAN.get() && !lowEnd(); }
    public static float cameraStrength() {
        return CAMERA_STRENGTH.get().floatValue() * (lowEnd() ? 0.5F : 1.0F);
    }
}
