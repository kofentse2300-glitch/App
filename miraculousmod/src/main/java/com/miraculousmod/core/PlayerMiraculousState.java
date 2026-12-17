package com.miraculousmod.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.phys.Vec3;

public final class PlayerMiraculousState {
    public static final int FLAG_CATACLYSM = 1;
    public static final int FLAG_VENOM = 2;
    public static final int FLAG_YOYO_SHIELD = 4;
    public static final int FLAG_SHELL_GUARD = 8;
    public static final int FLAG_WIND_FORM = 16;
    public static final int FLAG_WEAPON_ACTIVE = 32;
    public static final int FLAG_FOX_AMBUSH = 64;
    public static final int FLAG_WATER_FORM = 128;
    public static final int FLAG_LUCKY_CHARM_ARMED = 256;
    public static final int FLAG_BATON_SPIN = 512;
    public static final int FLAG_BEE_SPIN = 1024;
    public static final int FLAG_SHIELD_SURF = 2048;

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
    private int hoverTicksRemaining = 120;
    private int windFormTicks;
    private int waterFormTicks;
    private int shieldSurfTicks;

    // Special armed / active states
    private int cataclysmArmedTicks;
    private int venomArmedTicks;
    private int luckyCharmArmedTicks;
    private int yoyoShieldTicks;
    private int aegisGuardTicks;
    private int batonSpinTicks;
    private int beeSpinTicks;
    private int foxAmbushTicks;
    private int tempestTicks;

    // Active swing state (synced from client hold-R)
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
    public void setCutsceneTicks(int ticks) { this.cutsceneTicks = Math.max(0, ticks); }
    public boolean isInCutscene() { return cutsceneTicks > 0; }
    public boolean isDetransforming() { return detransforming; }
    public void setDetransforming(boolean d) { this.detransforming = d; }
    public boolean isTransformed() { return activeType != null && !detransforming; }

    public int getActiveWeaponAnimTicks() { return activeWeaponAnimTicks; }
    public void setActiveWeaponAnimTicks(int t) { this.activeWeaponAnimTicks = Math.max(0, t); }
    public DragonStance getDragonStance() { return dragonStance; }
    public void setDragonStance(DragonStance s) { this.dragonStance = s == null ? DragonStance.WIND : s; }

    public ComboEngine getCombo() { return combo; }
    public CooldownTracker getCooldowns() { return cooldowns; }

    public int getAirJumpsUsed() { return airJumpsUsed; }
    public void setAirJumpsUsed(int n) { this.airJumpsUsed = Math.max(0, n); }
    public int getWallKickCooldown() { return wallKickCooldown; }
    public void setWallKickCooldown(int t) { this.wallKickCooldown = Math.max(0, t); }
    public int getHoverTicksRemaining() { return hoverTicksRemaining; }
    public void setHoverTicksRemaining(int t) { this.hoverTicksRemaining = Math.max(0, Math.min(120, t)); }

    public int getWindFormTicks() { return windFormTicks; }
    public void setWindFormTicks(int t) { this.windFormTicks = Math.max(0, t); }
    public int getWaterFormTicks() { return waterFormTicks; }
    public void setWaterFormTicks(int t) { this.waterFormTicks = Math.max(0, t); }
    public int getShieldSurfTicks() { return shieldSurfTicks; }
    public void setShieldSurfTicks(int t) { this.shieldSurfTicks = Math.max(0, t); }

    public int getCataclysmArmedTicks() { return cataclysmArmedTicks; }
    public void setCataclysmArmedTicks(int t) { this.cataclysmArmedTicks = Math.max(0, t); }
    public int getVenomArmedTicks() { return venomArmedTicks; }
    public void setVenomArmedTicks(int t) { this.venomArmedTicks = Math.max(0, t); }
    public int getLuckyCharmArmedTicks() { return luckyCharmArmedTicks; }
    public void setLuckyCharmArmedTicks(int t) { this.luckyCharmArmedTicks = Math.max(0, t); }
    public int getYoyoShieldTicks() { return yoyoShieldTicks; }
    public void setYoyoShieldTicks(int t) { this.yoyoShieldTicks = Math.max(0, t); }
    public int getAegisGuardTicks() { return aegisGuardTicks; }
    public void setAegisGuardTicks(int t) { this.aegisGuardTicks = Math.max(0, t); }
    public int getBatonSpinTicks() { return batonSpinTicks; }
    public void setBatonSpinTicks(int t) { this.batonSpinTicks = Math.max(0, t); }
    public int getBeeSpinTicks() { return beeSpinTicks; }
    public void setBeeSpinTicks(int t) { this.beeSpinTicks = Math.max(0, t); }
    public int getFoxAmbushTicks() { return foxAmbushTicks; }
    public void setFoxAmbushTicks(int t) { this.foxAmbushTicks = Math.max(0, t); }
    public int getTempestTicks() { return tempestTicks; }
    public void setTempestTicks(int t) { this.tempestTicks = Math.max(0, t); }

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
        if (waterFormTicks > 0) waterFormTicks--;
        if (shieldSurfTicks > 0) shieldSurfTicks--;
        if (cataclysmArmedTicks > 0) cataclysmArmedTicks--;
        if (venomArmedTicks > 0) venomArmedTicks--;
        if (luckyCharmArmedTicks > 0) luckyCharmArmedTicks--;
        if (yoyoShieldTicks > 0) yoyoShieldTicks--;
        if (aegisGuardTicks > 0) aegisGuardTicks--;
        if (batonSpinTicks > 0) batonSpinTicks--;
        if (beeSpinTicks > 0) beeSpinTicks--;
        if (foxAmbushTicks > 0) foxAmbushTicks--;
        if (tempestTicks > 0) tempestTicks--;
        if (grappleTicks > 0) {
            grappleTicks--;
            if (grappleTicks == 0) grappleAnchor = null;
        }
    }

    public int getArmedFlags() {
        int f = 0;
        if (cataclysmArmedTicks > 0) f |= FLAG_CATACLYSM;
        if (venomArmedTicks > 0) f |= FLAG_VENOM;
        if (yoyoShieldTicks > 0) f |= FLAG_YOYO_SHIELD;
        if (aegisGuardTicks > 0) f |= FLAG_SHELL_GUARD;
        if (windFormTicks > 0) f |= FLAG_WIND_FORM;
        if (activeWeaponAnimTicks > 0) f |= FLAG_WEAPON_ACTIVE;
        if (foxAmbushTicks > 0) f |= FLAG_FOX_AMBUSH;
        if (waterFormTicks > 0) f |= FLAG_WATER_FORM;
        if (luckyCharmArmedTicks > 0) f |= FLAG_LUCKY_CHARM_ARMED;
        if (batonSpinTicks > 0) f |= FLAG_BATON_SPIN;
        if (beeSpinTicks > 0) f |= FLAG_BEE_SPIN;
        if (shieldSurfTicks > 0) f |= FLAG_SHIELD_SURF;
        return f;
    }

    public void clearCombatStates() {
        combo.reset();
        cataclysmArmedTicks = 0;
        venomArmedTicks = 0;
        luckyCharmArmedTicks = 0;
        yoyoShieldTicks = 0;
        aegisGuardTicks = 0;
        batonSpinTicks = 0;
        beeSpinTicks = 0;
        foxAmbushTicks = 0;
        tempestTicks = 0;
        windFormTicks = 0;
        waterFormTicks = 0;
        shieldSurfTicks = 0;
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
