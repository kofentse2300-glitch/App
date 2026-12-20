package com.jujutsukaisen.client.render;

import com.jujutsukaisen.JujutsuKaisenMod;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Generates smooth procedural in-memory textures for custom emissive and additive RenderTypes
 * so energy spheres, swirls, and glows render cleanly without missing-texture checkerboards.
 */
public final class TextureAssets {
    private static ResourceLocation energySwirlTex;
    private static ResourceLocation softGlowTex;
    private static boolean initialized = false;

    public static void ensureInitialized() {
        if (initialized) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getTextureManager() == null) {
            return;
        }
        initialized = true;
        energySwirlTex = registerProceduralTexture(mc, "procedural_energy_swirl", buildEnergySwirlImage(128));
        softGlowTex = registerProceduralTexture(mc, "procedural_soft_glow", buildSoftGlowImage(64));
    }

    public static ResourceLocation getEnergySwirlTexture() {
        ensureInitialized();
        return energySwirlTex != null
                ? energySwirlTex
                : new ResourceLocation(JujutsuKaisenMod.MOD_ID, "textures/vfx/energy_swirl.png");
    }

    public static ResourceLocation getSoftGlowTexture() {
        ensureInitialized();
        return softGlowTex != null
                ? softGlowTex
                : new ResourceLocation(JujutsuKaisenMod.MOD_ID, "textures/vfx/soft_glow.png");
    }

    private static ResourceLocation registerProceduralTexture(Minecraft mc, String name, NativeImage image) {
        DynamicTexture texture = new DynamicTexture(image);
        texture.setFilter(true, false);
        ResourceLocation id = new ResourceLocation(JujutsuKaisenMod.MOD_ID, name);
        mc.getTextureManager().register(id, texture);
        return id;
    }

    private static NativeImage buildEnergySwirlImage(int size) {
        NativeImage img = new NativeImage(NativeImage.Format.RGBA, size, size, false);
        for (int y = 0; y < size; y++) {
            float ny = (float) y / size;
            for (int x = 0; x < size; x++) {
                float nx = (float) x / size;
                // Tileable layered trig waves creating flowing anime cursed energy streaks
                double a = Math.sin((nx * 2.0 + ny * 1.0) * Math.PI * 2.0);
                double b = Math.sin((nx * 3.0 - ny * 4.0) * Math.PI * 2.0 + a * 1.35);
                double c = Math.cos((nx * 5.0 + ny * 2.0) * Math.PI * 2.0 - b * 0.8);
                double ridge = Math.pow(0.5 + 0.5 * (0.45 * a + 0.35 * b + 0.20 * c), 1.65);

                int luminance = clamp255((int) (130 + ridge * 125));
                int alpha = clamp255((int) (75 + ridge * 180));
                // ABGR byte order expected by NativeImage.setPixelRGBA
                int abgr = (alpha << 24) | (luminance << 16) | (luminance << 8) | luminance;
                img.setPixelRGBA(x, y, abgr);
            }
        }
        return img;
    }

    private static NativeImage buildSoftGlowImage(int size) {
        NativeImage img = new NativeImage(NativeImage.Format.RGBA, size, size, false);
        float half = (size - 1) * 0.5F;
        for (int y = 0; y < size; y++) {
            float dy = (y - half) / half;
            for (int x = 0; x < size; x++) {
                float dx = (x - half) / half;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                float falloff = Math.max(0.0F, 1.0F - dist);
                float core = (float) Math.pow(falloff, 2.2);
                int alpha = clamp255((int) (core * 255.0F));
                int abgr = (alpha << 24) | 0x00FFFFFF;
                img.setPixelRGBA(x, y, abgr);
            }
        }
        return img;
    }

    private static int clamp255(int v) {
        return Math.max(0, Math.min(255, v));
    }

    private TextureAssets() {}
}
