package com.realballistics.client.shader;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * In-game Shader Loader & Performance Settings screen (Key: O).
 * Optimized for quick touch/click toggling on Zalith Launcher.
 */
public class ShaderSettingsScreen extends Screen {
    private float exposure;
    private float bloom;
    private float fog;
    private float warmth;

    public ShaderSettingsScreen() {
        super(Component.literal("RealBallistics Shader Loader"));
        ShaderProfile p = RBShaderLoader.getActiveProfile();
        this.exposure = p.exposure;
        this.bloom = p.bloomStrength;
        this.fog = p.fogStrength;
        this.warmth = p.sunWarmth;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int startY = 48;

        List<ShaderProfile> profiles = RBShaderLoader.getProfiles();
        ShaderProfile active = RBShaderLoader.getActiveProfile();

        for (int i = 0; i < Math.min(6, profiles.size()); i++) {
            ShaderProfile p = profiles.get(i);
            boolean selected = p.id.equalsIgnoreCase(active.id);
            String label = (selected ? "> " : "") + p.name + (selected ? " <" : "");
            addRenderableWidget(Button.builder(Component.literal(label), btn -> {
                RBShaderLoader.selectPresetById(p.id);
                this.minecraft.setScreen(new ShaderSettingsScreen());
            }).bounds(centerX - 130, startY + i * 24, 260, 20).build());
        }

        int tuneY = startY + Math.min(6, profiles.size()) * 24 + 12;

        addRenderableWidget(Button.builder(Component.literal("Exposure -"), btn -> adjustExposure(-0.04f))
                .bounds(centerX - 130, tuneY, 62, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Exposure +"), btn -> adjustExposure(0.04f))
                .bounds(centerX - 64, tuneY, 62, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Bloom -"), btn -> adjustBloom(-0.06f))
                .bounds(centerX + 2, tuneY, 62, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Bloom +"), btn -> adjustBloom(0.06f))
                .bounds(centerX + 68, tuneY, 62, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Reload rbshaders/"), btn -> {
            RBShaderLoader.reloadAllProfiles();
            this.minecraft.setScreen(new ShaderSettingsScreen());
        }).bounds(centerX - 130, tuneY + 28, 128, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Done"), btn -> this.onClose())
                .bounds(centerX + 2, tuneY + 28, 128, 20).build());
    }

    private void adjustExposure(float delta) {
        ShaderProfile active = RBShaderLoader.getActiveProfile();
        active.exposure = Math.max(0.75f, Math.min(1.55f, active.exposure + delta));
        this.exposure = active.exposure;
    }

    private void adjustBloom(float delta) {
        ShaderProfile active = RBShaderLoader.getActiveProfile();
        active.bloomStrength = Math.max(0.0f, Math.min(0.70f, active.bloomStrength + delta));
        this.bloom = active.bloomStrength;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int centerX = this.width / 2;
        graphics.drawCenteredString(this.font, "REALBALLISTICS SHADER LOADER", centerX, 16, 0xF5B942);
        graphics.drawCenteredString(this.font,
                "Zalith-Friendly Single-Pass GLSL | " + RBShaderLoader.getLastStatus(),
                centerX, 30, 0xCCCCCC);

        ShaderProfile active = RBShaderLoader.getActiveProfile();
        int infoY = this.height - 34;
        graphics.drawCenteredString(this.font,
                String.format("Exposure: %.2f   Bloom: %.2f   Fog: %.2f   Warmth: %.2f",
                        active.exposure, active.bloomStrength, active.fogStrength, active.sunWarmth),
                centerX, infoY, 0xE6E6E6);
        graphics.drawCenteredString(this.font,
                "Drop custom .json shader packs into .minecraft/rbshaders/",
                centerX, infoY + 13, 0x8E9BA8);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
