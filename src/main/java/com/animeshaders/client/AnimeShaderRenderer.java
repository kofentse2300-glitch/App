package com.animeshaders.client;

import java.util.List;

import com.animeshaders.AnimeConfig;
import com.animeshaders.AnimeShaders;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.ResourceLocation;

/** Owns the post-processing chain built from the active shader pack. */
public final class AnimeShaderRenderer {
    public static final AnimeShaderRenderer INSTANCE = new AnimeShaderRenderer();

    private PostChain chain;
    private List<PostPass> passes = List.of();
    private int lastW = -1, lastH = -1;
    private String error = "";

    private AnimeShaderRenderer() {}

    public String error() { return error; }

    public boolean isActive() { return chain != null; }

    public void reload() {
        close();
        error = "";
        if (!AnimeConfig.ENABLED.get()) return;
        Minecraft mc = Minecraft.getInstance();
        try {
            chain = new PostChain(mc.getTextureManager(), AnimeShaderLoader.INSTANCE, mc.getMainRenderTarget(),
                    new ResourceLocation(AnimeShaders.MODID, AnimeShaderLoader.ENTRY));
            lastW = mc.getWindow().getWidth();
            lastH = mc.getWindow().getHeight();
            chain.resize(lastW, lastH);
            passes = findPasses(chain);
            AnimeShaders.LOGGER.info("Anime shader chain loaded from pack '{}'", AnimeShaderLoader.INSTANCE.active().id());
        } catch (Exception e) {
            chain = null;
            error = String.valueOf(e.getMessage());
            AnimeShaders.LOGGER.error("Failed to load anime shader pack '{}'", AnimeShaderLoader.INSTANCE.active().id(), e);
        }
    }

    /** PostChain keeps its passes in a private list; find it by type so this works on obfuscated runtimes too. */
    @SuppressWarnings("unchecked")
    private static List<PostPass> findPasses(PostChain c) throws ReflectiveOperationException {
        for (java.lang.reflect.Field f : PostChain.class.getDeclaredFields()) {
            if (List.class.isAssignableFrom(f.getType())) {
                f.setAccessible(true);
                List<?> l = (List<?>) f.get(c);
                if (!l.isEmpty() && l.get(0) instanceof PostPass) return (List<PostPass>) l;
            }
        }
        throw new IllegalStateException("Could not locate PostChain passes");
    }

    private void uniform(String name, float value) {
        for (PostPass p : passes) {
            p.getEffect().safeGetUniform(name).set(value);
        }
    }

    public void close() {
        passes = List.of();
        if (chain != null) {
            chain.close();
            chain = null;
        }
    }

    public void render(float partialTick) {
        if (chain == null || !AnimeConfig.ENABLED.get()) return;
        Minecraft mc = Minecraft.getInstance();
        try {
            int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
            if (w != lastW || h != lastH) {
                lastW = w;
                lastH = h;
                chain.resize(w, h);
            }
            float[] dir = WindController.screenDirection();
            float power = (float) Math.min(2.0, WindController.strength);
            uniform("WindTime", (float) (WindController.seconds % 1024.0));
            uniform("WindX", dir[0]);
            uniform("WindY", dir[1]);
            uniform("WindPower", power);
            uniform("Far", Math.max(64f, mc.options.getEffectiveRenderDistance() * 16f * 4f));
            uniform("Outline", AnimeConfig.OUTLINE.get().floatValue());
            uniform("CelBands", AnimeConfig.CEL_BANDS.get().floatValue());
            uniform("Saturation", AnimeConfig.SATURATION.get().floatValue());
            uniform("Glow", AnimeConfig.GLOW.get().floatValue());
            uniform("Streaks", AnimeConfig.STREAKS.get().floatValue());
            uniform("Petals", AnimeConfig.PETALS.get().floatValue());
            uniform("Posterize", AnimeConfig.POSTERIZE.get().floatValue());
            uniform("Paint", AnimeConfig.PAINT.get().floatValue());
            chain.process(partialTick);
            mc.getMainRenderTarget().bindWrite(false);
        } catch (Exception e) {
            AnimeShaders.LOGGER.error("Anime shader render failed, disabling chain", e);
            error = String.valueOf(e.getMessage());
            close();
        }
    }
}
