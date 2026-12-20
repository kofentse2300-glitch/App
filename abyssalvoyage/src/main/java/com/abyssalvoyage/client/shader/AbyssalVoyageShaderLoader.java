package com.abyssalvoyage.client.shader;

import com.abyssalvoyage.AbyssalVoyageMod;
import com.abyssalvoyage.core.ShaderManifestParser;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceProvider;
import net.minecraftforge.client.event.RegisterShadersEvent;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Custom GLSL shader loader optimized for BOTH desktop OpenGL 3.2+ and
 * mobile Android launchers (Zalith Launcher 2 / PojavLauncher / gl4es / Mali-G51 / Adreno).
 */
public final class AbyssalVoyageShaderLoader {
    public enum ShaderMode { AUTO, COMPAT, CUSTOM }

    private static ShaderInstance oceanShader = null;
    private static ShaderManifestParser.ShaderPackInfo activePack = null;
    private static final List<ShaderManifestParser.ShaderPackInfo> externalPacks = new ArrayList<>();
    private static ShaderMode mode = ShaderMode.AUTO;
    private static Boolean cachedMobileGl = null;

    private AbyssalVoyageShaderLoader() {}

    public static ShaderInstance getOceanShader() {
        return oceanShader;
    }

    public static ShaderManifestParser.ShaderPackInfo getActivePack() {
        return activePack;
    }

    public static ShaderMode getMode() {
        return mode;
    }

    public static void setMode(ShaderMode next) {
        if (next != null) {
            mode = next;
        }
    }

    /**
     * Detects gl4es / OpenGL ES / Mali / Adreno / PowerVR / GL 2.1 wrappers
     * such as Zalith Launcher 2 so we automatically pick the fastest, glitch-free shader path.
     */
    public static boolean isMobileOrGl4es() {
        if (cachedMobileGl != null) return cachedMobileGl;
        try {
            String renderer = String.valueOf(GL11.glGetString(GL11.GL_RENDERER)).toLowerCase(Locale.ROOT);
            String version = String.valueOf(GL11.glGetString(GL11.GL_VERSION)).toLowerCase(Locale.ROOT);
            boolean mobile = version.contains("gl4es")
                    || version.contains("opengles")
                    || version.contains("open gl es")
                    || version.startsWith("2.1")
                    || renderer.contains("mali")
                    || renderer.contains("adreno")
                    || renderer.contains("powervr")
                    || renderer.contains("zink")
                    || renderer.contains("virgl");
            cachedMobileGl = mobile;
            AbyssalVoyageMod.LOGGER.info("Abyssal Voyage GL probe: renderer='{}' version='{}' -> mobileOptimized={}", renderer, version, mobile);
        } catch (Throwable t) {
            cachedMobileGl = true;
        }
        return cachedMobileGl;
    }

    public static boolean shouldUseCustomShader() {
        if (oceanShader == null) return false;
        if (mode == ShaderMode.COMPAT) return false;
        if (mode == ShaderMode.CUSTOM) return true;
        // On AUTO: gl4es 1.1.5 / Mali-G51 renders far sharper & faster with our vertex-lit PositionColor shader path!
        return !isMobileOrGl4es();
    }

    public static void onRegisterShaders(RegisterShadersEvent event) {
        ResourceProvider provider = event.getResourceProvider();
        try {
            Optional<Resource> manifestRes = provider.getResource(new ResourceLocation(AbyssalVoyageMod.MODID, "shaders/abyssalvoyage_pack.json"));
            if (manifestRes.isPresent()) {
                try (var in = manifestRes.get().open()) {
                    String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                    ShaderManifestParser.ShaderPackInfo info = ShaderManifestParser.parse(json);
                    if (info.isValid()) {
                        activePack = info;
                        AbyssalVoyageMod.LOGGER.info("Loaded Abyssal Voyage shader pack manifest: {}", info.displayName);
                    }
                }
            }
            event.registerShader(
                    new ShaderInstance(provider, new ResourceLocation(AbyssalVoyageMod.MODID, "abyssalvoyage_ocean"), DefaultVertexFormat.POSITION_COLOR_TEX),
                    shader -> oceanShader = shader
            );
        } catch (Throwable ex) {
            oceanShader = null;
            AbyssalVoyageMod.LOGGER.warn("Abyssal Voyage using built-in gl4es-safe ocean shader path: {}", ex.getMessage());
        }
        scanExternalPacks();
    }

    public static int scanExternalPacks() {
        externalPacks.clear();
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.gameDirectory == null) return 0;
        Path dir = mc.gameDirectory.toPath().resolve("abyssalvoyage_shaders");
        try {
            if (!Files.exists(dir)) {
                Files.createDirectories(dir);
                return 0;
            }
            try (var stream = Files.list(dir)) {
                stream.filter(p -> p.toString().endsWith(".json")).forEach(p -> {
                    try {
                        ShaderManifestParser.ShaderPackInfo info = ShaderManifestParser.parse(Files.readString(p, StandardCharsets.UTF_8));
                        if (info.isValid()) externalPacks.add(info);
                    } catch (IOException ignored) {}
                });
            }
        } catch (IOException ignored) {}
        return externalPacks.size();
    }
}
