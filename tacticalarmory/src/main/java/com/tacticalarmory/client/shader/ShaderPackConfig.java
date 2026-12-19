package com.tacticalarmory.client.shader;

public class ShaderPackConfig {
    public String id = "zalith_lite";
    public String name = "Zalith Lite (High FPS)";
    public String description = "Single-pass ACES tone mapping & bloom tuned for Zalith Launcher.";
    public String vertexShader = "tactical_post.vsh";
    public String fragmentShader = "zalith_lite.fsh";
    public float exposure = 1.08F;
    public float contrast = 1.10F;
    public float saturation = 1.12F;
    public float bloom = 0.45F;
    public float vignette = 0.35F;

    public boolean external = false;
    public transient String vertexSource = null;
    public transient String fragmentSource = null;

    public static ShaderPackConfig offPreset() {
        ShaderPackConfig c = new ShaderPackConfig();
        c.id = "off";
        c.name = "Off (Vanilla FPS)";
        c.description = "Disables post-processing shader pass.";
        return c;
    }
}
