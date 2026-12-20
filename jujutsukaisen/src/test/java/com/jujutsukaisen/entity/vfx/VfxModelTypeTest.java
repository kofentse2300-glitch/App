package com.jujutsukaisen.entity.vfx;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class VfxModelTypeTest {

    @Test
    void allIdsAndPathsAreUniqueAndValid() {
        Set<Integer> ids = new HashSet<>();
        for (VfxModelType type : VfxModelType.values()) {
            assertTrue(ids.add(type.getId()), "Duplicate ID for " + type);
            assertTrue(type.getGeoPath().startsWith("geo/") && type.getGeoPath().endsWith(".geo.json"));
            assertTrue(type.getAnimationPath().startsWith("animations/") && type.getAnimationPath().endsWith(".animation.json"));
            assertTrue(type.getAnimationName().startsWith("animation."));
            assertTrue(type.getDefaultScale() > 0.0F);
            assertTrue(type.getDefaultLifeTicks() >= 5);
        }
    }

    @Test
    void lookupByIdAndNameFallsBackSafely() {
        assertEquals(VfxModelType.SLASH_ARC, VfxModelType.byName("slash"));
        assertEquals(VfxModelType.ENERGY_SPHERE, VfxModelType.byName("energy_sphere"));
        assertEquals(VfxModelType.DOMAIN_BARRIER, VfxModelType.byName("BARRIER"));
        assertEquals(VfxModelType.SPATIAL_CRACK, VfxModelType.byId(VfxModelType.SPATIAL_CRACK.getId()));
        assertEquals(VfxModelType.CURSED_ORB, VfxModelType.byId(-999));
        assertEquals(VfxModelType.CURSED_ORB, VfxModelType.byName("unknown_vfx"));
        assertEquals(VfxModelType.CURSED_ORB, VfxModelType.byName(null));
    }

    @Test
    void barrierIsTranslucentWhileCombatEffectsAreAdditive() {
        assertFalse(VfxModelType.DOMAIN_BARRIER.isAdditive());
        assertTrue(VfxModelType.SLASH_ARC.isAdditive());
        assertTrue(VfxModelType.ENERGY_SPHERE.isAdditive());
        assertTrue(VfxModelType.SHOCKWAVE_RING.isAdditive());
        assertTrue(VfxModelType.ENERGY_VORTEX.isAdditive());
        assertTrue(VfxModelType.SPATIAL_CRACK.isAdditive());
    }
}
