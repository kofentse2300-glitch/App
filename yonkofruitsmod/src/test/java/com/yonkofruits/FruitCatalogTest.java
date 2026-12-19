package com.yonkofruits;

import com.yonkofruits.core.AbilityDefinition;
import com.yonkofruits.core.FormDefinition;
import com.yonkofruits.core.FruitCatalog;
import com.yonkofruits.core.FruitType;
import com.yonkofruits.core.YonkoState;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class FruitCatalogTest {
    @Test
    void allFourPlayableFruitsHaveFormsAndSixAbilities() {
        List<FruitType> fruits = FruitCatalog.playableFruits();
        assertEquals(4, fruits.size());
        for (FruitType fruit : fruits) {
            List<FormDefinition> forms = FruitCatalog.getForms(fruit);
            List<AbilityDefinition> abilities = FruitCatalog.getAbilities(fruit);
            assertTrue(forms.size() >= 3, "Expected >=3 forms for " + fruit);
            assertEquals(6, abilities.size(), "Expected 6 abilities for " + fruit);
            for (int slot = 0; slot < 6; slot++) {
                AbilityDefinition ab = FruitCatalog.getAbility(fruit, slot);
                assertNotNull(ab, "Missing slot " + slot + " for " + fruit);
                assertTrue(ab.cooldownTicks() > 0);
                assertTrue(ab.energyCost() > 0);
                assertFalse(ab.playerAnimId().isEmpty());
                assertFalse(ab.vfxEntityType().isEmpty());
            }
        }
    }

    @Test
    void nikaHasAllSixIconicForms() {
        List<FormDefinition> nikaForms = FruitCatalog.getForms(FruitType.GUM_NIKA);
        assertEquals(6, nikaForms.size());
        assertEquals("nika_gear5", nikaForms.get(5).id());
        assertTrue(nikaForms.get(5).canFly());
        assertTrue(nikaForms.get(5).damageMultiplier() > nikaForms.get(0).damageMultiplier());
    }

    @Test
    void formCyclingAndShiftResetWorkProperly() {
        assertEquals(1, FruitCatalog.nextFormIndex(FruitType.DRAGON, 0, false));
        assertEquals(2, FruitCatalog.nextFormIndex(FruitType.DRAGON, 1, false));
        assertEquals(0, FruitCatalog.nextFormIndex(FruitType.DRAGON, 2, false));
        assertEquals(0, FruitCatalog.nextFormIndex(FruitType.GUM_NIKA, 4, true));
    }

    @Test
    void stateCooldownAndEnergyEnforcementWork() {
        YonkoState state = new YonkoState();
        state.setFruit(FruitType.PHOENIX);
        AbilityDefinition bluebird = FruitCatalog.getAbility(FruitType.PHOENIX, 0);
        assertTrue(state.canTrigger(bluebird));
        assertTrue(state.tryConsume(bluebird));
        assertFalse(state.canTrigger(bluebird));
        assertTrue(state.getCooldown(0) > 0);
        assertEquals(FruitCatalog.MAX_ENERGY - bluebird.energyCost(), state.getEnergy(), 0.01f);

        for (int i = 0; i < bluebird.cooldownTicks() + 5; i++) {
            state.tick();
        }
        assertEquals(0, state.getCooldown(0));
        assertTrue(state.canTrigger(bluebird));
    }

    @Test
    void flightDisablesAutomaticallyInNonFlyingForm() {
        YonkoState state = new YonkoState();
        state.setFruit(FruitType.DRAGON);
        state.setFormIndex(2); // Full Beast
        state.setFlightActive(true);
        assertTrue(state.isFlightActive());
        state.setFormIndex(0); // Base
        assertFalse(state.isFlightActive());
    }
}
