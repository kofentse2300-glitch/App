package com.toonphysics.client.gui;

import com.toonphysics.core.CartoonMath;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

import java.util.Locale;
import java.util.function.Consumer;

public class FloatSlider extends AbstractSliderButton {
    private final String label;
    private final float min;
    private final float max;
    private final String suffix;
    private final Consumer<Float> onChange;

    public FloatSlider(int x, int y, int w, int h, String label, float min, float max,
                       float current, String suffix, Consumer<Float> onChange) {
        super(x, y, w, h, Component.empty(),
                CartoonMath.clamp((current - min) / Math.max(1e-5F, max - min), 0.0F, 1.0F));
        this.label = label;
        this.min = min;
        this.max = max;
        this.suffix = suffix == null ? "" : suffix;
        this.onChange = onChange;
        updateMessage();
    }

    public float getFloatValue() {
        return (float) (min + value * (max - min));
    }

    @Override
    protected void updateMessage() {
        float v = getFloatValue();
        String fmt = (max - min) >= 25.0F ? String.format(Locale.ROOT, "%.0f", v) : String.format(Locale.ROOT, "%.2f", v);
        setMessage(Component.literal(label + ": " + fmt + suffix));
    }

    @Override
    protected void applyValue() {
        if (onChange != null) {
            onChange.accept(getFloatValue());
        }
    }
}
