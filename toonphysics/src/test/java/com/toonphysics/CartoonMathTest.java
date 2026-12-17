package com.toonphysics;

import com.toonphysics.core.CartoonMath;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CartoonMathTest {
    @Test
    void volumePreservingLateralScaleMatchesInverseSqrt() {
        float flatY = 0.25F;
        float lat = CartoonMath.lateralScaleForVolume(flatY, 1.0F);
        assertEquals(2.0F, lat, 0.01F);

        float tallY = 2.0F;
        float thin = CartoonMath.lateralScaleForVolume(tallY, 1.0F);
        assertEquals(1.0F / (float) Math.sqrt(2.0), thin, 0.01F);
    }

    @Test
    void springDamperConvergesWithoutExploding() {
        float val = 0.2F;
        float vel = 0.0F;
        for (int i = 0; i < 80; i++) {
            float[] next = CartoonMath.stepSpring(val, vel, 1.0F, 210.0F, 10.5F, 0.05F);
            val = next[0];
            vel = next[1];
            assertTrue(Float.isFinite(val) && Float.isFinite(vel));
        }
        assertEquals(1.0F, val, 0.03F);
    }

    @Test
    void steppedOnTwosQuantizesTicksToTwelveFps() {
        float a = CartoonMath.applyStepMode(10.1F, CartoonMath.StepMode.ON_TWOS);
        float b = CartoonMath.applyStepMode(11.4F, CartoonMath.StepMode.ON_TWOS);
        assertEquals(a, b, 1e-4F);
        float c = CartoonMath.applyStepMode(13.0F, CartoonMath.StepMode.ON_TWOS);
        assertTrue(c > a);
    }

    @Test
    void overshootEasingExceedsOneMidwayAndEndsAtOne() {
        assertTrue(CartoonMath.ease(0.72F, CartoonMath.Easing.OVERSHOOT) > 1.0F);
        assertEquals(1.0F, CartoonMath.ease(1.0F, CartoonMath.Easing.OVERSHOOT), 1e-4F);
        assertEquals(0.0F, CartoonMath.ease(0.0F, CartoonMath.Easing.ELASTIC), 1e-4F);
        assertEquals(1.0F, CartoonMath.ease(1.0F, CartoonMath.Easing.ELASTIC), 1e-4F);
    }

    @Test
    void reboundAndBoingChainScaleProperly() {
        assertTrue(CartoonMath.computeReboundVy(-1.2, 0.75F, 0.45, 1.35) > 0.85);
        assertEquals(0.0, CartoonMath.computeReboundVy(0.5, 0.75F, 0.45, 1.35), 1e-6);
        double b1 = CartoonMath.computeBoingVy(1, 1.0F);
        double b2 = CartoonMath.computeBoingVy(2, 1.0F);
        double b3 = CartoonMath.computeBoingVy(3, 1.0F);
        assertTrue(b1 > 0.9 && b2 > b1 && b3 > b2);
    }
}
