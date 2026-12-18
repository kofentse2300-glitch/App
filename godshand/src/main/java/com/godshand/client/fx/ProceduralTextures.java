package com.godshand.client.fx;

import com.godshand.GodsHandMod;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.Random;

/**
 * Generates crisp anti-aliased procedural RGBA textures at runtime so VFX never look like
 * blocky vanilla Minecraft particles.
 */
public final class ProceduralTextures {
    public static ResourceLocation SOFT_GLOW;
    public static ResourceLocation SHOCK_RING;
    public static ResourceLocation SMOKE_PUFF;
    public static ResourceLocation STREAK;
    public static ResourceLocation SIGIL;
    public static ResourceLocation PLANET_ALBEDO;
    public static ResourceLocation PLANET_CLOUDS;
    public static ResourceLocation ASTEROID_ROCK;
    public static ResourceLocation BLOOD_VEIN;

    private static boolean initialized = false;

    private ProceduralTextures() {}

    public static void ensureInitialized() {
        if (initialized) return;
        initialized = true;

        SOFT_GLOW = register("proc_soft_glow", makeSoftGlow(128));
        SHOCK_RING = register("proc_shock_ring", makeShockRing(256));
        SMOKE_PUFF = register("proc_smoke_puff", makeSmokePuff(128));
        STREAK = register("proc_streak", makeStreak(64, 128));
        SIGIL = register("proc_sigil", makeSigil(256));
        PLANET_ALBEDO = register("proc_planet_albedo", makePlanetAlbedo(512, 256));
        PLANET_CLOUDS = register("proc_planet_clouds", makePlanetClouds(256, 128));
        ASTEROID_ROCK = register("proc_asteroid_rock", makeAsteroidRock(256));
        BLOOD_VEIN = register("proc_blood_vein", makeBloodVein(256));
    }

    private static ResourceLocation register(String name, NativeImage img) {
        ResourceLocation id = GodsHandMod.id(name);
        DynamicTexture tex = new DynamicTexture(img);
        tex.setFilter(true, false);
        Minecraft.getInstance().getTextureManager().register(id, tex);
        return id;
    }

    private static int rgba(int r, int g, int b, int a) {
        return ((clamp255(a)) << 24) | ((clamp255(b)) << 16) | ((clamp255(g)) << 8) | clamp255(r);
    }

    private static int clamp255(int v) {
        return v < 0 ? 0 : Math.min(255, v);
    }

    private static double hash(int x, int y, int seed) {
        int n = x * 374761393 + y * 668265263 + seed * 1442695041;
        n = (n ^ (n >> 13)) * 1274126177;
        return ((n ^ (n >> 16)) & 0xFFFF) / 65535.0;
    }

    private static double valueNoise(double x, double y, int seed) {
        int xi = (int) Math.floor(x);
        int yi = (int) Math.floor(y);
        double xf = x - xi;
        double yf = y - yi;
        double u = xf * xf * (3.0 - 2.0 * xf);
        double v = yf * yf * (3.0 - 2.0 * yf);
        double a = hash(xi, yi, seed);
        double b = hash(xi + 1, yi, seed);
        double c = hash(xi, yi + 1, seed);
        double d = hash(xi + 1, yi + 1, seed);
        return lerp(lerp(a, b, u), lerp(c, d, u), v);
    }

    private static double fbm(double x, double y, int seed, int octaves) {
        double sum = 0.0;
        double amp = 0.5;
        double freq = 1.0;
        double norm = 0.0;
        for (int i = 0; i < octaves; i++) {
            sum += valueNoise(x * freq, y * freq, seed + i * 31) * amp;
            norm += amp;
            freq *= 2.04;
            amp *= 0.5;
        }
        return sum / norm;
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private static double smoothstep(double edge0, double edge1, double x) {
        double t = Math.max(0.0, Math.min(1.0, (x - edge0) / (edge1 - edge0)));
        return t * t * (3.0 - 2.0 * t);
    }

    private static NativeImage makeSoftGlow(int size) {
        NativeImage img = new NativeImage(size, size, false);
        double half = size * 0.5;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double dx = (x + 0.5 - half) / half;
                double dy = (y + 0.5 - half) / half;
                double d = Math.sqrt(dx * dx + dy * dy);
                double core = Math.exp(-d * d * 8.0);
                double halo = Math.exp(-d * d * 2.4) * 0.7;
                double edge = 1.0 - smoothstep(0.75, 1.0, d);
                double a = Math.min(1.0, (core * 0.75 + halo * 0.65) * edge);
                int lum = (int) (200 + 55 * Math.min(1.0, core * 1.4));
                img.setPixelRGBA(x, y, rgba(lum, lum, lum, (int) (a * 255)));
            }
        }
        return img;
    }

    private static NativeImage makeShockRing(int size) {
        NativeImage img = new NativeImage(size, size, false);
        double half = size * 0.5;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double dx = (x + 0.5 - half) / half;
                double dy = (y + 0.5 - half) / half;
                double d = Math.sqrt(dx * dx + dy * dy);
                double angle = Math.atan2(dy, dx);
                double n = fbm(Math.cos(angle) * 3.0 + 4.0, Math.sin(angle) * 3.0 + 4.0, 17, 4);
                double ringPos = 0.72 + (n - 0.5) * 0.08;
                double dist = Math.abs(d - ringPos);
                double sharp = Math.exp(-dist * dist * 165.0);
                double soft = Math.exp(-dist * dist * 24.0) * 0.55;
                double outerFade = 1.0 - smoothstep(0.9, 1.0, d);
                double a = Math.min(1.0, (sharp + soft) * outerFade);
                img.setPixelRGBA(x, y, rgba(255, 255, 255, (int) (a * 255)));
            }
        }
        return img;
    }

    private static NativeImage makeSmokePuff(int size) {
        NativeImage img = new NativeImage(size, size, false);
        double half = size * 0.5;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double dx = (x + 0.5 - half) / half;
                double dy = (y + 0.5 - half) / half;
                double d = Math.sqrt(dx * dx + dy * dy);
                double n = fbm(dx * 2.6 + 5.0, dy * 2.6 + 5.0, 91, 5);
                double radial = 1.0 - smoothstep(0.25, 0.96, d + (n - 0.5) * 0.42);
                double light = 0.55 + 0.45 * (-dy * 0.5 + 0.5) * (0.6 + 0.4 * n);
                int lum = (int) (185 + 70 * light);
                img.setPixelRGBA(x, y, rgba(lum, lum, lum, (int) (Math.max(0.0, radial) * 235)));
            }
        }
        return img;
    }

    private static NativeImage makeStreak(int w, int h) {
        NativeImage img = new NativeImage(w, h, false);
        for (int y = 0; y < h; y++) {
            double v = (y + 0.5) / h; // 0 = head, 1 = tail
            double taper = v < 0.16 ? smoothstep(0.0, 0.16, v) : Math.pow(1.0 - v, 1.45);
            double halfWidth = Math.max(0.08, 0.48 * taper);
            for (int x = 0; x < w; x++) {
                double u = Math.abs((x + 0.5) / w - 0.5) * 2.0;
                double core = Math.exp(-Math.pow(u / halfWidth, 2.2) * 3.0);
                double a = core * taper;
                img.setPixelRGBA(x, y, rgba(255, 255, 255, (int) (Math.min(1.0, a) * 255)));
            }
        }
        return img;
    }

    private static NativeImage makeSigil(int size) {
        NativeImage img = new NativeImage(size, size, false);
        double half = size * 0.5;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double dx = (x + 0.5 - half) / half;
                double dy = (y + 0.5 - half) / half;
                double d = Math.sqrt(dx * dx + dy * dy);
                double ang = Math.atan2(dy, dx);

                double ring1 = Math.exp(-Math.pow(d - 0.90, 2) * 1800.0);
                double ring2 = Math.exp(-Math.pow(d - 0.80, 2) * 2400.0);
                double ring3 = Math.exp(-Math.pow(d - 0.52, 2) * 2100.0);
                double ticks = (d > 0.80 && d < 0.90) ? Math.pow(Math.max(0.0, Math.cos(ang * 24.0)), 14.0) : 0.0;

                // Six-pointed celestial star geometry
                double star = 0.0;
                for (int k = 0; k < 2; k++) {
                    double rot = k * (Math.PI / 3.0);
                    double best = 999.0;
                    for (int s = 0; s < 3; s++) {
                        double a1 = rot + s * (2.0 * Math.PI / 3.0);
                        double a2 = rot + (s + 1) * (2.0 * Math.PI / 3.0);
                        double dist = distToSegment(dx, dy,
                                Math.cos(a1) * 0.78, Math.sin(a1) * 0.78,
                                Math.cos(a2) * 0.78, Math.sin(a2) * 0.78);
                        best = Math.min(best, dist);
                    }
                    star = Math.max(star, Math.exp(-best * best * 2200.0));
                }

                // Inner rune arcs
                double innerArc = (d > 0.56 && d < 0.73) ? Math.pow(Math.max(0.0, Math.sin(ang * 12.0)), 10.0) * 0.8 : 0.0;
                double centerGlow = Math.exp(-d * d * 18.0) * 0.65;
                double a = Math.min(1.0, ring1 + ring2 + ring3 + ticks * 0.9 + star + innerArc + centerGlow);
                img.setPixelRGBA(x, y, rgba(255, 245, 220, (int) (a * 255)));
            }
        }
        return img;
    }

    private static double distToSegment(double px, double py, double x1, double y1, double x2, double y2) {
        double vx = x2 - x1, vy = y2 - y1;
        double wx = px - x1, wy = py - y1;
        double len2 = vx * vx + vy * vy;
        double t = len2 < 1e-6 ? 0.0 : Math.max(0.0, Math.min(1.0, (wx * vx + wy * vy) / len2));
        double cx = x1 + t * vx - px;
        double cy = y1 + t * vy - py;
        return Math.sqrt(cx * cx + cy * cy);
    }

    private static NativeImage makePlanetAlbedo(int w, int h) {
        NativeImage img = new NativeImage(w, h, false);
        Random rand = new Random(421337L);
        for (int y = 0; y < h; y++) {
            double lat = (y + 0.5) / h; // 0 = north pole, 1 = south pole
            double polar = Math.abs(lat - 0.5) * 2.0;
            for (int x = 0; x < w; x++) {
                // Tile seamlessly along X using quantized angle sampling (subtle blocky Minecraft biome vibe!)
                double lon = (x + 0.5) / w * Math.PI * 2.0;
                double qx = Math.floor((x / 3.0)) * 3.0 / w;
                double qy = Math.floor((y / 3.0)) * 3.0 / h;
                double qlon = qx * Math.PI * 2.0;
                double sx = Math.cos(qlon) * 1.9 + 5.0;
                double sy = Math.sin(qlon) * 1.9 + qy * 4.2 + 3.0;
                double cont = fbm(sx, sy, 13, 5);
                double detail = fbm(Math.cos(lon) * 6.0 + 10.0, Math.sin(lon) * 6.0 + lat * 12.0, 29, 3);
                double arid = fbm(sx * 1.6 + 2.0, sy * 1.6 + 7.0, 73, 3);

                int r, g, b;
                if (polar > 0.84 + (detail - 0.5) * 0.14) {
                    // Snow / ice cap
                    r = 225; g = 238; b = 248;
                } else if (cont < 0.49) {
                    // Ocean with subtle depth bands
                    double depth = (0.49 - cont) / 0.49;
                    r = (int) lerp(26, 8, depth);
                    g = (int) lerp(122, 42, depth);
                    b = (int) lerp(198, 122, depth);
                } else if (cont < 0.525) {
                    // Beach / sandstone coast
                    r = 210; g = 194; b = 136;
                } else if (arid > 0.60 && polar < 0.52) {
                    // Desert biome
                    r = (int) (198 + detail * 28);
                    g = (int) (172 + detail * 22);
                    b = (int) (108 + detail * 15);
                } else if (cont > 0.72) {
                    // Mountain peaks
                    double peak = (cont - 0.72) / 0.28;
                    r = (int) lerp(115, 225, peak);
                    g = (int) lerp(118, 232, peak);
                    b = (int) lerp(124, 240, peak);
                } else {
                    // Lush Minecraft grass/forest plains
                    boolean forest = detail > 0.54;
                    r = forest ? (int) (46 + detail * 22) : (int) (78 + detail * 30);
                    g = forest ? (int) (112 + detail * 28) : (int) (158 + detail * 32);
                    b = forest ? (int) (44 + detail * 16) : (int) (56 + detail * 18);

                    // Subtle golden village / torch speckles on night-side feel
                    if (rand.nextFloat() < 0.0045f) {
                        r = 255; g = 214; b = 120;
                    }
                }
                img.setPixelRGBA(x, y, rgba(r, g, b, 255));
            }
        }
        return img;
    }

    private static NativeImage makePlanetClouds(int w, int h) {
        NativeImage img = new NativeImage(w, h, false);
        for (int y = 0; y < h; y++) {
            double lat = (y + 0.5) / h;
            for (int x = 0; x < w; x++) {
                double lon = (x + 0.5) / w * Math.PI * 2.0;
                double n = fbm(Math.cos(lon) * 2.8 + 3.0, Math.sin(lon) * 2.8 + lat * 6.5, 199, 5);
                double a = smoothstep(0.50, 0.74, n);
                img.setPixelRGBA(x, y, rgba(246, 250, 255, (int) (a * 175)));
            }
        }
        return img;
    }

    private static NativeImage makeAsteroidRock(int size) {
        NativeImage img = new NativeImage(size, size, false);
        for (int y = 0; y < size; y++) {
            double v = (y + 0.5) / size;
            for (int x = 0; x < size; x++) {
                double u = (x + 0.5) / size;
                double lon = u * Math.PI * 2.0;
                double n = fbm(Math.cos(lon) * 3.5 + 8.0, Math.sin(lon) * 3.5 + v * 7.0, 311, 5);
                double crack = Math.abs(fbm(Math.cos(lon) * 6.0 + 1.0, Math.sin(lon) * 6.0 + v * 12.0, 613, 4) - 0.5);
                double magma = 1.0 - smoothstep(0.015, 0.085, crack);

                int br = (int) (36 + n * 58);
                int bg = (int) (30 + n * 48);
                int bb = (int) (32 + n * 44);
                int r = (int) lerp(br, 255, magma);
                int g = (int) lerp(bg, 118 + n * 80, magma);
                int b = (int) lerp(bb, 28, magma);
                img.setPixelRGBA(x, y, rgba(r, g, b, 255));
            }
        }
        return img;
    }

    private static NativeImage makeBloodVein(int size) {
        NativeImage img = new NativeImage(size, size, false);
        for (int y = 0; y < size; y++) {
            double v = (y + 0.5) / size;
            for (int x = 0; x < size; x++) {
                double u = (x + 0.5) / size;
                double lon = u * Math.PI * 2.0;
                double base = fbm(Math.cos(lon) * 2.8 + 4.0, Math.sin(lon) * 2.8 + v * 5.6, 809, 5);
                double ridge = Math.abs(fbm(Math.cos(lon) * 5.2 + 9.0, Math.sin(lon) * 5.2 + v * 9.0, 991, 4) - 0.5);
                double vein = 1.0 - smoothstep(0.02, 0.11, ridge);

                int r = (int) lerp(108 + base * 88, 22, vein * 0.85);
                int g = (int) lerp(6 + base * 16, 4, vein);
                int b = (int) lerp(14 + base * 18, 10, vein);
                // Glossy highlights on raised clot ridges
                if (base > 0.72) {
                    r = (int) lerp(r, 235, (base - 0.72) * 2.0);
                    g = (int) lerp(g, 52, (base - 0.72) * 1.4);
                    b = (int) lerp(b, 60, (base - 0.72) * 1.2);
                }
                img.setPixelRGBA(x, y, rgba(r, g, b, 238));
            }
        }
        return img;
    }
}
