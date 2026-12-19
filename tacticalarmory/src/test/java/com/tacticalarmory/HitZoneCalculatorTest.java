package com.tacticalarmory;

import com.tacticalarmory.injury.HitZone;
import com.tacticalarmory.injury.HitZoneCalculator;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class HitZoneCalculatorTest {
    @Test
    void classifiesHeadChestArmsAndLegs() {
        assertEquals(HitZone.HEAD, HitZoneCalculator.classify(0, 1.75, 0, 0, 0, 0, 0.6, 1.9, 0, false));
        assertEquals(HitZone.CHEST, HitZoneCalculator.classify(0, 1.15, 0, 0, 0, 0, 0.6, 1.9, 0, false));
        assertEquals(HitZone.RIGHT_ARM, HitZoneCalculator.classify(-0.22, 1.15, 0, 0, 0, 0, 0.6, 1.9, 0, false));
        assertEquals(HitZone.LEFT_ARM, HitZoneCalculator.classify(0.22, 1.15, 0, 0, 0, 0, 0.6, 1.9, 0, false));
        assertEquals(HitZone.RIGHT_LEG, HitZoneCalculator.classify(-0.15, 0.35, 0, 0, 0, 0, 0.6, 1.9, 0, false));
        assertEquals(HitZone.LEFT_LEG, HitZoneCalculator.classify(0.15, 0.35, 0, 0, 0, 0, 0.6, 1.9, 0, false));
    }

    @Test
    void classifiesCrawlingTargetHorizontally() {
        assertEquals(HitZone.HEAD, HitZoneCalculator.classify(0, 0.2, 0.45, 0, 0, 0, 0.6, 0.6, 0, true));
        assertEquals(HitZone.CHEST, HitZoneCalculator.classify(0, 0.2, 0.0, 0, 0, 0, 0.6, 0.6, 0, true));
    }
}
