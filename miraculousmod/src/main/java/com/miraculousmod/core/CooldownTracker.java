package com.miraculousmod.core;

public final class CooldownTracker {
    private final int[] remaining = new int[3];
    private final int[] max = new int[] { 40, 120, 360 };

    public void tick() {
        for (int i = 0; i < 3; i++) {
            if (remaining[i] > 0) remaining[i]--;
        }
    }

    public boolean isReady(int slot) {
        return slot >= 0 && slot < 3 && remaining[slot] <= 0;
    }

    public void start(int slot, int ticks) {
        if (slot < 0 || slot >= 3) return;
        int clamped = Math.max(0, ticks);
        remaining[slot] = clamped;
        max[slot] = Math.max(1, clamped);
    }

    public int getRemaining(int slot) {
        return (slot >= 0 && slot < 3) ? remaining[slot] : 0;
    }

    public int getMax(int slot) {
        return (slot >= 0 && slot < 3) ? max[slot] : 1;
    }

    public void clearAll() {
        for (int i = 0; i < 3; i++) remaining[i] = 0;
    }
}
