package com.jujutsukaisen.client.render;

import com.jujutsukaisen.JujutsuKaisenMod;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Generates crisp procedural in-memory textures for custom emissive, additive, and translucent
 * RenderTypes so every GeckoLib 3D VFX entity and the Malevolent Shrine render cleanly out of the box.
 */
public final class TextureAssets {
    private static ResourceLocation energySwirlTex;
    private static ResourceLocation softGlowTex;
    private static ResourceLocation slashBladeTex;
    private static ResourceLocation domainInkTex;
    private static ResourceLocation shrineObsidianTex;
    private static ResourceLocation shrineGlowMaskTex;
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
        energySwirlTex = register(mc, "procedural_energy_swirl", buildEnergySwirlImage(128));
        softGlowTex = register(mc, "procedural_soft_glow", buildSoftGlowImage(64));
        slashBladeTex = register(mc, "procedural_slash_blade", buildSlashBladeImage(128));
        domainInkTex = register(mc, "procedural_domain_ink", buildDomainInkImage(128));
        shrineObsidianTex = register(mc, "procedural_shrine_obsidian", buildShrineObsidianImage(256));
        shrineGlowMaskTex = register(mc, "procedural_shrine_glow_mask", buildShrineGlowMaskImage(256));
    }

    public static ResourceLocation getEnergySwirlTexture() {
        ensureInitialized();
        return fallback(energySwirlTex, "textures/vfx/energy_swirl.png");
    }

    public static ResourceLocation getSoftGlowTexture() {
        ensureInitialized();
        return fallback(softGlowTex, "textures/vfx/soft_glow.png");
    }

    public static ResourceLocation getSlashBladeTexture() {
        ensureInitialized();
        return fallback(slashBladeTex, "textures/vfx/slash_blade.png");
    }

    public static ResourceLocation getDomainInkTexture() {
        ensureInitialized();
        return fallback(domainInkTex, "textures/vfx/domain_ink.png");
    }

    public static ResourceLocation getShrineObsidianTexture() {
        ensureInitialized();
        return fallback(shrineObsidianTex, "textures/entity/malevolent_shrine.png");
    }

    public static ResourceLocation getShrineGlowMaskTexture() {
        ensureInitialized();
        return fallback(shrineGlowMaskTex, "textures/entity/malevolent_shrine_glow.png");
    }

    private static ResourceLocation fallback(ResourceLocation loaded, String path) {
        return loaded != null ? loaded : new ResourceLocation(JujutsuKaisenMod.MOD_ID, path);
    }

    private static ResourceLocation register(Minecraft mc, String name, NativeImage image) {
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
                double a = Math.sin((nx * 2.0 + ny * 1.0) * Math.PI * 2.0);
                double b = Math.sin((nx * 3.0 - ny * 4.0) * Math.PI * 2.0 + a * 1.35);
                double c = Math.cos((nx * 5.0 + ny * 2.0) * Math.PI * 2.0 - b * 0.8);
                double ridge = Math.pow(0.5 + 0.5 * (0.45 * a + 0.35 * b + 0.20 * c), 1.65);

                int lum = clamp255((int) (135 + ridge * 120));
                int alpha = clamp255((int) (80 + ridge * 175));
                img.setPixelRGBA(x, y, packAbgr(alpha, lum, lum, lum));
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
                int alpha = clamp255((int) (Math.pow(falloff, 2.2) * 255.0));
                img.setPixelRGBA(x, y, packAbgr(alpha, 255, 255, 255));
            }
        }
        return img;
    }

    private static NativeImage buildSlashBladeImage(int size) {
        NativeImage img = new NativeImage(NativeImage.Format.RGBA, size, size, false);
        for (int y = 0; y < size; y++) {
            float ny = (float) y / size;
            for (int x = 0; x < size; x++) {
                float nx = (float) x / size;
                double streak = 0.5 + 0.5 * Math.sin(nx * 24.0 + Math.sin(ny * 8.0) * 1.4);
                double edge = Math.pow(1.0 - Math.abs(ny * 2.0 - 1.0), 0.7);
                double intensity = Math.min(1.0, edge * (0.65 + 0.45 * streak));
                int lum = clamp255((int) (180 + intensity * 75));
                int alpha = clamp255((int) (110 + intensity * 145));
                img.setPixelRGBA(x, y, packAbgr(alpha, lum, lum, lum));
            }
        }
        return img;
    }

    private static NativeImage buildDomainInkImage(int size) {
        NativeImage img = new NativeImage(NativeImage.Format.RGBA, size, size, false);
        for (int y = 0; y < size; y++) {
            float ny = (float) y / size;
            for (int x = 0; x < size; x++) {
                float nx = (float) x / size;
                double wave = Math.sin((nx * 4.0 + ny * 2.0) * Math.PI * 2.0);
                double ripple = Math.cos((nx * 6.0 - ny * 5.0) * Math.PI * 2.0 + wave * 1.1);
                double vein = Math.pow(Math.abs(ripple), 4.0);
                int r = clamp255((int) (14 + vein * 150));
                int g = clamp255((int) (10 + vein * 110));
                int b = clamp255((int) (28 + vein * 210));
                int a = clamp255((int) (135 + vein * 95));
                img.setPixelRGBA(x, y, packAbgr(a, r, g, b));
            }
        }
        return img;
    }

    private static NativeImage buildShrineObsidianImage(int size) {
        NativeImage img = new NativeImage(NativeImage.Format.RGBA, size, size, false);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int r = 24, g = 18, b = 22;
                // Bone teeth & ox skull UV region (x >= 175, y < 90)
                if (x >= 175 && y < 90) {
                    int grain = (int) (Math.sin(x * 0.45) * 10 + Math.cos(y * 0.35) * 8);
                    r = clamp255(214 + grain);
                    g = clamp255(202 + grain);
                    b = clamp255(184 + grain);
                } else if (y >= 165 && y < 220) {
                    // Lacquered blood-crimson roof eaves
                    int tile = ((x / 10 + y / 8) % 2 == 0) ? 16 : -8;
                    r = clamp255(118 + tile);
                    g = clamp255(18 + tile / 3);
                    b = clamp255(26 + tile / 3);
                } else {
                    // Dark shrine obsidian with subtle crimson veins
                    double vein = Math.sin(x * 0.11 + Math.sin(y * 0.08) * 2.2);
                    int v = vein > 0.78 ? 60 : 0;
                    int stone = ((x / 16) ^ (y / 16)) & 1;
                    r = clamp255(28 + stone * 8 + v);
                    g = clamp255(18 + stone * 5);
                    b = clamp255(22 + stone * 6 + v / 4);
                }
                // Bright glowing eyes & cursed seal halo UV patch
                if (x >= 198 && y < 38) {
                    r = 255;
                    g = 48;
                    b = 62;
                }
                img.setPixelRGBA(x, y, packAbgr(255, r, g, b));
            }
        }
        return img;
    }

    private static NativeImage buildShrineGlowMaskImage(int size) {
        NativeImage img = new NativeImage(NativeImage.Format.RGBA, size, size, false);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                // Only light up the twin eyes and floating ridge seal halo
                if (x >= 198 && y < 38) {
                    img.setPixelRGBA(x, y, packAbgr(255, 255, 44, 58));
                } else {
                    img.setPixelRGBA(x, y, packAbgr(0, 0, 0, 0));
                }
            }
        }
        return img;
    }

    private static int packAbgr(int a, int r, int g, int b) {
        return (clamp255(a) << 24) | (clamp255(b) << 16) | (clamp255(g) << 8) | clamp255(r);
    }

    private static int clamp255(int v) {
        return Math.max(0, Math.min(255, v));
    }

    private TextureAssets() {}
}
