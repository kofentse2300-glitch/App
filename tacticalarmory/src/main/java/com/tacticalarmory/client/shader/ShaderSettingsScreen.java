package com.tacticalarmory.client.shader;

import com.tacticalarmory.client.ClientEvents;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

public class ShaderSettingsScreen extends Screen {
    public ShaderSettingsScreen() {
        super(Component.literal("Tactical Shaders & Body-Cam Settings"));
    }

    @Override
    protected void init() {
        super.init();
        int cx = this.width / 2;
        int y = 42;

        List<ShaderPackConfig> packs = TacticalShaderLoader.getPacks();
        int btnW = 160;
        for (int i = 0; i < packs.size(); i++) {
            ShaderPackConfig pack = packs.get(i);
            int col = i % 2;
            int row = i / 2;
            int x = cx - btnW - 4 + col * (btnW + 8);
            int by = y + row * 24;
            String label = (TacticalShaderLoader.getActivePack().id.equals(pack.id) ? "> " : "") + pack.name;
            addRenderableWidget(Button.builder(Component.literal(label), b -> {
                TacticalShaderLoader.selectPack(pack.id);
                this.rebuildWidgets();
            }).bounds(x, by, btnW, 20).build());
        }

        int slidersY = y + ((packs.size() + 1) / 2) * 24 + 14;
        addSlider(cx - 120, slidersY, "Exposure", TacticalShaderLoader.userExposure, 0.5F, 1.8F, v -> TacticalShaderLoader.userExposure = v);
        addSlider(cx - 120, slidersY + 24, "Contrast", TacticalShaderLoader.userContrast, 0.8F, 1.6F, v -> TacticalShaderLoader.userContrast = v);
        addSlider(cx - 120, slidersY + 48, "Bloom", TacticalShaderLoader.userBloom, 0.0F, 1.2F, v -> TacticalShaderLoader.userBloom = v);
        addSlider(cx - 120, slidersY + 72, "Vignette", TacticalShaderLoader.userVignette, 0.0F, 1.0F, v -> TacticalShaderLoader.userVignette = v);
        addSlider(cx - 120, slidersY + 96, "Body-Cam Intensity", ClientEvents.ANIM.bodyMotionIntensity, 0.0F, 1.6F, v -> ClientEvents.ANIM.bodyMotionIntensity = v);

        addRenderableWidget(Button.builder(Component.literal("Reload Packs From Disk"), b -> {
            TacticalShaderLoader.initializeAndScan();
            this.rebuildWidgets();
        }).bounds(cx - 120, slidersY + 128, 150, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(cx + 38, slidersY + 128, 82, 20).build());
    }

    private interface FloatSetter { void set(float v); }

    private void addSlider(int x, int y, String title, float current, float min, float max, FloatSetter setter) {
        double norm = Math.max(0.0, Math.min(1.0, (current - min) / (max - min)));
        addRenderableWidget(new AbstractSliderButton(x, y, 240, 20,
                Component.literal(title + ": " + String.format("%.2f", current)), norm) {
            @Override
            protected void updateMessage() {
                float val = (float) (min + this.value * (max - min));
                setMessage(Component.literal(title + ": " + String.format("%.2f", val)));
            }

            @Override
            protected void applyValue() {
                float val = (float) (min + this.value * (max - min));
                setter.set(val);
            }
        });
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        g.drawCenteredString(this.font, this.title, this.width / 2, 16, 0xFFF2C14E);
        g.drawCenteredString(this.font, Component.literal(TacticalShaderLoader.getActivePack().description + "  [" + TacticalShaderLoader.getLastStatus() + "]"),
                this.width / 2, 28, 0xFFCCCCCC);
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(this.font,
                Component.literal("Drop custom GLSL #version 120 packs in: config/tacticalarmory/shaders/"),
                this.width / 2, this.height - 18, 0xFF888888);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
