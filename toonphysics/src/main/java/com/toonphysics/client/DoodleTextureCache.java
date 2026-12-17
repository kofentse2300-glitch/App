package com.toonphysics.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.toonphysics.core.ShapeRecognizer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/** Caches 16x16 freehand player doodles as crisp DynamicTextures on the client. */
public final class DoodleTextureCache {
    private static final int MAX_ENTRIES = 64;
    private static final Map<Integer, Entry> CACHE = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Integer, Entry> eldest) {
            if (size() > MAX_ENTRIES) {
                eldest.getValue().tex.close();
                return true;
            }
            return false;
        }
    };

    private record Entry(DynamicTexture tex, ResourceLocation loc) {}

    private DoodleTextureCache() {}

    public static ResourceLocation getOrUpload(byte[] rawPixels) {
        byte[] norm = ShapeRecognizer.normalize(rawPixels);
        int key = Arrays.hashCode(norm);
        Entry existing = CACHE.get(key);
        if (existing != null) return existing.loc;

        NativeImage img = new NativeImage(ShapeRecognizer.SIZE, ShapeRecognizer.SIZE, true);
        for (int y = 0; y < ShapeRecognizer.SIZE; y++) {
            for (int x = 0; x < ShapeRecognizer.SIZE; x++) {
                img.setPixelRGBA(x, y, ShapeRecognizer.abgrFor(norm[y * ShapeRecognizer.SIZE + x]));
            }
        }
        DynamicTexture dyn = new DynamicTexture(img);
        dyn.setFilter(false, false); // crisp nearest-neighbor pixel art
        ResourceLocation loc = Minecraft.getInstance().getTextureManager()
                .register("toonphysics_doodle_" + Integer.toUnsignedString(key), dyn);
        CACHE.put(key, new Entry(dyn, loc));
        return loc;
    }
}
