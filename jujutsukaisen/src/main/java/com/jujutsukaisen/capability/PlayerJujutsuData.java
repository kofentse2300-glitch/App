package com.jujutsukaisen.capability;

import net.minecraft.nbt.CompoundTag;

import java.util.Arrays;

/**
 * Authoritative player state for Cursed Energy, active technique, melee combo state,
 * ability cooldowns, utility states (CE Reinforcement, RCT, Simple Domain),
 * Domain Expansion lifecycle, and cinematic cutscene timers.
 */
public class PlayerJujutsuData {
    public static final int MAX_COMBO_STEPS = 5;
    public static final int DEFAULT_COMBO_WINDOW_TICKS = 28;
    public static final float DEFAULT_MAX_CE = 1000.0F;
    public static final float DEFAULT_REGEN_PER_TICK = 1.75F;

    private float cursedEnergy = DEFAULT_MAX_CE;
    private float maxCursedEnergy = DEFAULT_MAX_CE;
    private float ceRegenRate = DEFAULT_REGEN_PER_TICK;

    private CursedTechnique cursedTechnique = CursedTechnique.LIMITLESS;

    private int comboStep = 0;
    private int comboWindowTicks = 0;
    private int blackFlashCooldownTicks = 0;
    private long lastHitGameTime = 0L;

    private final int[] cooldowns = new int[AbilitySlot.COUNT];

    private boolean ceReinforcementActive = false;
    private boolean rctActive = false;
    private boolean simpleDomainActive = false;

    private boolean domainActive = false;
    private int domainType = 0;
    private int domainTicks = 0;
    private boolean domainClashActive = false;
    private double domainCenterX = 0.0;
    private double domainCenterY = 0.0;
    private double domainCenterZ = 0.0;

    private boolean cutsceneActive = false;
    private int cutsceneType = 0;
    private int cutsceneTicks = 0;
    private int cutsceneDuration = 0;

    private boolean dirty = false;

    // -------------------------------------------------------------------------
    // Core ticking (server authoritative)
    // -------------------------------------------------------------------------

    /**
     * Advances timers, cooldowns, combo windows, cutscene ticks, and passive CE regeneration.
     *
     * @return true if a visible state transition occurred requiring immediate client sync
     */
    public boolean tick() {
        boolean importantChange = false;

        // Tick ability cooldowns
        for (int i = 0; i < cooldowns.length; i++) {
            if (cooldowns[i] > 0) {
                cooldowns[i]--;
                if (cooldowns[i] == 0) {
                    importantChange = true;
                }
            }
        }

        if (blackFlashCooldownTicks > 0) {
            blackFlashCooldownTicks--;
        }

        // Tick melee combo window
        if (comboWindowTicks > 0) {
            comboWindowTicks--;
            if (comboWindowTicks == 0 && comboStep != 0) {
                comboStep = 0;
                importantChange = true;
            }
        }

        // Passive CE regen vs active state drain
        float delta = ceRegenRate;
        if (ceReinforcementActive) {
            delta -= 0.65F;
        }
        if (rctActive) {
            delta -= 2.40F;
        }
        if (simpleDomainActive) {
            delta -= 1.20F;
        }
        if (domainActive) {
            delta -= 3.25F;
        }

        float prevCe = cursedEnergy;
        setCursedEnergy(cursedEnergy + delta);

        // Shut off draining states if exhausted
        if (cursedEnergy <= 0.0F) {
            if (ceReinforcementActive || rctActive || simpleDomainActive || domainActive) {
                ceReinforcementActive = false;
                rctActive = false;
                simpleDomainActive = false;
                if (domainActive) {
                    endDomain();
                }
                importantChange = true;
            }
        }

        // Tick active Domain
        if (domainActive) {
            domainTicks--;
            if (domainTicks <= 0) {
                endDomain();
                importantChange = true;
            }
        }

        // Tick cinematic cutscene
        if (cutsceneActive) {
            cutsceneTicks++;
            if (cutsceneTicks >= cutsceneDuration) {
                endCutscene();
                importantChange = true;
            }
        }

        if (Math.abs(cursedEnergy - prevCe) > 0.01F) {
            dirty = true;
        }
        if (importantChange) {
            dirty = true;
        }
        return importantChange;
    }

    // -------------------------------------------------------------------------
    // Cursed Energy
    // -------------------------------------------------------------------------

    public float getCursedEnergy() {
        return cursedEnergy;
    }

    public void setCursedEnergy(float value) {
        float clamped = Math.max(0.0F, Math.min(maxCursedEnergy, Float.isFinite(value) ? value : 0.0F));
        if (clamped != this.cursedEnergy) {
            this.cursedEnergy = clamped;
            this.dirty = true;
        }
    }

    public float getMaxCursedEnergy() {
        return maxCursedEnergy;
    }

    public void setMaxCursedEnergy(float value) {
        float safe = Math.max(100.0F, Float.isFinite(value) ? value : DEFAULT_MAX_CE);
        this.maxCursedEnergy = safe;
        if (this.cursedEnergy > safe) {
            this.cursedEnergy = safe;
        }
        this.dirty = true;
    }

    public float getCeRegenRate() {
        return ceRegenRate;
    }

    public void setCeRegenRate(float rate) {
        this.ceRegenRate = Math.max(0.0F, Float.isFinite(rate) ? rate : DEFAULT_REGEN_PER_TICK);
        this.dirty = true;
    }

    public boolean consumeCursedEnergy(float amount) {
        if (amount <= 0.0F) {
            return true;
        }
        if (cursedEnergy < amount) {
            return false;
        }
        setCursedEnergy(cursedEnergy - amount);
        return true;
    }

    public float getCursedEnergyRatio() {
        return maxCursedEnergy <= 0.0F ? 0.0F : Math.max(0.0F, Math.min(1.0F, cursedEnergy / maxCursedEnergy));
    }

    // -------------------------------------------------------------------------
    // Cursed Technique
    // -------------------------------------------------------------------------

    public CursedTechnique getCursedTechnique() {
        return cursedTechnique;
    }

    public void setCursedTechnique(CursedTechnique technique) {
        CursedTechnique safe = technique == null ? CursedTechnique.NONE : technique;
        if (this.cursedTechnique != safe) {
            this.cursedTechnique = safe;
            this.comboStep = 0;
            this.comboWindowTicks = 0;
            this.dirty = true;
        }
    }

    // -------------------------------------------------------------------------
    // Combo & Black Flash state
    // -------------------------------------------------------------------------

    public int getComboStep() {
        return comboStep;
    }

    public int getComboWindowTicks() {
        return comboWindowTicks;
    }

    public int advanceCombo(long currentGameTime, int windowTicks) {
        if (comboWindowTicks <= 0) {
            comboStep = 0;
        }
        int executedStep = comboStep;
        comboStep = (comboStep + 1) % MAX_COMBO_STEPS;
        comboWindowTicks = Math.max(10, windowTicks);
        lastHitGameTime = currentGameTime;
        dirty = true;
        return executedStep;
    }

    public void resetCombo() {
        comboStep = 0;
        comboWindowTicks = 0;
        dirty = true;
    }

    public int getBlackFlashCooldownTicks() {
        return blackFlashCooldownTicks;
    }

    public void setBlackFlashCooldownTicks(int ticks) {
        this.blackFlashCooldownTicks = Math.max(0, ticks);
        this.dirty = true;
    }

    public long getLastHitGameTime() {
        return lastHitGameTime;
    }

    // -------------------------------------------------------------------------
    // Cooldowns
    // -------------------------------------------------------------------------

    public int getCooldown(AbilitySlot slot) {
        return cooldowns[slot.getIndex()];
    }

    public boolean isOnCooldown(AbilitySlot slot) {
        return cooldowns[slot.getIndex()] > 0;
    }

    public void setCooldown(AbilitySlot slot, int ticks) {
        cooldowns[slot.getIndex()] = Math.max(0, ticks);
        dirty = true;
    }

    public void clearCooldowns() {
        Arrays.fill(cooldowns, 0);
        dirty = true;
    }

    public int[] copyCooldowns() {
        return Arrays.copyOf(cooldowns, cooldowns.length);
    }

    // -------------------------------------------------------------------------
    // Jujutsu Utility States (O key)
    // -------------------------------------------------------------------------

    public boolean isCeReinforcementActive() {
        return ceReinforcementActive;
    }

    public void setCeReinforcementActive(boolean active) {
        if (this.ceReinforcementActive != active) {
            this.ceReinforcementActive = active;
            this.dirty = true;
        }
    }

    public boolean isRctActive() {
        return rctActive;
    }

    public void setRctActive(boolean active) {
        if (this.rctActive != active) {
            this.rctActive = active;
            this.dirty = true;
        }
    }

    public boolean isSimpleDomainActive() {
        return simpleDomainActive;
    }

    public void setSimpleDomainActive(boolean active) {
        if (this.simpleDomainActive != active) {
            this.simpleDomainActive = active;
            this.dirty = true;
        }
    }

    /**
     * Cycles the player's utility state cleanly: OFF -> CE Reinforcement -> RCT -> Simple Domain -> OFF.
     */
    public void cycleUtilityState() {
        if (!ceReinforcementActive && !rctActive && !simpleDomainActive) {
            ceReinforcementActive = true;
        } else if (ceReinforcementActive && !rctActive && !simpleDomainActive) {
            ceReinforcementActive = false;
            rctActive = true;
        } else if (rctActive && !simpleDomainActive) {
            rctActive = false;
            simpleDomainActive = true;
        } else {
            ceReinforcementActive = false;
            rctActive = false;
            simpleDomainActive = false;
        }
        dirty = true;
    }

    public String getActiveStateLabel() {
        if (domainActive) return "DOMAIN EXPANSION";
        if (simpleDomainActive) return "SIMPLE DOMAIN";
        if (rctActive) return "REVERSE CURSED TECH";
        if (ceReinforcementActive) return "CE REINFORCEMENT";
        return "";
    }

    public boolean hasActiveAura() {
        return ceReinforcementActive || rctActive || simpleDomainActive || domainActive;
    }

    // -------------------------------------------------------------------------
    // Domain Expansion lifecycle
    // -------------------------------------------------------------------------

    public boolean isDomainActive() {
        return domainActive;
    }

    public int getDomainType() {
        return domainType;
    }

    public int getDomainTicks() {
        return domainTicks;
    }

    public boolean isDomainClashActive() {
        return domainClashActive;
    }

    public double getDomainCenterX() {
        return domainCenterX;
    }

    public double getDomainCenterY() {
        return domainCenterY;
    }

    public double getDomainCenterZ() {
        return domainCenterZ;
    }

    public void startDomain(int domainType, int durationTicks, double cx, double cy, double cz) {
        this.domainActive = true;
        this.domainType = domainType;
        this.domainTicks = Math.max(20, durationTicks);
        this.domainClashActive = false;
        this.domainCenterX = cx;
        this.domainCenterY = cy;
        this.domainCenterZ = cz;
        this.dirty = true;
    }

    public void setDomainClashActive(boolean clash) {
        if (this.domainClashActive != clash) {
            this.domainClashActive = clash;
            this.dirty = true;
        }
    }

    public void endDomain() {
        this.domainActive = false;
        this.domainType = 0;
        this.domainTicks = 0;
        this.domainClashActive = false;
        this.dirty = true;
    }

    // -------------------------------------------------------------------------
    // Cutscene lifecycle
    // -------------------------------------------------------------------------

    public boolean isCutsceneActive() {
        return cutsceneActive;
    }

    public int getCutsceneType() {
        return cutsceneType;
    }

    public int getCutsceneTicks() {
        return cutsceneTicks;
    }

    public int getCutsceneDuration() {
        return cutsceneDuration;
    }

    public void startCutscene(int type, int durationTicks) {
        this.cutsceneActive = true;
        this.cutsceneType = type;
        this.cutsceneTicks = 0;
        this.cutsceneDuration = Math.max(10, durationTicks);
        this.dirty = true;
    }

    public void endCutscene() {
        this.cutsceneActive = false;
        this.cutsceneType = 0;
        this.cutsceneTicks = 0;
        this.cutsceneDuration = 0;
        this.dirty = true;
    }

    // -------------------------------------------------------------------------
    // Sync flag
    // -------------------------------------------------------------------------

    public boolean isDirty() {
        return dirty;
    }

    public void clearDirty() {
        this.dirty = false;
    }

    public void markDirty() {
        this.dirty = true;
    }

    // -------------------------------------------------------------------------
    // Persistence & Cloning
    // -------------------------------------------------------------------------

    public void copyFrom(PlayerJujutsuData other) {
        this.maxCursedEnergy = other.maxCursedEnergy;
        this.cursedEnergy = other.cursedEnergy;
        this.ceRegenRate = other.ceRegenRate;
        this.cursedTechnique = other.cursedTechnique;
        this.comboStep = 0;
        this.comboWindowTicks = 0;
        this.blackFlashCooldownTicks = 0;
        this.lastHitGameTime = 0L;
        Arrays.fill(this.cooldowns, 0);
        this.ceReinforcementActive = false;
        this.rctActive = false;
        this.simpleDomainActive = false;
        this.endDomain();
        this.endCutscene();
        this.dirty = true;
    }

    public CompoundTag saveNBTData() {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("ce", cursedEnergy);
        tag.putFloat("maxCe", maxCursedEnergy);
        tag.putFloat("regen", ceRegenRate);
        tag.putInt("technique", cursedTechnique.getId());
        tag.putInt("comboStep", comboStep);
        tag.putInt("comboWindow", comboWindowTicks);
        tag.putInt("bfCooldown", blackFlashCooldownTicks);
        tag.putLong("lastHit", lastHitGameTime);
        tag.putIntArray("cooldowns", cooldowns);
        tag.putBoolean("ceReinforce", ceReinforcementActive);
        tag.putBoolean("rct", rctActive);
        tag.putBoolean("simpleDomain", simpleDomainActive);
        tag.putBoolean("domainActive", domainActive);
        tag.putInt("domainType", domainType);
        tag.putInt("domainTicks", domainTicks);
        tag.putBoolean("domainClash", domainClashActive);
        tag.putDouble("domainX", domainCenterX);
        tag.putDouble("domainY", domainCenterY);
        tag.putDouble("domainZ", domainCenterZ);
        tag.putBoolean("cutsceneActive", cutsceneActive);
        tag.putInt("cutsceneType", cutsceneType);
        tag.putInt("cutsceneTicks", cutsceneTicks);
        tag.putInt("cutsceneDuration", cutsceneDuration);
        return tag;
    }

    public void loadNBTData(CompoundTag tag) {
        if (tag == null) {
            return;
        }
        if (tag.contains("maxCe")) {
            this.maxCursedEnergy = Math.max(100.0F, tag.getFloat("maxCe"));
        }
        if (tag.contains("ce")) {
            this.cursedEnergy = Math.max(0.0F, Math.min(this.maxCursedEnergy, tag.getFloat("ce")));
        }
        if (tag.contains("regen")) {
            this.ceRegenRate = Math.max(0.0F, tag.getFloat("regen"));
        }
        if (tag.contains("technique")) {
            this.cursedTechnique = CursedTechnique.byId(tag.getInt("technique"));
        }
        this.comboStep = Math.max(0, Math.min(MAX_COMBO_STEPS - 1, tag.getInt("comboStep")));
        this.comboWindowTicks = Math.max(0, tag.getInt("comboWindow"));
        this.blackFlashCooldownTicks = Math.max(0, tag.getInt("bfCooldown"));
        this.lastHitGameTime = tag.getLong("lastHit");

        int[] savedCd = tag.getIntArray("cooldowns");
        for (int i = 0; i < cooldowns.length; i++) {
            cooldowns[i] = i < savedCd.length ? Math.max(0, savedCd[i]) : 0;
        }

        this.ceReinforcementActive = tag.getBoolean("ceReinforce");
        this.rctActive = tag.getBoolean("rct");
        this.simpleDomainActive = tag.getBoolean("simpleDomain");
        this.domainActive = tag.getBoolean("domainActive");
        this.domainType = tag.getInt("domainType");
        this.domainTicks = Math.max(0, tag.getInt("domainTicks"));
        this.domainClashActive = tag.getBoolean("domainClash");
        this.domainCenterX = tag.getDouble("domainX");
        this.domainCenterY = tag.getDouble("domainY");
        this.domainCenterZ = tag.getDouble("domainZ");
        this.cutsceneActive = tag.getBoolean("cutsceneActive");
        this.cutsceneType = tag.getInt("cutsceneType");
        this.cutsceneTicks = Math.max(0, tag.getInt("cutsceneTicks"));
        this.cutsceneDuration = Math.max(0, tag.getInt("cutsceneDuration"));
        this.dirty = false;
    }
}
