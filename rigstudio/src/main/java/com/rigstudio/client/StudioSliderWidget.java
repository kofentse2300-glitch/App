package com.rigstudio.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.Locale;
import java.util.function.DoubleConsumer;

/**
 * Compact dark-studio axis slider with subtle axis tint stripe, drag scrubbing, and numeric readout.
 */
public final class StudioSliderWidget extends AbstractWidget {
    private final String axisLabel;
    private final int accentColor;
    private double min;
    private double max;
    private double value;
    private String suffix;
    private int decimals;
    private final DoubleConsumer onChange;
    private boolean dragging = false;

    public StudioSliderWidget(int x, int y, int width, int height, String axisLabel, int accentColor,
                              double min, double max, double initial, String suffix, int decimals,
                              DoubleConsumer onChange) {
        super(x, y, width, height, Component.literal(axisLabel));
        this.axisLabel = axisLabel;
        this.accentColor = accentColor;
        this.min = min;
        this.max = max;
        this.value = Mth.clamp(initial, min, max);
        this.suffix = suffix;
        this.decimals = decimals;
        this.onChange = onChange;
    }

    public void configure(double min, double max, double value, String suffix, int decimals) {
        this.min = min;
        this.max = max;
        this.value = Mth.clamp(value, min, max);
        this.suffix = suffix;
        this.decimals = decimals;
    }

    public void setValueSilently(double value) {
        this.value = Mth.clamp(value, min, max);
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        int w = getWidth();
        int h = getHeight();

        int bg = this.isHoveredOrFocused() || dragging ? 0xFF232936 : 0xFF1A1F2A;
        g.fill(x, y, x + w, y + h, bg);
        g.renderOutline(x, y, w, h, this.isHoveredOrFocused() ? 0xFF475569 : 0xFF2C3444);

        // Axis badge block
        int badgeW = 16;
        g.fill(x + 1, y + 1, x + badgeW, y + h - 1, accentColor);

        // Progress fill
        int trackX = x + badgeW + 1;
        int trackW = Math.max(1, w - badgeW - 2);
        double norm = (max > min) ? (value - min) / (max - min) : 0.0;
        int fillW = (int) Math.round(trackW * Mth.clamp(norm, 0.0, 1.0));
        int fillColor = (accentColor & 0x00FFFFFF) | 0x44000000;
        g.fill(trackX, y + 1, trackX + fillW, y + h - 1, fillColor);

        Font font = Minecraft.getInstance().font;
        g.drawCenteredString(font, axisLabel, x + badgeW / 2, y + (h - 7) / 2, 0xFF0F172A);

        String formatted = String.format(Locale.ROOT, "%." + decimals + "f%s", value, suffix);
        g.drawString(font, formatted, x + badgeW + 6, y + (h - 7) / 2, 0xFFE2E8F0, false);
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        dragging = true;
        updateFromMouse(mouseX);
    }

    @Override
    protected void onDrag(double mouseX, double mouseY, double dragX, double dragY) {
        if (dragging) {
            updateFromMouse(mouseX);
        }
    }

    @Override
    public void onRelease(double mouseX, double mouseY) {
        dragging = false;
    }

    private void updateFromMouse(double mouseX) {
        int trackX = getX() + 17;
        int trackW = Math.max(1, getWidth() - 18);
        double norm = Mth.clamp((mouseX - trackX) / (double) trackW, 0.0, 1.0);
        double next = min + norm * (max - min);
        double factor = Math.pow(10, decimals);
        next = Math.round(next * factor) / factor;
        if (Math.abs(next - this.value) > 1e-6) {
            this.value = next;
            if (onChange != null) {
                onChange.accept(this.value);
            }
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
