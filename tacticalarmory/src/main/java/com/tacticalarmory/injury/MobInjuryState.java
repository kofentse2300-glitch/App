package com.tacticalarmory.injury;

import net.minecraft.nbt.CompoundTag;

public class MobInjuryState {
    public boolean leftLegInjured;
    public boolean rightLegInjured;
    public boolean leftArmInjured;
    public boolean rightArmInjured;
    public boolean chestWounded;
    public boolean headShot;
    public boolean weaponDropped;
    public int chestBleedTicks;
    public int headSnapTicks;
    public int limpPhaseTick;
    public int lastHitZoneOrdinal = -1;
    public int lastHitAgeTicks = 999;

    public boolean isLimping() {
        return (leftLegInjured ^ rightLegInjured) && !chestWounded;
    }

    public boolean isCrawling() {
        return leftLegInjured && rightLegInjured && !chestWounded;
    }

    public boolean isBothArmsCrippled() {
        return leftArmInjured && rightArmInjured;
    }

    public boolean canUseMeleeAttack() {
        if (chestWounded) return false;
        return !(leftArmInjured && rightArmInjured);
    }

    public float meleeDamageScale() {
        if (chestWounded || (leftArmInjured && rightArmInjured)) return 0.0F;
        if (leftArmInjured || rightArmInjured) return 0.45F;
        return 1.0F;
    }

    public float movementSpeedMultiplier() {
        if (chestWounded) return 0.0F;
        if (isCrawling()) return 0.24F;
        if (isLimping()) return 0.56F;
        return 1.0F;
    }

    /**
     * Applies a hit to the given limb zone. Returns true if the target should drop its held bow/weapon.
     */
    public boolean applyHit(HitZone zone, boolean holdsRangedWeapon) {
        this.lastHitZoneOrdinal = zone.ordinal();
        this.lastHitAgeTicks = 0;
        boolean triggerDrop = false;

        switch (zone) {
            case HEAD -> {
                this.headShot = true;
                this.headSnapTicks = 28;
            }
            case CHEST -> {
                this.chestWounded = true;
                this.chestBleedTicks = Math.max(this.chestBleedTicks, 180);
            }
            case LEFT_LEG -> this.leftLegInjured = true;
            case RIGHT_LEG -> this.rightLegInjured = true;
            case LEFT_ARM -> {
                this.leftArmInjured = true;
                if (holdsRangedWeapon && !this.weaponDropped) {
                    this.weaponDropped = true;
                    triggerDrop = true;
                }
            }
            case RIGHT_ARM -> {
                this.rightArmInjured = true;
                if (holdsRangedWeapon && !this.weaponDropped) {
                    this.weaponDropped = true;
                    triggerDrop = true;
                }
            }
        }
        return triggerDrop;
    }

    /**
     * Advances timers by 1 tick. Returns true when bleed-out damage should fire this tick.
     */
    public boolean tick() {
        this.lastHitAgeTicks++;
        if (this.headSnapTicks > 0) this.headSnapTicks--;
        if (this.isLimping() || this.isCrawling()) this.limpPhaseTick++;
        if (this.chestWounded && this.chestBleedTicks > 0) {
            this.chestBleedTicks--;
            return (this.chestBleedTicks % 18) == 0;
        }
        return false;
    }

    public boolean hasAnyInjury() {
        return leftLegInjured || rightLegInjured || leftArmInjured || rightArmInjured || chestWounded || headShot;
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putBoolean("LL", leftLegInjured);
        t.putBoolean("RL", rightLegInjured);
        t.putBoolean("LA", leftArmInjured);
        t.putBoolean("RA", rightArmInjured);
        t.putBoolean("CH", chestWounded);
        t.putBoolean("HD", headShot);
        t.putBoolean("WD", weaponDropped);
        t.putInt("BT", chestBleedTicks);
        t.putInt("HT", headSnapTicks);
        t.putInt("LZ", lastHitZoneOrdinal);
        t.putInt("LAge", lastHitAgeTicks);
        return t;
    }

    public void load(CompoundTag t) {
        this.leftLegInjured = t.getBoolean("LL");
        this.rightLegInjured = t.getBoolean("RL");
        this.leftArmInjured = t.getBoolean("LA");
        this.rightArmInjured = t.getBoolean("RA");
        this.chestWounded = t.getBoolean("CH");
        this.headShot = t.getBoolean("HD");
        this.weaponDropped = t.getBoolean("WD");
        this.chestBleedTicks = t.getInt("BT");
        this.headSnapTicks = t.getInt("HT");
        this.lastHitZoneOrdinal = t.contains("LZ") ? t.getInt("LZ") : -1;
        this.lastHitAgeTicks = t.getInt("LAge");
    }

    public MobInjuryState copy() {
        MobInjuryState c = new MobInjuryState();
        c.load(this.save());
        c.limpPhaseTick = this.limpPhaseTick;
        return c;
    }
}
