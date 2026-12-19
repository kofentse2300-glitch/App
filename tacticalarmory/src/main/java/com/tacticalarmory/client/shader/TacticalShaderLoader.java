package com.tacticalarmory.client.shader;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.tacticalarmory.TacticalArmoryMod;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Custom lightweight GLSL #version 120 post-processing shader loader.
 * Scans both bundled classpath packs and user packs inside config/tacticalarmory/shaders/.
 * Designed for Zalith Launcher (GL4ES / Zink / VirGL) with safe compilation checks and instant fallback.
 */
public final class TacticalShaderLoader {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String[] BUNDLED_IDS = {"zalith_lite", "cinematic", "tactical_night"};

    private static final List<ShaderPackConfig> PACKS = new ArrayList<>();
    private static ShaderPackConfig activePack = ShaderPackConfig.offPreset();

    // Live adjustable parameters
    public static float userExposure = 1.08F;
    public static float userContrast = 1.10F;
    public static float userSaturation = 1.12F;
    public static float userBloom = 0.45F;
    public static float userVignette = 0.35F;

    private static int programId = 0;
    private static int copyFbo = 0;
    private static int copyTex = 0;
    private static int fboWidth = 0;
    private static int fboHeight = 0;
    private static int quadVbo = 0;
    private static int attribPos = -1;
    private static int attribUv = -1;
    private static boolean glBroken = false;
    private static boolean initialized = false;

    public static void initializeAndScan() {
        PACKS.clear();
        PACKS.add(ShaderPackConfig.offPreset());

        // 1. Load bundled packs from mod assets
        for (String id : BUNDLED_IDS) {
            loadBundledPack(id);
        }

        // 2. Scan external user packs in config/tacticalarmory/shaders/
        Path externalDir = getShaderDir();
        try {
            Files.createDirectories(externalDir);
            try (Stream<Path> files = Files.list(externalDir)) {
                files.filter(p -> p.toString().endsWith(".json")).forEach(p -> loadExternalPack(p, externalDir));
            }
        } catch (IOException e) {
            TacticalArmoryMod.LOGGER.warn("Could not scan external shader directory: {}", e.getMessage());
        }

        // Default to Zalith Lite for immediate visual realism + high mobile FPS
        selectPack("zalith_lite");
        initialized = true;
    }

    public static Path getShaderDir() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("tacticalarmory").resolve("shaders");
    }

    public static List<ShaderPackConfig> getPacks() {
        if (!initialized) initializeAndScan();
        return PACKS;
    }

    public static ShaderPackConfig getActivePack() {
        return activePack;
    }

    public static void selectPack(String id) {
        if (!initialized && PACKS.isEmpty()) return;
        ShaderPackConfig chosen = PACKS.stream()
                .filter(p -> p.id.equalsIgnoreCase(id))
                .findFirst()
                .orElse(PACKS.get(0));

        activePack = chosen;
        userExposure = chosen.exposure;
        userContrast = chosen.contrast;
        userSaturation = chosen.saturation;
        userBloom = chosen.bloom;
        userVignette = chosen.vignette;
        glBroken = false;
        disposeProgram();

        if (!"off".equals(chosen.id) && chosen.vertexSource != null && chosen.fragmentSource != null) {
            compileProgram(chosen.vertexSource, chosen.fragmentSource);
        }
    }

    private static void loadBundledPack(String id) {
        String jsonStr = readResourceText(new ResourceLocation(TacticalArmoryMod.MOD_ID, "shaders/packs/" + id + ".json"));
        if (jsonStr == null) return;
        try {
            ShaderPackConfig cfg = GSON.fromJson(jsonStr, ShaderPackConfig.class);
            cfg.external = false;
            cfg.vertexSource = readResourceText(new ResourceLocation(TacticalArmoryMod.MOD_ID, "shaders/glsl/" + cfg.vertexShader));
            cfg.fragmentSource = readResourceText(new ResourceLocation(TacticalArmoryMod.MOD_ID, "shaders/glsl/" + cfg.fragmentShader));
            if (cfg.vertexSource != null && cfg.fragmentSource != null) {
                PACKS.add(cfg);
            }
        } catch (Exception e) {
            TacticalArmoryMod.LOGGER.warn("Failed parsing bundled shader pack {}: {}", id, e.getMessage());
        }
    }

    private static void loadExternalPack(Path jsonPath, Path dir) {
        try {
            String jsonStr = Files.readString(jsonPath, StandardCharsets.UTF_8);
            ShaderPackConfig cfg = GSON.fromJson(jsonStr, ShaderPackConfig.class);
            cfg.external = true;
            Path vsh = dir.resolve(cfg.vertexShader);
            Path fsh = dir.resolve(cfg.fragmentShader);
            if (!Files.isRegularFile(vsh) || !Files.isRegularFile(fsh)) {
                TacticalArmoryMod.LOGGER.warn("Skipping external shader pack {}: missing .vsh or .fsh", jsonPath.getFileName());
                return;
            }
            cfg.vertexSource = Files.readString(vsh, StandardCharsets.UTF_8);
            cfg.fragmentSource = Files.readString(fsh, StandardCharsets.UTF_8);
            PACKS.removeIf(existing -> existing.id.equalsIgnoreCase(cfg.id));
            PACKS.add(cfg);
            TacticalArmoryMod.LOGGER.info("Loaded external custom shader pack: {}", cfg.name);
        } catch (Exception e) {
            TacticalArmoryMod.LOGGER.warn("Failed loading external shader pack {}: {}", jsonPath.getFileName(), e.getMessage());
        }
    }

    private static String readResourceText(ResourceLocation loc) {
        try {
            Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(loc);
            if (res.isEmpty()) return null;
            try (BufferedReader br = new BufferedReader(new InputStreamReader(res.get().open(), StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line).append('\n');
                }
                return sb.toString();
            }
        } catch (IOException e) {
            return null;
        }
    }

    private static void compileProgram(String vshSrc, String fshSrc) {
        try {
            int vsh = compileShader(GL20.GL_VERTEX_SHADER, vshSrc);
            int fsh = compileShader(GL20.GL_FRAGMENT_SHADER, fshSrc);
            if (vsh == 0 || fsh == 0) {
                if (vsh != 0) GL20.glDeleteShader(vsh);
                if (fsh != 0) GL20.glDeleteShader(fsh);
                glBroken = true;
                return;
            }
            int prog = GL20.glCreateProgram();
            GL20.glAttachShader(prog, vsh);
            GL20.glAttachShader(prog, fsh);
            GL20.glLinkProgram(prog);
            GL20.glDeleteShader(vsh);
            GL20.glDeleteShader(fsh);

            if (GL20.glGetProgrami(prog, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
                TacticalArmoryMod.LOGGER.warn("Shader link failed (disabling gracefully): {}", GL20.glGetProgramInfoLog(prog));
                GL20.glDeleteProgram(prog);
                glBroken = true;
                return;
            }
            programId = prog;
            attribPos = GL20.glGetAttribLocation(programId, "aPos");
            attribUv = GL20.glGetAttribLocation(programId, "aTexCoord");
            ensureQuadVbo();
            TacticalArmoryMod.LOGGER.info("Activated custom shader pack: {}", activePack.name);
        } catch (Throwable t) {
            TacticalArmoryMod.LOGGER.warn("Shader backend unavailable on this driver, falling back to vanilla: {}", t.getMessage());
            glBroken = true;
        }
    }

    private static int compileShader(int type, String source) {
        int id = GL20.glCreateShader(type);
        GL20.glShaderSource(id, source);
        GL20.glCompileShader(id);
        if (GL20.glGetShaderi(id, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            TacticalArmoryMod.LOGGER.warn("GLSL compile error: {}", GL20.glGetShaderInfoLog(id));
            GL20.glDeleteShader(id);
            return 0;
        }
        return id;
    }

    private static void ensureQuadVbo() {
        if (quadVbo != 0) return;
        float[] data = {
                -1.0F, -1.0F, 0.0F, 0.0F,
                 1.0F, -1.0F, 1.0F, 0.0F,
                 1.0F,  1.0F, 1.0F, 1.0F,
                -1.0F, -1.0F, 0.0F, 0.0F,
                 1.0F,  1.0F, 1.0F, 1.0F,
                -1.0F,  1.0F, 0.0F, 1.0F
        };
        FloatBuffer buf = BufferUtils.createFloatBuffer(data.length);
        buf.put(data).flip();
        quadVbo = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, quadVbo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, buf, GL15.GL_STATIC_DRAW);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }

    private static boolean ensureCopyTarget(int width, int height) {
        if (copyFbo != 0 && fboWidth == width && fboHeight == height) {
            return true;
        }
        if (copyFbo != 0) GL30.glDeleteFramebuffers(copyFbo);
        if (copyTex != 0) GL11.glDeleteTextures(copyTex);

        copyTex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, copyTex);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, width, height, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, 0);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL13.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL13.GL_CLAMP_TO_EDGE);

        copyFbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, copyFbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, copyTex, 0);
        boolean ok = GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) == GL30.GL_FRAMEBUFFER_COMPLETE;
        fboWidth = width;
        fboHeight = height;
        return ok;
    }

    public static void applyPostPass(float flashIntensity, float timeSec) {
        if (!initialized) initializeAndScan();
        if (glBroken || "off".equals(activePack.id) || programId == 0) return;

        Minecraft mc = Minecraft.getInstance();
        RenderTarget target = mc.getMainRenderTarget();
        int w = target.width;
        int h = target.height;
        if (w <= 0 || h <= 0) return;

        int prevFbo = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        int prevProg = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        int prevActiveTex = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        int prevTex2d = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        int prevArrayBuf = GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);
        boolean depthWasEnabled = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean blendWasEnabled = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean cullWasEnabled = GL11.glIsEnabled(GL11.GL_CULL_FACE);

        try {
            if (!ensureCopyTarget(w, h)) {
                glBroken = true;
                return;
            }

            // 1. Copy color buffer from mainTarget -> copyTex via glBlitFramebuffer
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, target.frameBufferId);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, copyFbo);
            GL30.glBlitFramebuffer(0, 0, w, h, 0, 0, w, h, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);

            // 2. Render fullscreen quad back into mainTarget through our custom GLSL shader
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, target.frameBufferId);
            GL11.glViewport(0, 0, w, h);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDepthMask(false);

            GL20.glUseProgram(programId);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, copyTex);

            setUniform1i("uDiffuse", 0);
            setUniform2f("uTexelSize", 1.0F / w, 1.0F / h);
            setUniform1f("uExposure", userExposure);
            setUniform1f("uContrast", userContrast);
            setUniform1f("uSaturation", userSaturation);
            setUniform1f("uBloom", userBloom);
            setUniform1f("uVignette", userVignette);
            setUniform1f("uFlash", flashIntensity);
            setUniform1f("uTime", timeSec);

            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, quadVbo);
            if (attribPos >= 0) {
                GL20.glEnableVertexAttribArray(attribPos);
                GL20.glVertexAttribPointer(attribPos, 2, GL11.GL_FLOAT, false, 16, 0L);
            }
            if (attribUv >= 0) {
                GL20.glEnableVertexAttribArray(attribUv);
                GL20.glVertexAttribPointer(attribUv, 2, GL11.GL_FLOAT, false, 16, 8L);
            }
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 6);
            if (attribPos >= 0) GL20.glDisableVertexAttribArray(attribPos);
            if (attribUv >= 0) GL20.glDisableVertexAttribArray(attribUv);
        } catch (Throwable t) {
            TacticalArmoryMod.LOGGER.warn("Disabling custom shader after GL error: {}", t.getMessage());
            glBroken = true;
        } finally {
            GL11.glDepthMask(true);
            if (depthWasEnabled) GL11.glEnable(GL11.GL_DEPTH_TEST); else GL11.glDisable(GL11.GL_DEPTH_TEST);
            if (blendWasEnabled) GL11.glEnable(GL11.GL_BLEND); else GL11.glDisable(GL11.GL_BLEND);
            if (cullWasEnabled) GL11.glEnable(GL11.GL_CULL_FACE); else GL11.glDisable(GL11.GL_CULL_FACE);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, prevArrayBuf);
            GL13.glActiveTexture(prevActiveTex);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, prevTex2d);
            GL20.glUseProgram(prevProg);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, prevFbo);
        }
    }

    private static void setUniform1i(String name, int v) {
        int loc = GL20.glGetUniformLocation(programId, name);
        if (loc >= 0) GL20.glUniform1i(loc, v);
    }

    private static void setUniform1f(String name, float v) {
        int loc = GL20.glGetUniformLocation(programId, name);
        if (loc >= 0) GL20.glUniform1f(loc, v);
    }

    private static void setUniform2f(String name, float x, float y) {
        int loc = GL20.glGetUniformLocation(programId, name);
        if (loc >= 0) GL20.glUniform2f(loc, x, y);
    }

    private static void disposeProgram() {
        if (programId != 0) {
            GL20.glDeleteProgram(programId);
            programId = 0;
        }
    }

    private TacticalShaderLoader() {}
}
