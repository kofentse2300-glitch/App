package com.yonkofruits.core;

import java.util.Arrays;

public class YonkoState {
    public static final int ABILITY_SLOTS = 6;

    private FruitType fruit = FruitType.NONE;
    private int formIndex = 0;
    private boolean flightActive = false;
    private float energy = FruitCatalog.MAX_ENERGY;
    private final int[] cooldowns = new int[ABILITY_SLOTS];
    private int shieldTicks = 0;
    private int transformInvulnTicks = 0;

    public FruitType getFruit() {
        return fruit;
    }

    public void setFruit(FruitType fruit) {
        this.fruit = fruit == null ? FruitType.NONE : fruit;
        this.formIndex = 0;
        this.flightActive = false;
        this.energy = FruitCatalog.MAX_ENERGY;
        this.shieldTicks = 0;
        Arrays.fill(this.cooldowns, 0);
    }

    public int getFormIndex() {
        return formIndex;
    }

    public void setFormIndex(int index) {
        int max = Math.max(0, FruitCatalog.getForms(fruit).size() - 1);
        this.formIndex = Math.max(0, Math.min(index, max));
        if (!getActiveForm().canFly()) {
            this.flightActive = false;
        }
    }

    public FormDefinition getActiveForm() {
        return FruitCatalog.getForm(fruit, formIndex);
    }

    public boolean isFlightActive() {
        return flightActive && getActiveForm().canFly();
    }

    public void setFlightActive(boolean flightActive) {
        this.flightActive = flightActive && getActiveForm().canFly();
    }

    public float getEnergy() {
        return energy;
    }

    public void setEnergy(float energy) {
        this.energy = Math.max(0f, Math.min(FruitCatalog.MAX_ENERGY, energy));
    }

    public int getCooldown(int slot) {
        if (slot < 0 || slot >= ABILITY_SLOTS) return 0;
        return cooldowns[slot];
    }

    public void setCooldown(int slot, int ticks) {
        if (slot < 0 || slot >= ABILITY_SLOTS) return;
        cooldowns[slot] = Math.max(0, ticks);
    }

    public int[] getCooldownsCopy() {
        return Arrays.copyOf(cooldowns, ABILITY_SLOTS);
    }

    public void setCooldowns(int[] values) {
        if (values == null) return;
        for (int i = 0; i < ABILITY_SLOTS && i < values.length; i++) {
            cooldowns[i] = Math.max(0, values[i]);
        }
    }

    public int getShieldTicks() {
        return shieldTicks;
    }

    public void setShieldTicks(int shieldTicks) {
        this.shieldTicks = Math.max(0, shieldTicks);
    }

    public int getTransformInvulnTicks() {
        return transformInvulnTicks;
    }

    public void setTransformInvulnTicks(int transformInvulnTicks) {
        this.transformInvulnTicks = Math.max(0, transformInvulnTicks);
    }

    public boolean canTrigger(AbilityDefinition ability) {
        if (ability == null || fruit != ability.fruit()) return false;
        return getCooldown(ability.slot()) <= 0 && energy >= ability.energyCost();
    }

    public boolean tryConsume(AbilityDefinition ability) {
        if (!canTrigger(ability)) return false;
        setEnergy(energy - ability.energyCost());
        setCooldown(ability.slot(), ability.cooldownTicks());
        return true;
    }

    public void tick() {
        for (int i = 0; i < ABILITY_SLOTS; i++) {
            if (cooldowns[i] > 0) cooldowns[i]--;
        }
        if (shieldTicks > 0) shieldTicks--;
        if (transformInvulnTicks > 0) transformInvulnTicks--;
        if (fruit != FruitType.NONE && energy < FruitCatalog.MAX_ENERGY) {
            float regen = FruitCatalog.ENERGY_REGEN_PER_TICK;
            if (formIndex > 0) regen *= 1.15f;
            setEnergy(energy + regen);
        }
    }

    public void copyFrom(YonkoState other) {
        this.fruit = other.fruit;
        this.formIndex = other.formIndex;
        this.flightActive = other.flightActive;
        this.energy = other.energy;
        System.arraycopy(other.cooldowns, 0, this.cooldowns, 0, ABILITY_SLOTS);
        this.shieldTicks = other.shieldTicks;
        this.transformInvulnTicks = other.transformInvulnTicks;
    }
}
