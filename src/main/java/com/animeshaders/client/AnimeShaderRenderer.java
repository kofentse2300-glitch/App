package com.animeshaders.client;

import com.animeshaders.AnimeConfig;
import com.animeshaders.AnimeShaders;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;

/** Owns the post-processing chain built from the active shader pack. */
public final class AnimeShaderRenderer {
    public static final AnimeShaderRenderer INSTANCE = new AnimeShaderRenderer();

    private PostChain chain;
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
            AnimeShaders.LOGGER.info("Anime shader chain loaded from pack '{}'", AnimeShaderLoader.INSTANCE.active().id());
        } catch (Exception e) {
            chain = null;
            error = String.valueOf(e.getMessage());
            AnimeShaders.LOGGER.error("Failed to load anime shader pack '{}'", AnimeShaderLoader.INSTANCE.active().id(), e);
        }
    }

    public void close() {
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
            chain.setUniform("WindTime", (float) (WindController.seconds % 1024.0));
            chain.setUniform("WindX", dir[0]);
            chain.setUniform("WindY", dir[1]);
            chain.setUniform("WindPower", power);
            chain.setUniform("Far", Math.max(64f, mc.options.getEffectiveRenderDistance() * 16f * 4f));
            chain.setUniform("Outline", AnimeConfig.OUTLINE.get().floatValue());
            chain.setUniform("CelBands", AnimeConfig.CEL_BANDS.get().floatValue());
            chain.setUniform("Saturation", AnimeConfig.SATURATION.get().floatValue());
            chain.setUniform("Glow", AnimeConfig.GLOW.get().floatValue());
            chain.setUniform("Streaks", AnimeConfig.STREAKS.get().floatValue());
            chain.setUniform("Petals", AnimeConfig.PETALS.get().floatValue());
            chain.process(partialTick);
            mc.getMainRenderTarget().bindWrite(false);
        } catch (Exception e) {
            AnimeShaders.LOGGER.error("Anime shader render failed, disabling chain", e);
            error = String.valueOf(e.getMessage());
            close();
        }
    }
}
