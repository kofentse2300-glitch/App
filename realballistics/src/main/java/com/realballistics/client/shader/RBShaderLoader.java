package com.realballistics.client.shader;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.realballistics.RealBallistics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;
import org.lwjgl.opengl.GL20;

import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Custom lightweight GLSL PostChain shader loader engineered for high FPS on Zalith Launcher
 * (Adreno / Mali / Turnip / Zink / ANGLE mobile GPUs).
 *
 * Loads both bundled presets (assets/realballistics/rbshaders/*.json) AND user-dropped custom
 * profiles inside <gameDir>/rbshaders/*.json (and validates custom .vsh/.fsh shaders safely).
 */
public final class RBShaderLoader {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final ResourceLocation POST_CHAIN_LOC =
            new ResourceLocation(RealBallistics.MOD_ID, "shaders/post/rb_realistic.json");

    private static final String[] BUNDLED_IDS = {"ultra_lite", "balanced", "cinematic"};

    private static final List<ShaderProfile> PROFILES = new ArrayList<>();
    private static ShaderProfile activeProfile = ShaderProfile.offProfile();
    private static boolean enabled = true;
    private static boolean initAttempted = false;
    private static boolean glBroken = false;
    private static String lastStatus = "Ready";

    private static PostChain postChain = null;
    private static int lastWidth = -1;
    private static int lastHeight = -1;
    private static Field passesField = null;
    private static boolean passesFieldChecked = false;

    private static float muzzleFlashIntensity = 0.0f;

    private RBShaderLoader() {}

    public static void init() {
        reloadAllProfiles();
        // Default to Balanced Realism (lightweight single-pass for great Zalith Launcher FPS)
        selectPresetById("balanced");
    }

    public static List<ShaderProfile> getProfiles() {
        if (PROFILES.isEmpty()) reloadAllProfiles();
        return PROFILES;
    }

    public static ShaderProfile getActiveProfile() {
        return activeProfile;
    }

    public static boolean isEnabled() {
        return enabled && !glBroken && !"off".equalsIgnoreCase(activeProfile.id);
    }

    public static String getLastStatus() {
        return lastStatus;
    }

    public static void triggerMuzzleFlash(float intensity) {
        muzzleFlashIntensity = Math.min(1.0f, Math.max(muzzleFlashIntensity, intensity));
    }

    public static void reloadAllProfiles() {
        PROFILES.clear();
        PROFILES.add(ShaderProfile.offProfile());

        Minecraft mc = Minecraft.getInstance();
        // 1. Load bundled JSON presets
        for (String id : BUNDLED_IDS) {
            ResourceLocation loc = new ResourceLocation(RealBallistics.MOD_ID, "rbshaders/" + id + ".json");
            Optional<Resource> res = mc.getResourceManager().getResource(loc);
            if (res.isPresent()) {
                try (Reader reader = res.get().openAsReader()) {
                    ShaderProfile p = GSON.fromJson(reader, ShaderProfile.class);
                    if (p != null && p.id != null) {
                        PROFILES.add(p);
                    }
                } catch (Exception ex) {
                    RealBallistics.LOGGER.warn("Failed to read bundled shader preset {}: {}", id, ex.getMessage());
                }
            }
        }

        // 2. Ensure <gameDir>/rbshaders directory exists and load user custom packs
        Path userDir = mc.gameDirectory.toPath().resolve("rbshaders");
        try {
            if (!Files.exists(userDir)) {
                Files.createDirectories(userDir);
                // Drop a sample template README/preset so users know where to put custom packs
                ShaderProfile sample = new ShaderProfile(
                        "custom_warm",
                        "Custom Warm Film",
                        "Example editable user preset in rbshaders/custom_warm.json",
                        "User",
                        1, 1.12f, 1.10f, 1.20f, 0.24f, 0.20f, 0.36f, 0.18f, 0.20f, 0.18f
                );
                Files.writeString(userDir.resolve("custom_warm.json"), GSON.toJson(sample), StandardCharsets.UTF_8);
            }
            try (Stream<Path> files = Files.list(userDir)) {
                files.filter(f -> f.toString().endsWith(".json")).forEach(f -> {
                    try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
                        ShaderProfile p = GSON.fromJson(r, ShaderProfile.class);
                        if (p != null && p.id != null && !p.id.isBlank()) {
                            PROFILES.removeIf(existing -> existing.id.equalsIgnoreCase(p.id));
                            PROFILES.add(p);
                        }
                    } catch (Exception e) {
                        RealBallistics.LOGGER.warn("Skipped invalid user shader profile {}: {}", f.getFileName(), e.getMessage());
                    }
                });
            }
        } catch (IOException ex) {
            RealBallistics.LOGGER.warn("Could not access rbshaders folder: {}", ex.getMessage());
        }
        lastStatus = "Loaded " + (PROFILES.size() - 1) + " shader presets";
    }

    public static void selectPresetById(String id) {
        if (PROFILES.isEmpty()) reloadAllProfiles();
        for (ShaderProfile p : PROFILES) {
            if (p.id.equalsIgnoreCase(id)) {
                activeProfile = p.copy();
                enabled = !"off".equalsIgnoreCase(p.id);
                glBroken = false;
                lastStatus = "Active: " + p.name;
                return;
            }
        }
        lastStatus = "Preset not found: " + id;
    }

    public static void cyclePreset() {
        List<ShaderProfile> list = getProfiles();
        if (list.isEmpty()) return;
        int idx = 0;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id.equalsIgnoreCase(activeProfile.id)) {
                idx = i;
                break;
            }
        }
        ShaderProfile next = list.get((idx + 1) % list.size());
        selectPresetById(next.id);
    }

    /**
     * Validates a custom GLSL shader pair via OpenGL compile/link checks without risking crashes.
     */
    public static String validateCustomGlsl(String vertSrc, String fragSrc) {
        int vs = 0, fs = 0, prog = 0;
        try {
            vs = GL20.glCreateShader(GL20.GL_VERTEX_SHADER);
            GL20.glShaderSource(vs, vertSrc);
            GL20.glCompileShader(vs);
            if (GL20.glGetShaderi(vs, GL20.GL_COMPILE_STATUS) == 0) {
                return "VS Error: " + GL20.glGetShaderInfoLog(vs);
            }
            fs = GL20.glCreateShader(GL20.GL_FRAGMENT_SHADER);
            GL20.glShaderSource(fs, fragSrc);
            GL20.glCompileShader(fs);
            if (GL20.glGetShaderi(fs, GL20.GL_COMPILE_STATUS) == 0) {
                return "FS Error: " + GL20.glGetShaderInfoLog(fs);
            }
            prog = GL20.glCreateProgram();
            GL20.glAttachShader(prog, vs);
            GL20.glAttachShader(prog, fs);
            GL20.glLinkProgram(prog);
            if (GL20.glGetProgrami(prog, GL20.GL_LINK_STATUS) == 0) {
                return "Link Error: " + GL20.glGetProgramInfoLog(prog);
            }
            return "OK";
        } finally {
            if (prog != 0) GL20.glDeleteProgram(prog);
            if (vs != 0) GL20.glDeleteShader(vs);
            if (fs != 0) GL20.glDeleteShader(fs);
        }
    }

    private static void ensurePostChain() {
        if (initAttempted && (postChain != null || glBroken)) return;
        initAttempted = true;
        Minecraft mc = Minecraft.getInstance();
        try {
            postChain = new PostChain(
                    mc.getTextureManager(),
                    mc.getResourceManager(),
                    mc.getMainRenderTarget(),
                    POST_CHAIN_LOC
            );
            lastWidth = mc.getWindow().getWidth();
            lastHeight = mc.getWindow().getHeight();
            postChain.resize(lastWidth, lastHeight);
            lastStatus = "Shader pipeline active (" + activeProfile.name + ")";
            RealBallistics.LOGGER.info("RealBallistics PostChain shader compiled successfully.");
        } catch (Exception ex) {
            glBroken = true;
            postChain = null;
            lastStatus = "GL fallback (shader disabled): " + ex.getMessage();
            RealBallistics.LOGGER.error("RealBallistics shader failed to compile; disabling safely.", ex);
        }
    }

    public static void renderPostEffect(float partialTick) {
        if (muzzleFlashIntensity > 0.001f) {
            muzzleFlashIntensity = Math.max(0.0f, muzzleFlashIntensity - 0.14f);
        }
        if (!isEnabled()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        ensurePostChain();
        if (postChain == null) return;

        int w = mc.getWindow().getWidth();
        int h = mc.getWindow().getHeight();
        if (w <= 0 || h <= 0) return;

        try {
            if (w != lastWidth || h != lastHeight) {
                lastWidth = w;
                lastHeight = h;
                postChain.resize(w, h);
            }

            updateUniforms(mc, partialTick);

            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
            RenderSystem.resetTextureMatrix();
            postChain.process(partialTick);
            mc.getMainRenderTarget().bindWrite(false);
        } catch (Exception ex) {
            glBroken = true;
            lastStatus = "Shader runtime error, disabled safely.";
            RealBallistics.LOGGER.error("RealBallistics shader runtime error; disabling safely.", ex);
            dispose();
        }
    }

    @SuppressWarnings("unchecked")
    private static void updateUniforms(Minecraft mc, float partialTick) {
        if (!passesFieldChecked) {
            passesFieldChecked = true;
            for (Field f : PostChain.class.getDeclaredFields()) {
                if (List.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    passesField = f;
                    break;
                }
            }
        }
        if (passesField == null) return;

        float timeOfDay = (mc.level.getDayTime() % 24000L) / 24000.0f;
        float rain = mc.level.getRainLevel(partialTick);
        float hpRatio = mc.player.getHealth() / Math.max(1.0f, mc.player.getMaxHealth());
        float lowHealth = hpRatio < 0.35f
                ? (1.0f - hpRatio / 0.35f) * (0.65f + 0.35f * Mth.sin((mc.player.tickCount + partialTick) * 0.42f))
                : 0.0f;

        try {
            List<PostPass> passes = (List<PostPass>) passesField.get(postChain);
            for (PostPass pass : passes) {
                EffectInstance eff = pass.getEffect();
                if (eff == null) continue;
                setUniform(eff, "Exposure", activeProfile.exposure);
                setUniform(eff, "Contrast", activeProfile.contrast);
                setUniform(eff, "Saturation", activeProfile.saturation);
                setUniform(eff, "BloomStrength", activeProfile.bloomStrength);
                setUniform(eff, "FogStrength", activeProfile.fogStrength);
                setUniform(eff, "SunWarmth", activeProfile.sunWarmth);
                setUniform(eff, "NightCool", activeProfile.nightCool);
                setUniform(eff, "RainMood", rain);
                setUniform(eff, "Vignette", activeProfile.vignette);
                setUniform(eff, "Sharpness", activeProfile.sharpness);
                setUniform(eff, "MuzzleFlash", muzzleFlashIntensity);
                setUniform(eff, "LowHealth", lowHealth);
                setUniform(eff, "TimeOfDay", timeOfDay);
                setUniform(eff, "QualityLevel", (float) activeProfile.qualityLevel);
            }
        } catch (Exception ignored) {}
    }

    private static void setUniform(EffectInstance eff, String name, float val) {
        var u = eff.safeGetUniform(name);
        if (u != null) u.set(val);
    }

    public static void dispose() {
        if (postChain != null) {
            try {
                postChain.close();
            } catch (Exception ignored) {}
            postChain = null;
        }
        initAttempted = false;
    }
}
