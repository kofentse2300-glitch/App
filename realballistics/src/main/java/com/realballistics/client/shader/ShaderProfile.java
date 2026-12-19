package com.realballistics.client.shader;

public class ShaderProfile {
    public String id;
    public String name;
    public String description;
    public String author;
    public int qualityLevel; // 0 = Ultra Lite, 1 = Balanced, 2 = Cinematic
    public float exposure = 1.08f;
    public float contrast = 1.12f;
    public float saturation = 1.16f;
    public float bloomStrength = 0.22f;
    public float fogStrength = 0.14f;
    public float sunWarmth = 0.22f;
    public float nightCool = 0.24f;
    public float vignette = 0.22f;
    public float sharpness = 0.20f;

    public ShaderProfile() {}

    public ShaderProfile(String id, String name, String description, String author, int qualityLevel,
                         float exposure, float contrast, float saturation, float bloomStrength,
                         float fogStrength, float sunWarmth, float nightCool, float vignette, float sharpness) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.author = author;
        this.qualityLevel = qualityLevel;
        this.exposure = exposure;
        this.contrast = contrast;
        this.saturation = saturation;
        this.bloomStrength = bloomStrength;
        this.fogStrength = fogStrength;
        this.sunWarmth = sunWarmth;
        this.nightCool = nightCool;
        this.vignette = vignette;
        this.sharpness = sharpness;
    }

    public static ShaderProfile offProfile() {
        return new ShaderProfile("off", "Off (Vanilla)", "Shader pipeline disabled for maximum baseline FPS.",
                "RealBallistics", 0, 1.0f, 1.0f, 1.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f);
    }

    public ShaderProfile copy() {
        return new ShaderProfile(id, name, description, author, qualityLevel,
                exposure, contrast, saturation, bloomStrength, fogStrength,
                sunWarmth, nightCool, vignette, sharpness);
    }
}
