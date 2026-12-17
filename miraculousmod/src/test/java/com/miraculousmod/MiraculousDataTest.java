package com.miraculousmod;

import com.miraculousmod.core.CooldownTracker;
import com.miraculousmod.core.DragonStance;
import com.miraculousmod.core.MiraculousType;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class MiraculousDataTest {
    @Test
    void allEightMiraculousesHaveUniqueIdsAbilitiesPhrasesAndAnims() {
        assertEquals(8, MiraculousType.values().length);
        Set<String> ids = new HashSet<>();
        Set<String> abilities = new HashSet<>();
        Set<String> phrases = new HashSet<>();
        Set<String> anims = new HashSet<>();
        Set<String> comboNames = new HashSet<>();

        for (MiraculousType t : MiraculousType.values()) {
            assertTrue(ids.add(t.getId()), "Duplicate id " + t.getId());
            assertTrue(phrases.add(t.getTransformPhrase()), "Duplicate phrase " + t.getTransformPhrase());
            assertTrue(abilities.add(t.getAbilityRName()), "Duplicate R " + t.getAbilityRName());
            assertTrue(abilities.add(t.getAbilityZName()), "Duplicate Z " + t.getAbilityZName());
            assertTrue(abilities.add(t.getAbilityGName()), "Duplicate G " + t.getAbilityGName());
            assertTrue(anims.add(t.getTransformAnim()));
            assertTrue(anims.add(t.getRunAnim()));
            assertTrue(anims.add(t.getAirAnim()));
            assertTrue(anims.add(t.getAbilityAnim('r')));
            assertTrue(anims.add(t.getAbilityAnim('z')));
            assertTrue(anims.add(t.getAbilityAnim('g')));
            assertEquals(4, t.getComboStepNames().size());
            for (int i = 1; i <= 4; i++) {
                assertTrue(anims.add(t.getComboAnim(i)));
                assertTrue(comboNames.add(t.getComboStepNames().get(i - 1)));
            }
            assertTrue(t.getCooldownRTicks() > 0 && t.getCooldownZTicks() > 0 && t.getCooldownGTicks() > 0);
        }
        assertEquals(24, abilities.size());
        assertEquals(80, anims.size());
        assertEquals(32, comboNames.size());
    }

    @Test
    void dragonStanceCyclesCleanly() {
        assertEquals(DragonStance.WATER, DragonStance.WIND.next());
        assertEquals(DragonStance.LIGHTNING, DragonStance.WATER.next());
        assertEquals(DragonStance.WIND, DragonStance.LIGHTNING.next());
    }

    @Test
    void cooldownTrackerCountsDownAndClears() {
        CooldownTracker ct = new CooldownTracker();
        assertTrue(ct.isReady(0));
        ct.start(0, 10);
        assertFalse(ct.isReady(0));
        for (int i = 0; i < 10; i++) ct.tick();
        assertTrue(ct.isReady(0));
        ct.start(2, 100);
        ct.clearAll();
        assertTrue(ct.isReady(2));
    }
}
