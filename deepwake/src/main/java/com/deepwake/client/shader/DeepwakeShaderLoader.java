package com.deepwake.client.shader;

import com.deepwake.DeepwakeMod;
import com.deepwake.core.ShaderManifestParser;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceProvider;
import net.minecraftforge.client.event.RegisterShadersEvent;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Custom GLSL shader loader for Deepwake.
 * Loads built-in ocean shaders through Forge's RegisterShadersEvent AND scans
 * <gamedir>/deepwake_shaders/ for external user shader packs validated by ShaderManifestParser.
 */
public final class DeepwakeShaderLoader {
    private static ShaderInstance oceanShader = null;
    private static ShaderManifestParser.ShaderPackInfo activePack = null;
    private static final List<ShaderManifestParser.ShaderPackInfo> externalPacks = new ArrayList<>();

    private DeepwakeShaderLoader() {}

    public static ShaderInstance getOceanShader() {
        return oceanShader;
    }

    public static ShaderManifestParser.ShaderPackInfo getActivePack() {
        return activePack;
    }

    public static void onRegisterShaders(RegisterShadersEvent event) {
        ResourceProvider provider = event.getResourceProvider();
        try {
            Optional<Resource> manifestRes = provider.getResource(new ResourceLocation(DeepwakeMod.MODID, "shaders/deepwake_pack.json"));
            if (manifestRes.isPresent()) {
                try (var in = manifestRes.get().open()) {
                    String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                    ShaderManifestParser.ShaderPackInfo info = ShaderManifestParser.parse(json);
                    if (info.isValid()) {
                        activePack = info;
                        DeepwakeMod.LOGGER.info("Loaded Deepwake shader pack manifest: {}", info.displayName);
                    } else {
                        DeepwakeMod.LOGGER.warn("Invalid built-in shader manifest: {}", info.errors);
                    }
                }
            }
            event.registerShader(
                    new ShaderInstance(provider, new ResourceLocation(DeepwakeMod.MODID, "deepwake_ocean"), DefaultVertexFormat.POSITION_COLOR_TEX),
                    shader -> oceanShader = shader
            );
        } catch (IOException ex) {
            DeepwakeMod.LOGGER.warn("Deepwake custom shader fallback active: {}", ex.getMessage());
        }
        scanExternalPacks();
    }

    public static int scanExternalPacks() {
        externalPacks.clear();
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.gameDirectory == null) return 0;
        Path dir = mc.gameDirectory.toPath().resolve("deepwake_shaders");
        try {
            if (!Files.exists(dir)) {
                Files.createDirectories(dir);
                return 0;
            }
            try (var stream = Files.list(dir)) {
                stream.filter(p -> p.toString().endsWith(".json")).forEach(p -> {
                    try {
                        String text = Files.readString(p, StandardCharsets.UTF_8);
                        ShaderManifestParser.ShaderPackInfo info = ShaderManifestParser.parse(text);
                        if (info.isValid()) {
                            externalPacks.add(info);
                        }
                    } catch (IOException ignored) {}
                });
            }
        } catch (IOException ex) {
            DeepwakeMod.LOGGER.warn("Could not scan deepwake_shaders folder: {}", ex.getMessage());
        }
        return externalPacks.size();
    }
}
