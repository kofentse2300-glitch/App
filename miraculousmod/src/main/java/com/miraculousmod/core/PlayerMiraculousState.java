package com.miraculousmod.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.phys.Vec3;

public final class PlayerMiraculousState {
    private MiraculousType activeType;
    private MiraculousType pendingType;
    private int cutsceneTicks;
    private boolean detransforming;
    private int activeWeaponAnimTicks;

    private DragonStance dragonStance = DragonStance.WIND;
    private final ComboEngine combo = new ComboEngine();
    private final CooldownTracker cooldowns = new CooldownTracker();

    // Movement tracking
    private int airJumpsUsed;
    private int wallKickCooldown;
    private int hoverTicksRemaining = 50;
    private int windFormTicks;

    // Special armed / active states
    private int cataclysmArmedTicks;
    private int venomArmedTicks;
    private int yoyoShieldTicks;
    private int aegisGuardTicks;
    private int foxAmbushTicks;
    private int tempestTicks;

    // Grapple tether state
    private Vec3 grappleAnchor;
    private int grappleTicks;

    // Saved vanilla armor before transformation
    private ListTag savedArmor = new ListTag();
    private boolean hasSavedArmor;

    public MiraculousType getActiveType() { return activeType; }
    public void setActiveType(MiraculousType t) { this.activeType = t; }
    public MiraculousType getPendingType() { return pendingType; }
    public void setPendingType(MiraculousType t) { this.pendingType = t; }
    public int getCutsceneTicks() { return cutsceneTicks; }
    public void setCutsceneTicks(int ticks) { this.cutsceneTicks = ticks; }
    public boolean isInCutscene() { return cutsceneTicks > 0; }
    public boolean isDetransforming() { return detransforming; }
    public void setDetransforming(boolean d) { this.detransforming = d; }
    public boolean isTransformed() { return activeType != null && !detransforming; }

    public int getActiveWeaponAnimTicks() { return activeWeaponAnimTicks; }
    public void setActiveWeaponAnimTicks(int t) { this.activeWeaponAnimTicks = t; }

    public DragonStance getDragonStance() { return dragonStance; }
    public void setDragonStance(DragonStance s) { this.dragonStance = s == null ? DragonStance.WIND : s; }
    public ComboEngine getCombo() { return combo; }
    public CooldownTracker getCooldowns() { return cooldowns; }

    public int getAirJumpsUsed() { return airJumpsUsed; }
    public void setAirJumpsUsed(int n) { this.airJumpsUsed = n; }
    public int getWallKickCooldown() { return wallKickCooldown; }
    public void setWallKickCooldown(int t) { this.wallKickCooldown = t; }
    public int getHoverTicksRemaining() { return hoverTicksRemaining; }
    public void setHoverTicksRemaining(int t) { this.hoverTicksRemaining = Math.max(0, Math.min(60, t)); }
    public int getWindFormTicks() { return windFormTicks; }
    public void setWindFormTicks(int t) { this.windFormTicks = t; }

    public int getCataclysmArmedTicks() { return cataclysmArmedTicks; }
    public void setCataclysmArmedTicks(int t) { this.cataclysmArmedTicks = t; }
    public int getVenomArmedTicks() { return venomArmedTicks; }
    public void setVenomArmedTicks(int t) { this.venomArmedTicks = t; }
    public int getYoyoShieldTicks() { return yoyoShieldTicks; }
    public void setYoyoShieldTicks(int t) { this.yoyoShieldTicks = t; }
    public int getAegisGuardTicks() { return aegisGuardTicks; }
    public void setAegisGuardTicks(int t) { this.aegisGuardTicks = t; }
    public int getFoxAmbushTicks() { return foxAmbushTicks; }
    public void setFoxAmbushTicks(int t) { this.foxAmbushTicks = t; }
    public int getTempestTicks() { return tempestTicks; }
    public void setTempestTicks(int t) { this.tempestTicks = t; }

    public Vec3 getGrappleAnchor() { return grappleAnchor; }
    public void setGrappleAnchor(Vec3 pos, int ticks) { this.grappleAnchor = pos; this.grappleTicks = ticks; }
    public int getGrappleTicks() { return grappleTicks; }
    public void clearGrapple() { this.grappleAnchor = null; this.grappleTicks = 0; }

    public ListTag getSavedArmor() { return savedArmor; }
    public void setSavedArmor(ListTag list) { this.savedArmor = list; this.hasSavedArmor = true; }
    public boolean hasSavedArmor() { return hasSavedArmor; }
    public void clearSavedArmor() { this.savedArmor = new ListTag(); this.hasSavedArmor = false; }

    public void tickTimers() {
        combo.tick();
        cooldowns.tick();
        if (activeWeaponAnimTicks > 0) activeWeaponAnimTicks--;
        if (wallKickCooldown > 0) wallKickCooldown--;
        if (windFormTicks > 0) windFormTicks--;
        if (cataclysmArmedTicks > 0) cataclysmArmedTicks--;
        if (venomArmedTicks > 0) venomArmedTicks--;
        if (yoyoShieldTicks > 0) yoyoShieldTicks--;
        if (aegisGuardTicks > 0) aegisGuardTicks--;
        if (foxAmbushTicks > 0) foxAmbushTicks--;
        if (tempestTicks > 0) tempestTicks--;
        if (grappleTicks > 0) {
            grappleTicks--;
            if (grappleTicks == 0) grappleAnchor = null;
        }
    }

    public int getArmedFlags() {
        int f = 0;
        if (cataclysmArmedTicks > 0) f |= 1;
        if (venomArmedTicks > 0) f |= 2;
        if (yoyoShieldTicks > 0) f |= 4;
        if (aegisGuardTicks > 0) f |= 8;
        if (windFormTicks > 0) f |= 16;
        if (activeWeaponAnimTicks > 0) f |= 32;
        if (foxAmbushTicks > 0) f |= 64;
        return f;
    }

    public void clearCombatStates() {
        combo.reset();
        cataclysmArmedTicks = 0;
        venomArmedTicks = 0;
        yoyoShieldTicks = 0;
        aegisGuardTicks = 0;
        foxAmbushTicks = 0;
        tempestTicks = 0;
        windFormTicks = 0;
        clearGrapple();
    }

    public CompoundTag saveToTag() {
        CompoundTag tag = new CompoundTag();
        if (activeType != null) tag.putString("Active", activeType.getId());
        tag.putInt("Stance", dragonStance.getIndex());
        tag.putBoolean("HasSavedArmor", hasSavedArmor);
        if (hasSavedArmor) tag.put("SavedArmor", savedArmor.copy());
        return tag;
    }

    public void loadFromTag(CompoundTag tag) {
        if (tag == null) return;
        activeType = MiraculousType.byId(tag.getString("Active"));
        dragonStance = DragonStance.byIndex(tag.getInt("Stance"));
        hasSavedArmor = tag.getBoolean("HasSavedArmor");
        if (hasSavedArmor && tag.contains("SavedArmor", Tag.TAG_LIST)) {
            savedArmor = tag.getList("SavedArmor", Tag.TAG_COMPOUND).copy();
        }
    }
}
