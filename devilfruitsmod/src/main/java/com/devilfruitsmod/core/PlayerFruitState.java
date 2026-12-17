package com.devilfruitsmod.core;

import net.minecraft.nbt.CompoundTag;

import java.util.HashMap;
import java.util.Map;

/**
 * Per-player Devil Fruit state, serialized cleanly into Player persisted NBT
 * so eating the Gum-Gum Fruit survives death and relog.
 */
public final class PlayerFruitState {
    public static final String NBT_ROOT = "devilfruitsmod_state";

    private boolean hasFruit;
    private GearForm form = GearForm.BASE;
    private int comboStep;
    private long lastComboTick = -100L;
    private int gigantTicks;
    private int cutsceneTicks;
    private int invulnTicks;
    private int airBouncesUsed;
    private int rocketTicks;
    private float rocketDamage;
    private boolean wasAirborneGigant;
    private final Map<String, Integer> cooldowns = new HashMap<>();

    public boolean hasFruit() { return hasFruit; }
    public void setHasFruit(boolean v) {
        this.hasFruit = v;
        if (!v) {
            this.form = GearForm.BASE;
            this.gigantTicks = 0;
            this.cutsceneTicks = 0;
            this.comboStep = 0;
            this.cooldowns.clear();
        }
    }

    public GearForm getForm() { return form; }
    public void setForm(GearForm form) {
        this.form = (form == null) ? GearForm.BASE : form;
        if (this.form != GearForm.GEAR_5) {
            this.gigantTicks = 0;
        }
    }

    public int getComboStep() { return comboStep; }
    public void setComboStep(int step) { this.comboStep = step; }

    public long getLastComboTick() { return lastComboTick; }
    public void setLastComboTick(long t) { this.lastComboTick = t; }

    public int getGigantTicks() { return gigantTicks; }
    public void setGigantTicks(int ticks) { this.gigantTicks = Math.max(0, ticks); }
    public boolean isGigant() { return form == GearForm.GEAR_5 && gigantTicks > 0; }

    public int getCutsceneTicks() { return cutsceneTicks; }
    public void setCutsceneTicks(int ticks) { this.cutsceneTicks = Math.max(0, ticks); }
    public boolean isInCutscene() { return cutsceneTicks > 0; }

    public int getInvulnTicks() { return invulnTicks; }
    public void setInvulnTicks(int ticks) { this.invulnTicks = Math.max(0, ticks); }

    public int getAirBouncesUsed() { return airBouncesUsed; }
    public void setAirBouncesUsed(int n) { this.airBouncesUsed = Math.max(0, n); }

    public int getRocketTicks() { return rocketTicks; }
    public void setRocketTicks(int ticks) { this.rocketTicks = Math.max(0, ticks); }
    public float getRocketDamage() { return rocketDamage; }
    public void setRocketDamage(float dmg) { this.rocketDamage = dmg; }

    public boolean wasAirborneGigant() { return wasAirborneGigant; }
    public void setWasAirborneGigant(boolean v) { this.wasAirborneGigant = v; }

    public int getCooldown(String abilityId) {
        return cooldowns.getOrDefault(abilityId, 0);
    }

    public boolean isOnCooldown(String abilityId) {
        return getCooldown(abilityId) > 0;
    }

    public void setCooldown(String abilityId, int ticks) {
        if (ticks <= 0) {
            cooldowns.remove(abilityId);
        } else {
            cooldowns.put(abilityId, ticks);
        }
    }

    public void clearCooldowns() {
        cooldowns.clear();
    }

    public Map<String, Integer> getCooldownsView() {
        return cooldowns;
    }

    public boolean tickDown() {
        boolean changed = false;
        if (gigantTicks > 0) {
            gigantTicks--;
            if (gigantTicks == 0) changed = true;
        }
        if (cutsceneTicks > 0) cutsceneTicks--;
        if (invulnTicks > 0) invulnTicks--;
        if (rocketTicks > 0) rocketTicks--;
        if (!cooldowns.isEmpty()) {
            cooldowns.entrySet().removeIf(e -> {
                int next = e.getValue() - 1;
                if (next <= 0) return true;
                e.setValue(next);
                return false;
            });
        }
        return changed;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("hasFruit", hasFruit);
        tag.putInt("form", form.getIndex());
        tag.putInt("gigantTicks", gigantTicks);
        return tag;
    }

    public void load(CompoundTag tag) {
        if (tag == null) return;
        this.hasFruit = tag.getBoolean("hasFruit");
        this.form = this.hasFruit ? GearForm.byIndex(tag.getInt("form")) : GearForm.BASE;
        this.gigantTicks = (this.form == GearForm.GEAR_5) ? tag.getInt("gigantTicks") : 0;
    }

    public void copyFrom(PlayerFruitState other) {
        this.hasFruit = other.hasFruit;
        this.form = GearForm.BASE; // Respawn gracefully in base form while keeping the Devil Fruit
        this.gigantTicks = 0;
        this.cutsceneTicks = 0;
        this.invulnTicks = 0;
        this.comboStep = 0;
        this.cooldowns.clear();
    }
}
