package com.inkwellforge.core;

public final class SuperMeterEngine {
    public static final int CHARGE_PER_CARD = 100;
    public static final int MAX_CARDS = 5;
    public static final int MAX_CHARGE = CHARGE_PER_CARD * MAX_CARDS;
    public static final int PARRY_CHARGE_BONUS = CHARGE_PER_CARD;

    private int charge = 0;

    public void addHitCharge(float damage) {
        if (damage <= 0.0f) return;
        int gain = Math.max(4, Math.round(damage * 2.2f));
        addCharge(gain);
    }

    public void addParryCharge() { addCharge(PARRY_CHARGE_BONUS); }

    public void addCharge(int amount) {
        if (amount <= 0) return;
        charge = Math.min(MAX_CHARGE, charge + amount);
    }

    public int getCharge() { return charge; }
    public void setCharge(int value) { charge = Math.max(0, Math.min(MAX_CHARGE, value)); }
    public int getFullCards() { return charge / CHARGE_PER_CARD; }

    public float getPartialCardFill() {
        if (charge >= MAX_CHARGE) return 1.0f;
        return (charge % CHARGE_PER_CARD) / (float) CHARGE_PER_CARD;
    }

    public boolean canUseEx() { return charge >= CHARGE_PER_CARD; }
    public boolean canUseSuper() { return charge >= MAX_CHARGE; }

    public boolean consumeEx() {
        if (!canUseEx()) return false;
        charge -= CHARGE_PER_CARD;
        return true;
    }

    public boolean consumeSuper() {
        if (!canUseSuper()) return false;
        charge = 0;
        return true;
    }

    public void reset() { charge = 0; }
}
