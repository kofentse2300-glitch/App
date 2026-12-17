package com.grandlinefruits.capability;

import com.grandlinefruits.ability.ComboDefinition;
import com.grandlinefruits.ability.DevilFruitAbility;
import com.grandlinefruits.ability.GearForm;
import net.minecraft.nbt.CompoundTag;

import java.util.HashMap;
import java.util.Map;

public class DevilFruitData {
    private boolean hasGumGumFruit = false;
    private GearForm currentForm = GearForm.NO_GEAR;
    private int comboStep = 0;
    private long lastComboMs = 0L;
    private long lastComboHitWindowMs = 0L;
    private int gigantTicks = 0;
    private int cutsceneTicks = 0;
    private final Map<String, Long> cooldownUntilMs = new HashMap<>();

    public boolean hasGumGumFruit() { return hasGumGumFruit; }
    public void setHasGumGumFruit(boolean has) { this.hasGumGumFruit = has; }

    public GearForm getCurrentForm() { return currentForm; }
    public void setCurrentForm(GearForm form) {
        this.currentForm = form != null ? form : GearForm.NO_GEAR;
    }

    public int getComboStep() { return comboStep; }
    public void setComboStep(int step) { this.comboStep = Math.floorMod(step, ComboDefinition.STEPS_PER_FORM); }

    public long getLastComboMs() { return lastComboMs; }
    public int getGigantTicks() { return gigantTicks; }
    public void setGigantTicks(int ticks) { this.gigantTicks = Math.max(0, ticks); }

    public int getCutsceneTicks() { return cutsceneTicks; }
    public void setCutsceneTicks(int ticks) { this.cutsceneTicks = Math.max(0, ticks); }

    public boolean canTriggerCombo(long nowMs) {
        return (nowMs - lastComboMs) >= ComboDefinition.COMBO_COOLDOWN_MS;
    }

    public ComboDefinition advanceCombo(long nowMs) {
        if ((nowMs - lastComboHitWindowMs) > 1600L) {
            comboStep = 0;
        }
        ComboDefinition def = ComboDefinition.getStep(currentForm, comboStep);
        comboStep = (comboStep + 1) % ComboDefinition.STEPS_PER_FORM;
        lastComboMs = nowMs;
        lastComboHitWindowMs = nowMs;
        return def;
    }

    public long getRemainingCooldownMs(DevilFruitAbility ability, long nowMs) {
        long until = cooldownUntilMs.getOrDefault(ability.getId(), 0L);
        return Math.max(0L, until - nowMs);
    }

    public boolean isOnCooldown(DevilFruitAbility ability, long nowMs) {
        return getRemainingCooldownMs(ability, nowMs) > 0L;
    }

    public void triggerCooldown(DevilFruitAbility ability, long nowMs) {
        cooldownUntilMs.put(ability.getId(), nowMs + ability.getCooldownMs());
    }

    public void copyFrom(DevilFruitData other) {
        this.hasGumGumFruit = other.hasGumGumFruit;
        this.currentForm = other.currentForm;
        this.comboStep = other.comboStep;
        this.lastComboMs = other.lastComboMs;
        this.lastComboHitWindowMs = other.lastComboHitWindowMs;
        this.gigantTicks = other.gigantTicks;
        this.cutsceneTicks = other.cutsceneTicks;
        this.cooldownUntilMs.clear();
        this.cooldownUntilMs.putAll(other.cooldownUntilMs);
    }

    public CompoundTag saveNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("hasGumGumFruit", hasGumGumFruit);
        tag.putString("currentForm", currentForm.getId());
        tag.putInt("comboStep", comboStep);
        tag.putLong("lastComboMs", lastComboMs);
        tag.putLong("lastComboHitWindowMs", lastComboHitWindowMs);
        tag.putInt("gigantTicks", gigantTicks);
        tag.putInt("cutsceneTicks", cutsceneTicks);
        CompoundTag cds = new CompoundTag();
        for (Map.Entry<String, Long> e : cooldownUntilMs.entrySet()) {
            cds.putLong(e.getKey(), e.getValue());
        }
        tag.put("cooldowns", cds);
        return tag;
    }

    public void loadNbt(CompoundTag tag) {
        hasGumGumFruit = tag.getBoolean("hasGumGumFruit");
        currentForm = GearForm.byId(tag.getString("currentForm"));
        comboStep = tag.getInt("comboStep");
        lastComboMs = tag.getLong("lastComboMs");
        lastComboHitWindowMs = tag.getLong("lastComboHitWindowMs");
        gigantTicks = tag.getInt("gigantTicks");
        cutsceneTicks = tag.getInt("cutsceneTicks");
        cooldownUntilMs.clear();
        if (tag.contains("cooldowns", CompoundTag.TAG_COMPOUND)) {
            CompoundTag cds = tag.getCompound("cooldowns");
            for (String key : cds.getAllKeys()) {
                cooldownUntilMs.put(key, cds.getLong(key));
            }
        }
    }
}
