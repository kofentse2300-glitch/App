package com.devilfruitsmod;

import com.devilfruitsmod.core.AbilityDef;
import com.devilfruitsmod.core.AbilityRegistry;
import com.devilfruitsmod.core.AbilitySlot;
import com.devilfruitsmod.core.ComboEngine;
import com.devilfruitsmod.core.GearForm;
import com.devilfruitsmod.core.PlayerFruitState;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AbilityAndComboTest {
    @Test
    void allSixFormsAndAllRequestedAbilitiesRegistered() {
        assertEquals(6, GearForm.values().length);
        assertEquals(32, AbilityRegistry.all().size());
        String[] required = {
                "pistol", "bazooka", "gatling", "rifle", "rocket",
                "jet_pistol", "jet_bazooka", "jet_gatling", "jet_rocket", "red_hawk",
                "elephant_gun", "elephant_gatling", "giant_axe", "grizzly_magnum", "red_roc",
                "kong_gun", "king_kong_gun", "kong_gatling", "leo_bazooka", "culverin", "rhino_schneider",
                "jet_kong_gun", "jet_culverin", "jet_leo_bazooka", "jet_organ", "jet_king_kong_gun",
                "dawn_whip", "dawn_rocket", "star_gun", "gigant", "lightning_grab", "bajrang_gun"
        };
        for (String id : required) {
            assertNotNull(AbilityRegistry.get(id), "Missing ability: " + id);
        }
    }

    @Test
    void everyAbilityCooldownWithin020To080Seconds() {
        for (AbilityDef def : AbilityRegistry.all()) {
            assertTrue(def.cooldownTicks() >= 4 && def.cooldownTicks() <= 16,
                    def.id() + " cooldown out of range: " + def.cooldownTicks() + " ticks");
            float sec = def.cooldownSeconds();
            assertTrue(sec >= 0.20f - 1e-4f && sec <= 0.80f + 1e-4f,
                    def.id() + " cooldown seconds out of range: " + sec);
        }
    }

    @Test
    void comboCooldownIsExact030SecondsAndAll24HitsUnique() {
        assertEquals(6, ComboEngine.COMBO_COOLDOWN_TICKS);
        assertFalse(ComboEngine.canSwing(105, 100));
        assertTrue(ComboEngine.canSwing(106, 100));
        assertEquals(2, ComboEngine.nextStep(106, 100, 1));
        assertEquals(1, ComboEngine.nextStep(150, 100, 3)); // Resets after pause
        assertEquals(1, ComboEngine.nextStep(106, 100, 4)); // Wraps cleanly

        Set<String> anims = new HashSet<>();
        for (GearForm form : GearForm.values()) {
            for (int step = 1; step <= 4; step++) {
                ComboEngine.ComboHit hit = ComboEngine.getHit(form, step);
                assertTrue(anims.add(hit.animName()), "Duplicate combo anim: " + hit.animName());
                assertTrue(hit.damage() > 0f);
                assertTrue(hit.reach() >= 5.0);
            }
        }
        assertEquals(24, anims.size());
    }

    @Test
    void formCyclingAndShiftVariantsResolveCleanly() {
        assertEquals(GearForm.GEAR_2, GearForm.BASE.next());
        assertEquals(GearForm.GEAR_3, GearForm.GEAR_2.next());
        assertEquals(GearForm.GEAR_4_BOUNCE, GearForm.GEAR_3.next());
        assertEquals(GearForm.GEAR_4_SNAKE, GearForm.GEAR_4_BOUNCE.next());
        assertEquals(GearForm.GEAR_5, GearForm.GEAR_4_SNAKE.next());
        assertEquals(GearForm.BASE, GearForm.GEAR_5.next());

        assertEquals("king_kong_gun", AbilityRegistry.resolve(GearForm.GEAR_4_BOUNCE, AbilitySlot.R, true).id());
        assertEquals("king_kong_gun", AbilityRegistry.resolve(GearForm.GEAR_4_BOUNCE, AbilitySlot.V, false).id());
        assertEquals("bajrang_gun", AbilityRegistry.resolve(GearForm.GEAR_5, AbilitySlot.X, true).id());
        assertEquals("bajrang_gun", AbilityRegistry.resolve(GearForm.GEAR_5, AbilitySlot.V, false).id());
        assertEquals("jet_king_kong_gun", AbilityRegistry.resolve(GearForm.GEAR_4_SNAKE, AbilitySlot.R, true).id());

        for (GearForm form : GearForm.values()) {
            List<AbilityDef> list = AbilityRegistry.forForm(form);
            assertTrue(list.size() >= 5, form + " has fewer than 5 abilities");
        }
    }

    @Test
    void stateNbtPersistenceRoundTrip() {
        PlayerFruitState st = new PlayerFruitState();
        st.setHasFruit(true);
        st.setForm(GearForm.GEAR_5);
        st.setGigantTicks(120);
        CompoundTag tag = st.save();

        PlayerFruitState loaded = new PlayerFruitState();
        loaded.load(tag);
        assertTrue(loaded.hasFruit());
        assertEquals(GearForm.GEAR_5, loaded.getForm());
        assertEquals(120, loaded.getGigantTicks());
    }
}
