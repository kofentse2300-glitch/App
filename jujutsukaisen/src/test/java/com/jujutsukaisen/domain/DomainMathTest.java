package com.jujutsukaisen.domain;

import com.jujutsukaisen.capability.CursedTechnique;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DomainMathTest {

    @Test
    void techniqueMapsToProperDomainType() {
        assertEquals(DomainMath.DomainType.INFINITE_VOID, DomainMath.DomainType.forTechnique(CursedTechnique.LIMITLESS));
        assertEquals(DomainMath.DomainType.MALEVOLENT_SHRINE, DomainMath.DomainType.forTechnique(CursedTechnique.SHRINE));
        assertEquals(DomainMath.DomainType.NONE, DomainMath.DomainType.forTechnique(CursedTechnique.NONE));
        assertEquals(DomainMath.DomainType.INFINITE_VOID, DomainMath.DomainType.byId(1));
        assertEquals(DomainMath.DomainType.MALEVOLENT_SHRINE, DomainMath.DomainType.byId(2));
        assertEquals(DomainMath.DomainType.NONE, DomainMath.DomainType.byId(99));
    }

    @Test
    void containmentAndOverlapChecksAreAccurate() {
        assertTrue(DomainMath.isInsideDomain(5, 64, 5, 0, 64, 0, 26.0));
        assertFalse(DomainMath.isInsideDomain(30, 64, 0, 0, 64, 0, 26.0));
        assertFalse(DomainMath.isInsideDomain(0, 64, 0, 0, 64, 0, 0.0));

        assertTrue(DomainMath.doDomainsOverlap(0, 64, 0, 26.0, 40, 64, 0, 28.0));
        assertFalse(DomainMath.doDomainsOverlap(0, 64, 0, 26.0, 80, 64, 0, 28.0));
    }

    @Test
    void expansionCurveClashBalanceAndSureHitRules() {
        assertEquals(0.0, DomainMath.expansionProgress(0, 36), 0.001);
        assertEquals(1.0, DomainMath.expansionProgress(36, 36), 0.001);
        assertTrue(DomainMath.expansionProgress(18, 36) > 0.75); // cubic ease-out

        assertTrue(DomainMath.stepClashBalance(0.0F, 0.9F, 0.3F, 0.1F) > 0.0F);
        assertEquals(1.0F, DomainMath.stepClashBalance(0.98F, 1.0F, 0.0F, 0.2F), 0.001F);
        assertEquals(-1.0F, DomainMath.stepClashBalance(-0.98F, 0.0F, 1.0F, 0.2F), 0.001F);

        assertTrue(DomainMath.isSureHitActive(false, false));
        assertFalse(DomainMath.isSureHitActive(true, false));
        assertFalse(DomainMath.isSureHitActive(false, true));
    }
}
