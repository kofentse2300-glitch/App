package dev.relics.arcane;

/** Camera shake strength. Plain numbers only, so it is safe to load on a server. */
public final class Shake {
    public static float amount;

    public static void add(float a) {
        amount = Math.min(4f, Math.max(amount, a));
    }
}
