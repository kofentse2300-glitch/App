package com.grandlinefruits;

import com.grandlinefruits.ability.AbilitySlot;
import com.grandlinefruits.ability.ComboDefinition;
import com.grandlinefruits.ability.DevilFruitAbility;
import com.grandlinefruits.ability.GearForm;
import com.grandlinefruits.capability.DevilFruitData;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class ModLogicTest {
    @Test
    void allSixFormsAndAllRequestedAbilitiesRegistered() {
        assertEquals(6, GearForm.values().length);
        List<String> expectedIds = List.of(
                // No Gear
                "gum_gum_pistol", "gum_gum_bazooka", "gum_gum_gatling", "gum_gum_rifle", "gum_gum_rocket",
                // Gear 2
                "jet_pistol", "jet_bazooka", "jet_gatling", "jet_rocket", "red_hawk",
                // Gear 3
                "elephant_gun", "elephant_gatling", "giant_battle_axe", "grizzly_magnum", "red_roc",
                // Gear 4 Bounce-Man
                "kong_gun", "king_kong_gun", "kong_gatling", "leo_bazooka", "culverin", "rhino_schneider",
                // Gear 4 Snake-Man
                "jet_kong_gun", "snake_king_kong_gun", "jet_culverin", "jet_leo_bazooka", "jet_organ", "king_cobra",
                // Gear 5
                "dawn_whip", "dawn_rocket", "star_gun", "gigant", "lightning_grab", "bajrang_gun"
        );
        for (String id : expectedIds) {
            assertNotNull(DevilFruitAbility.byId(id), "Missing ability: " + id);
        }
        assertEquals(expectedIds.size(), DevilFruitAbility.all().size());
    }

    @Test
    void everyAbilityCooldownWithin020To080Seconds() {
        for (DevilFruitAbility ability : DevilFruitAbility.all().values()) {
            assertTrue(ability.getCooldownMs() >= 200L && ability.getCooldownMs() <= 800L,
                    ability.getId() + " cooldown out of range: " + ability.getCooldownMs());
        }
    }

    @Test
    void comboCooldownIsExact030SecondsAndAll24HitsUnique() {
        assertEquals(300L, ComboDefinition.COMBO_COOLDOWN_MS);
        List<ComboDefinition> all = ComboDefinition.all();
        assertEquals(24, all.size());
        Set<String> ids = new HashSet<>();
        Set<String> anims = new HashSet<>();
        for (ComboDefinition c : all) {
            assertTrue(ids.add(c.getId()), "Duplicate combo id: " + c.getId());
            assertTrue(anims.add(c.getAnimName()), "Duplicate combo anim: " + c.getAnimName());
        }
    }

    @Test
    void formCyclingAndShiftVariantsResolveCleanly() {
        GearForm f = GearForm.NO_GEAR;
        for (int i = 0; i < 6; i++) {
            f = f.next();
        }
        assertEquals(GearForm.NO_GEAR, f);

        assertEquals(DevilFruitAbility.KING_KONG_GUN,
                DevilFruitAbility.resolve(GearForm.GEAR_4_BOUNCE, AbilitySlot.R, true));
        assertEquals(DevilFruitAbility.SNAKE_KING_KONG_GUN,
                DevilFruitAbility.resolve(GearForm.GEAR_4_SNAKE, AbilitySlot.R, true));
        assertEquals(DevilFruitAbility.BAJRANG_GUN,
                DevilFruitAbility.resolve(GearForm.GEAR_5, AbilitySlot.X, true));
    }

    @Test
    void stateNbtPersistenceRoundTrip() {
        DevilFruitData data = new DevilFruitData();
        data.setHasGumGumFruit(true);
        data.setCurrentForm(GearForm.GEAR_4_SNAKE);
        data.setComboStep(3);
        data.triggerCooldown(DevilFruitAbility.JET_CULVERIN, 10_000L);

        CompoundTag tag = data.saveNbt();
        DevilFruitData restored = new DevilFruitData();
        restored.loadNbt(tag);

        assertTrue(restored.hasGumGumFruit());
        assertEquals(GearForm.GEAR_4_SNAKE, restored.getCurrentForm());
        assertEquals(3, restored.getComboStep());
        assertTrue(restored.isOnCooldown(DevilFruitAbility.JET_CULVERIN, 10_200L));
        assertFalse(restored.isOnCooldown(DevilFruitAbility.JET_CULVERIN, 10_400L));
    }
}
