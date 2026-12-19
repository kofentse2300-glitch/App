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
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class TacticalShaderLoader {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String[] BUNDLED_IDS = {"zalith_ultra", "cinematic", "tactical_night"};
    private static final List<ShaderPackConfig> PACKS = new ArrayList<>();
    private static ShaderPackConfig activePack = ShaderPackConfig.offPreset();

    public static float userExposure = 1.12F;
    public static float userContrast = 1.14F;
    public static float userSaturation = 1.18F;
    public static float userBloom = 0.45F;
    public static float userVignette = 0.30F;

    private static int programId = 0;
    private static int copyTex = 0;
    private static int texWidth = 0;
    private static int texHeight = 0;
    private static int quadVao = 0;
    private static int quadVbo = 0;
    private static int attribPos = -1;
    private static int attribUv = -1;
    private static int uDiffuse = -1, uTexelSize = -1, uExposure = -1, uContrast = -1;
    private static int uSaturation = -1, uBloom = -1, uVignette = -1, uFlash = -1, uTime = -1;
    private static int uDayTime = -1, uRain = -1, uUnderWater = -1;

    private static boolean glBroken = false;
    private static boolean initialized = false;
    private static boolean checkedFirstDraw = false;
    private static String lastStatus = "Idle";
    private static final int[] VIEWPORT_BUF = new int[4];

    private static final Pattern VERSION_LINE = Pattern.compile("(?m)^\s*#version\s+\d+[^\n]*$");

    public static void initializeAndScan() {
        PACKS.clear();
        PACKS.add(ShaderPackConfig.offPreset());
        for (String id : BUNDLED_IDS) loadBundledPack(id);
        Path dir = getShaderDir();
        try {
            Files.createDirectories(dir);
            try (Stream<Path> files = Files.list(dir)) {
                files.filter(p -> p.toString().endsWith(".json")).forEach(p -> loadExternalPack(p, dir));
            }
        } catch (IOException e) {
            TacticalArmoryMod.LOGGER.warn("Could not scan external shader dir: {}", e.getMessage());
        }
        selectPack("zalith_ultra");
        initialized = PACKS.size() > 1;
    }

    public static Path getShaderDir() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("tacticalarmory").resolve("shaders");
    }

    public static List<ShaderPackConfig> getPacks() {
        if (!initialized) initializeAndScan();
        return PACKS;
    }

    public static ShaderPackConfig getActivePack() { return activePack; }

    public static String getLastStatus() { return lastStatus; }

    public static void selectPack(String id) {
        if (PACKS.isEmpty()) return;
        ShaderPackConfig chosen = PACKS.stream().filter(p -> p.id.equalsIgnoreCase(id)).findFirst().orElse(PACKS.get(0));
        activePack = chosen;
        userExposure = chosen.exposure;
        userContrast = chosen.contrast;
        userSaturation = chosen.saturation;
        userBloom = chosen.bloom;
        userVignette = chosen.vignette;
        glBroken = false;
        checkedFirstDraw = false;
        disposeProgram();
        if ("off".equals(chosen.id)) {
            lastStatus = "Off";
        } else if (chosen.vertexSource != null && chosen.fragmentSource != null) {
            // Defer actual GL compilation to the render thread inside applyPostPass if needed
            lastStatus = "Ready (compiling on first frame)";
        } else {
            lastStatus = "Missing shader source";
        }
    }

    private static void ensureProgramCompiled() {
        if (programId != 0 || glBroken || "off".equals(activePack.id)) return;
        if (activePack.vertexSource == null || activePack.fragmentSource == null) {
            glBroken = true;
            lastStatus = "Missing shader source";
            return;
        }
        // Try GLSL 150 Core FIRST (required by OpenGL 3.2 Core / MobileGlues / Zink / desktop),
        // then automatically fall back to GLSL 120 (used by legacy GL4ES on Android).
        String v150 = upgradeVertexTo150(activePack.vertexSource);
        String f150 = upgradeFragmentTo150(activePack.fragmentSource);
        if (tryCompileAndLink(v150, f150, "GLSL 150 Core")) {
            return;
        }
        if (tryCompileAndLink(activePack.vertexSource, activePack.fragmentSource, "GLSL 120 Compat")) {
            return;
        }
        glBroken = true;
        if (!lastStatus.startsWith("Error")) {
            lastStatus = "Error: driver rejected GLSL 150 & 120";
        }
    }

    private static String upgradeVertexTo150(String src) {
        if (src.contains("#version 150")) return src;
        String s = VERSION_LINE.matcher(src).replaceFirst("#version 150");
        if (!s.startsWith("#version")) s = "#version 150
" + s;
        s = s.replaceAll("\battribute\s+", "in ");
        s = s.replaceAll("\bvarying\s+", "out ");
        return s;
    }

    private static String upgradeFragmentTo150(String src) {
        if (src.contains("#version 150")) return src;
        String s = VERSION_LINE.matcher(src).replaceFirst("#version 150
out vec4 taFragColor;");
        if (!s.startsWith("#version")) s = "#version 150
out vec4 taFragColor;
" + s;
        s = s.replaceAll("\bvarying\s+", "in ");
        s = s.replace("texture2D(", "texture(");
        s = s.replace("gl_FragColor", "taFragColor");
        return s;
    }

    private static boolean tryCompileAndLink(String vshSrc, String fshSrc, String label) {
        int vsh = 0;
        int fsh = 0;
        int prog = 0;
        try {
            vsh = compileShader(GL20.GL_VERTEX_SHADER, vshSrc, label + " VSH");
            fsh = compileShader(GL20.GL_FRAGMENT_SHADER, fshSrc, label + " FSH");
            if (vsh == 0 || fsh == 0) {
                if (vsh != 0) GL20.glDeleteShader(vsh);
                if (fsh != 0) GL20.glDeleteShader(fsh);
                return false;
            }
            prog = GL20.glCreateProgram();
            GL20.glAttachShader(prog, vsh);
            GL20.glAttachShader(prog, fsh);
            GL20.glBindAttribLocation(prog, 0, "aPos");
            GL20.glBindAttribLocation(prog, 1, "aTexCoord");
            if (label.contains("150")) {
                GL30.glBindFragDataLocation(prog, 0, "taFragColor");
            }
            GL20.glLinkProgram(prog);
            GL20.glDeleteShader(vsh);
            GL20.glDeleteShader(fsh);
            vsh = 0;
            fsh = 0;
            if (GL20.glGetProgrami(prog, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
                String log = GL20.glGetProgramInfoLog(prog);
                TacticalArmoryMod.LOGGER.warn("Shader link failed ({}): {}", label, log);
                lastStatus = "Error (" + label + " link)";
                GL20.glDeleteProgram(prog);
                return false;
            }
            programId = prog;
            attribPos = GL20.glGetAttribLocation(prog, "aPos");
            attribUv = GL20.glGetAttribLocation(prog, "aTexCoord");
            uDiffuse = GL20.glGetUniformLocation(prog, "uDiffuse");
            uTexelSize = GL20.glGetUniformLocation(prog, "uTexelSize");
            uExposure = GL20.glGetUniformLocation(prog, "uExposure");
            uContrast = GL20.glGetUniformLocation(prog, "uContrast");
            uSaturation = GL20.glGetUniformLocation(prog, "uSaturation");
            uBloom = GL20.glGetUniformLocation(prog, "uBloom");
            uVignette = GL20.glGetUniformLocation(prog, "uVignette");
            uFlash = GL20.glGetUniformLocation(prog, "uFlash");
            uTime = GL20.glGetUniformLocation(prog, "uTime");
            uDayTime = GL20.glGetUniformLocation(prog, "uDayTime");
            uRain = GL20.glGetUniformLocation(prog, "uRain");
            uUnderWater = GL20.glGetUniformLocation(prog, "uUnderWater");
            ensureQuadVaoAndVbo();
            lastStatus = "Active (" + label + ")";
            TacticalArmoryMod.LOGGER.info("Tactical Armory shader '{}' compiled with {}", activePack.id, label);
            return true;
        } catch (Throwable t) {
            if (vsh != 0) GL20.glDeleteShader(vsh);
            if (fsh != 0) GL20.glDeleteShader(fsh);
            if (prog != 0) GL20.glDeleteProgram(prog);
            lastStatus = "Error (" + label + "): " + t.getClass().getSimpleName();
            TacticalArmoryMod.LOGGER.warn("Shader error ({}): {}", label, t.getMessage());
            return false;
        }
    }

    private static int compileShader(int type, String source, String label) {
        int id = GL20.glCreateShader(type);
        GL20.glShaderSource(id, source);
        GL20.glCompileShader(id);
        if (GL20.glGetShaderi(id, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            String log = GL20.glGetShaderInfoLog(id);
            TacticalArmoryMod.LOGGER.warn("GLSL compile error ({}): {}", label, log);
            lastStatus = "Error (" + label + ")";
            GL20.glDeleteShader(id);
            return 0;
        }
        return id;
    }

    private static void ensureQuadVaoAndVbo() {
        if (quadVao != 0 && quadVbo != 0) return;
        int prevVao = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
        int prevVbo = GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);

        if (quadVao == 0) {
            quadVao = GL30.glGenVertexArrays();
        }
        GL30.glBindVertexArray(quadVao);

        if (quadVbo == 0) {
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
        } else {
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, quadVbo);
        }

        // Location 0 = aPos (vec2), Location 1 = aTexCoord (vec2)
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, 16, 0L);
        GL20.glEnableVertexAttribArray(1);
        GL20.glVertexAttribPointer(1, 2, GL11.GL_FLOAT, false, 16, 8L);

        GL30.glBindVertexArray(prevVao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, prevVbo);
    }

    private static void ensureCopyTexture(int w, int h) {
        if (copyTex != 0 && texWidth == w && texHeight == h) return;
        if (copyTex != 0) GL11.glDeleteTextures(copyTex);
        copyTex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, copyTex);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, w, h, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL13.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL13.GL_CLAMP_TO_EDGE);
        texWidth = w;
        texHeight = h;
    }

    private static void loadBundledPack(String id) {
        String jsonStr = readResourceText(new ResourceLocation(TacticalArmoryMod.MOD_ID, "shaders/packs/" + id + ".json"));
        if (jsonStr == null) return;
        try {
            ShaderPackConfig cfg = GSON.fromJson(jsonStr, ShaderPackConfig.class);
            cfg.vertexSource = readResourceText(new ResourceLocation(TacticalArmoryMod.MOD_ID, "shaders/glsl/" + cfg.vertexShader));
            cfg.fragmentSource = readResourceText(new ResourceLocation(TacticalArmoryMod.MOD_ID, "shaders/glsl/" + cfg.fragmentShader));
            if (cfg.vertexSource != null && cfg.fragmentSource != null) PACKS.add(cfg);
        } catch (Exception e) {
            TacticalArmoryMod.LOGGER.warn("Failed parsing shader pack {}: {}", id, e.getMessage());
        }
    }

    private static void loadExternalPack(Path jsonPath, Path dir) {
        try {
            ShaderPackConfig cfg = GSON.fromJson(Files.readString(jsonPath, StandardCharsets.UTF_8), ShaderPackConfig.class);
            cfg.external = true;
            Path vsh = dir.resolve(cfg.vertexShader);
            Path fsh = dir.resolve(cfg.fragmentShader);
            if (!Files.isRegularFile(vsh) || !Files.isRegularFile(fsh)) return;
            cfg.vertexSource = Files.readString(vsh, StandardCharsets.UTF_8);
            cfg.fragmentSource = Files.readString(fsh, StandardCharsets.UTF_8);
            PACKS.removeIf(existing -> existing.id.equalsIgnoreCase(cfg.id));
            PACKS.add(cfg);
        } catch (Exception e) {
            TacticalArmoryMod.LOGGER.warn("Failed loading external shader {}: {}", jsonPath.getFileName(), e.getMessage());
        }
    }

    private static String readResourceText(ResourceLocation loc) {
        try {
            Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(loc);
            if (res.isEmpty()) return null;
            try (BufferedReader br = new BufferedReader(new InputStreamReader(res.get().open(), StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line).append('
');
                return sb.toString();
            }
        } catch (IOException e) {
            return null;
        }
    }

    public static void applyPostPass(float flashIntensity, float timeSec) {
        if (!initialized) initializeAndScan();
        if (glBroken || "off".equals(activePack.id)) return;
        ensureProgramCompiled();
        if (glBroken || programId == 0) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        RenderTarget target = mc.getMainRenderTarget();
        int w = target.width;
        int h = target.height;
        if (w <= 0 || h <= 0 || target.frameBufferId <= 0) return;

        float sunAngle = (mc.level.getDayTime() % 24000L) / 24000.0F;
        float dayFactor = (float) Math.max(0.0, Math.min(1.0, Math.sin(sunAngle * Math.PI * 2.0) * 0.5 + 0.5));
        float rainLevel = mc.level.getRainLevel(1.0F);
        float underwater = mc.player.isUnderWater() ? 1.0F : 0.0F;

        // Save ALL GL state modified by this pass so MC, Iris, Sodium, MobileGlues & GL4ES stay pristine
        int prevFbo = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        int prevProg = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        int prevVao = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
        int prevVbo = GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);
        int prevActiveTex = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        int prevTex = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, VIEWPORT_BUF);
        boolean wasDepth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean wasBlend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean wasCull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean wasScissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);

        try {
            // Drain any unrelated prior GL errors so first-draw check only checks OUR pass
            if (!checkedFirstDraw) {
                for (int i = 0; i < 8 && GL11.glGetError() != GL11.GL_NO_ERROR; i++) { /* drain */ }
            }

            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, target.frameBufferId);
            GL11.glViewport(0, 0, w, h);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            ensureCopyTexture(w, h);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, copyTex);
            GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, w, h);

            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GL11.glDepthMask(false);
            GL11.glColorMask(true, true, true, true);

            GL20.glUseProgram(programId);
            if (uDiffuse >= 0) GL20.glUniform1i(uDiffuse, 0);
            if (uTexelSize >= 0) GL20.glUniform2f(uTexelSize, 1.0F / w, 1.0F / h);
            if (uExposure >= 0) GL20.glUniform1f(uExposure, userExposure);
            if (uContrast >= 0) GL20.glUniform1f(uContrast, userContrast);
            if (uSaturation >= 0) GL20.glUniform1f(uSaturation, userSaturation);
            if (uBloom >= 0) GL20.glUniform1f(uBloom, userBloom);
            if (uVignette >= 0) GL20.glUniform1f(uVignette, userVignette);
            if (uFlash >= 0) GL20.glUniform1f(uFlash, flashIntensity);
            if (uTime >= 0) GL20.glUniform1f(uTime, timeSec);
            if (uDayTime >= 0) GL20.glUniform1f(uDayTime, dayFactor);
            if (uRain >= 0) GL20.glUniform1f(uRain, rainLevel);
            if (uUnderWater >= 0) GL20.glUniform1f(uUnderWater, underwater);

            GL30.glBindVertexArray(quadVao);
            if (attribPos != 0 || attribUv != 1) {
                // Safety for drivers that ignored glBindAttribLocation
                GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, quadVbo);
                if (attribPos >= 0) {
                    GL20.glEnableVertexAttribArray(attribPos);
                    GL20.glVertexAttribPointer(attribPos, 2, GL11.GL_FLOAT, false, 16, 0L);
                }
                if (attribUv >= 0) {
                    GL20.glEnableVertexAttribArray(attribUv);
                    GL20.glVertexAttribPointer(attribUv, 2, GL11.GL_FLOAT, false, 16, 8L);
                }
            }
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 6);

            if (!checkedFirstDraw) {
                checkedFirstDraw = true;
                int err = GL11.glGetError();
                if (err != GL11.GL_NO_ERROR) {
                    lastStatus = "GL Warning 0x" + Integer.toHexString(err);
                    TacticalArmoryMod.LOGGER.warn("Tactical shader first-draw GL error 0x{}", Integer.toHexString(err));
                    if (err == GL11.GL_INVALID_OPERATION) {
                        glBroken = true;
                    }
                }
            }
        } catch (Throwable t) {
            lastStatus = "Error: " + t.getClass().getSimpleName();
            TacticalArmoryMod.LOGGER.warn("Disabling shader pass after exception: {}", t.getMessage());
            glBroken = true;
        } finally {
            GL30.glBindVertexArray(prevVao);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, prevVbo);
            GL20.glUseProgram(prevProg);
            GL13.glActiveTexture(prevActiveTex);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, prevTex);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, prevFbo);
            GL11.glViewport(VIEWPORT_BUF[0], VIEWPORT_BUF[1], VIEWPORT_BUF[2], VIEWPORT_BUF[3]);
            GL11.glDepthMask(true);
            GL11.glColorMask(true, true, true, true);
            if (wasDepth) GL11.glEnable(GL11.GL_DEPTH_TEST); else GL11.glDisable(GL11.GL_DEPTH_TEST);
            if (wasBlend) GL11.glEnable(GL11.GL_BLEND); else GL11.glDisable(GL11.GL_BLEND);
            if (wasCull) GL11.glEnable(GL11.GL_CULL_FACE); else GL11.glDisable(GL11.GL_CULL_FACE);
            if (wasScissor) GL11.glEnable(GL11.GL_SCISSOR_TEST); else GL11.glDisable(GL11.GL_SCISSOR_TEST);
        }
    }

    private static void disposeProgram() {
        if (programId != 0) {
            GL20.glDeleteProgram(programId);
            programId = 0;
        }
    }

    private TacticalShaderLoader() {}
}
