package com.tacticalarmory;

import com.tacticalarmory.gun.GunBallistics;
import com.tacticalarmory.gun.GunSpec;
import org.junit.jupiter.api.Test;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.*;

public class GunBallisticsTest {
    @Test
    void adsTightensSpreadAndCrouchingReducesIt() {
        float hip = GunBallistics.computeSpread(GunSpec.M4A1, false, false, false);
        float ads = GunBallistics.computeSpread(GunSpec.M4A1, true, false, false);
        float crouchAds = GunBallistics.computeSpread(GunSpec.M4A1, true, true, false);
        assertTrue(ads < hip);
        assertTrue(crouchAds < ads);
    }

    @Test
    void applySpreadReturnsUnitVector() {
        double[] d = GunBallistics.applySpread(0, 0, 1, 0.08F, new Random(42));
        double len = Math.sqrt(d[0]*d[0] + d[1]*d[1] + d[2]*d[2]);
        assertEquals(1.0, len, 1e-6);
    }

    @Test
    void damageFallsOffWithDistance() {
        float close = GunBallistics.computeDamageAtDistance(GunSpec.M24, 5.0);
        float far = GunBallistics.computeDamageAtDistance(GunSpec.M24, 150.0);
        assertTrue(far < close);
        assertTrue(far >= GunSpec.M24.damagePerPellet * 0.34F);
    }
}
