package com.inkwellforge.core;

/**
 * Computes classic Cuphead-style Victory Grades (S / A+ / A / B / C) from fight stats.
 */
public final class GradeCalculator {
    public static String evaluate(int elapsedTicks, int hpRemaining, int maxHp, int parries, int superCardsUsed) {
        int score = 0;
        // Time Bonus (<= 50s = +3, <= 85s = +2, <= 120s = +1)
        int seconds = Math.max(0, elapsedTicks / 20);
        if (seconds <= 50) score += 3;
        else if (seconds <= 85) score += 2;
        else if (seconds <= 120) score += 1;

        // HP Bonus
        if (hpRemaining >= maxHp) score += 3;
        else if (hpRemaining == maxHp - 1) score += 2;
        else if (hpRemaining >= 1) score += 1;

        // Parry Bonus (3+ pink parries = +3)
        score += Math.min(3, Math.max(0, parries));

        // Super Meter Bonus (6+ cards spent = +2, 3+ = +1)
        if (superCardsUsed >= 6) score += 2;
        else if (superCardsUsed >= 3) score += 1;

        if (score >= 10 && hpRemaining >= maxHp) return "S";
        if (score >= 9) return "A+";
        if (score >= 7) return "A";
        if (score >= 4) return "B";
        return "C";
    }

    private GradeCalculator() {}
}
