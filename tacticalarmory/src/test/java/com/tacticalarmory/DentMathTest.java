package com.tacticalarmory;

import com.tacticalarmory.destruction.DentMath;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class DentMathTest {
    @Test
    void unbreakableBlockTakesZeroDent() {
        assertEquals(0.0F, DentMath.computeDentDelta(0.5F, -1.0F));
    }

    @Test
    void collapseTriggersExactlyAtFortyPercentRemaining() {
        assertFalse(DentMath.shouldCollapse(0.45F));
        assertFalse(DentMath.shouldCollapse(0.405F));
        assertTrue(DentMath.shouldCollapse(0.40F));
        assertTrue(DentMath.shouldCollapse(0.18F));
    }

    @Test
    void craterScaleGrowsWithDamage() {
        assertTrue(DentMath.craterScale(0.4F) > DentMath.craterScale(0.9F));
    }

    @Test
    void dentDepthUsesTwoPixelSteps() {
        assertEquals(0, DentMath.computeDentDepthPx(1.0F));
        int firstHit = DentMath.computeDentDepthPx(0.90F);
        assertEquals(2, firstHit);
        assertEquals(0, firstHit % 2);
        int deep = DentMath.computeDentDepthPx(0.42F);
        assertTrue(deep >= 8 && deep <= DentMath.MAX_DENT_PX);
        assertEquals(0, deep % 2);
    }
}
