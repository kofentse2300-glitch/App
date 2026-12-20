package com.jujutsukaisen.capability;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PlayerJujutsuDataTest {

    @Test
    void cursedEnergyClampsAndConsumesProperly() {
        PlayerJujutsuData data = new PlayerJujutsuData();
        assertEquals(PlayerJujutsuData.DEFAULT_MAX_CE, data.getCursedEnergy(), 0.001F);

        assertFalse(data.consumeCursedEnergy(1500.0F));
        assertEquals(1000.0F, data.getCursedEnergy(), 0.001F);

        assertTrue(data.consumeCursedEnergy(250.0F));
        assertEquals(750.0F, data.getCursedEnergy(), 0.001F);

        data.setCursedEnergy(-50.0F);
        assertEquals(0.0F, data.getCursedEnergy(), 0.001F);

        data.setCursedEnergy(Float.NaN);
        assertEquals(0.0F, data.getCursedEnergy(), 0.001F);

        data.setCursedEnergy(9999.0F);
        assertEquals(1000.0F, data.getCursedEnergy(), 0.001F);
    }

    @Test
    void comboChainLoopsAndResetsOnWindowExpiry() {
        PlayerJujutsuData data = new PlayerJujutsuData();
        for (int expected = 0; expected < PlayerJujutsuData.MAX_COMBO_STEPS; expected++) {
            assertEquals(expected, data.advanceCombo(expected * 5L, 20));
        }
        // Wraps back to 0 on 6th hit
        assertEquals(0, data.advanceCombo(30L, 12));
        assertEquals(1, data.getComboStep());

        for (int i = 0; i < 12; i++) {
            data.tick();
        }
        assertEquals(0, data.getComboWindowTicks());
        assertEquals(0, data.getComboStep());
    }

    @Test
    void utilityStateCyclesAndShutsDownWhenExhausted() {
        PlayerJujutsuData data = new PlayerJujutsuData();
        assertFalse(data.hasActiveAura());

        data.cycleUtilityState();
        assertTrue(data.isCeReinforcementActive());

        data.cycleUtilityState();
        assertTrue(data.isRctActive());
        assertFalse(data.isCeReinforcementActive());

        data.cycleUtilityState();
        assertTrue(data.isSimpleDomainActive());
        assertFalse(data.isRctActive());

        // Drain CE and confirm shutdown
        data.setCeRegenRate(0.0F);
        data.setCursedEnergy(0.5F);
        data.tick();
        assertFalse(data.hasActiveAura());
        assertEquals(0.0F, data.getCursedEnergy(), 0.001F);

        data.cycleUtilityState();
        data.cycleUtilityState();
        data.cycleUtilityState();
        data.cycleUtilityState();
        assertFalse(data.hasActiveAura());
    }

    @Test
    void cooldownsAndCutsceneAndDomainTickDown() {
        PlayerJujutsuData data = new PlayerJujutsuData();
        data.setCooldown(AbilitySlot.ABILITY_R, 3);
        data.startCutscene(CursedTechnique.LIMITLESS.getId(), 10);
        data.startDomain(CursedTechnique.LIMITLESS.getId(), 20, 10.0, 64.0, -5.0);

        for (int i = 0; i < 3; i++) {
            data.tick();
        }
        assertFalse(data.isOnCooldown(AbilitySlot.ABILITY_R));
        assertTrue(data.isCutsceneActive());
        assertTrue(data.isDomainActive());

        for (int i = 0; i < 7; i++) {
            data.tick();
        }
        assertFalse(data.isCutsceneActive());
        assertTrue(data.isDomainActive());

        for (int i = 0; i < 10; i++) {
            data.tick();
        }
        assertFalse(data.isDomainActive());
    }

    @Test
    void nbtRoundtripAndClonePreservePersistentDataAndResetTransientCombat() {
        PlayerJujutsuData src = new PlayerJujutsuData();
        src.setCursedTechnique(CursedTechnique.SHRINE);
        src.setMaxCursedEnergy(1500.0F);
        src.setCursedEnergy(840.0F);
        src.setCooldown(AbilitySlot.ABILITY_X, 45);
        src.setCeReinforcementActive(true);
        src.startDomain(CursedTechnique.SHRINE.getId(), 120, 4.0, 70.0, 8.0);

        CompoundTag saved = src.saveNBTData();
        PlayerJujutsuData loaded = new PlayerJujutsuData();
        loaded.loadNBTData(saved);

        assertEquals(CursedTechnique.SHRINE, loaded.getCursedTechnique());
        assertEquals(1500.0F, loaded.getMaxCursedEnergy(), 0.001F);
        assertEquals(840.0F, loaded.getCursedEnergy(), 0.001F);
        assertEquals(45, loaded.getCooldown(AbilitySlot.ABILITY_X));
        assertTrue(loaded.isCeReinforcementActive());
        assertTrue(loaded.isDomainActive());

        PlayerJujutsuData cloned = new PlayerJujutsuData();
        cloned.copyFrom(loaded);
        assertEquals(CursedTechnique.SHRINE, cloned.getCursedTechnique());
        assertEquals(1500.0F, cloned.getMaxCursedEnergy(), 0.001F);
        assertEquals(840.0F, cloned.getCursedEnergy(), 0.001F);
        assertEquals(0, cloned.getCooldown(AbilitySlot.ABILITY_X));
        assertFalse(cloned.isCeReinforcementActive());
        assertFalse(cloned.isDomainActive());
    }
}
