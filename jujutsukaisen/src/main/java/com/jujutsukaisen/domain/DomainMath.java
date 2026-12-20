package com.jujutsukaisen.domain;

import com.jujutsukaisen.capability.CursedTechnique;

/**
 * Pure Domain Expansion geometry, overlap/clash detection, expansion easing,
 * and tug-of-war resolution math (decoupled for JUnit 5 testing).
 */
public final class DomainMath {
    public enum DomainType {
        NONE(0, "", 0.0, 0, 0xFF000000, 0xFF000000),
        INFINITE_VOID(1, "INFINITE VOID", 26.0, 260, 0xFF66E2FF, 0xFF3E29FF),
        MALEVOLENT_SHRINE(2, "MALEVOLENT SHRINE", 28.0, 260, 0xFFFF1F38, 0xFF5A0610);

        private final int id;
        private final String displayName;
        private final double radius;
        private final int durationTicks;
        private final int primaryColor;
        private final int secondaryColor;

        DomainType(int id, String displayName, double radius, int durationTicks, int primaryColor, int secondaryColor) {
            this.id = id;
            this.displayName = displayName;
            this.radius = radius;
            this.durationTicks = durationTicks;
            this.primaryColor = primaryColor;
            this.secondaryColor = secondaryColor;
        }

        public int getId() {
            return id;
        }

        public String getDisplayName() {
            return displayName;
        }

        public double getRadius() {
            return radius;
        }

        public int getDurationTicks() {
            return durationTicks;
        }

        public int getPrimaryColor() {
            return primaryColor;
        }

        public int getSecondaryColor() {
            return secondaryColor;
        }

        public static DomainType byId(int id) {
            for (DomainType t : values()) {
                if (t.id == id) {
                    return t;
                }
            }
            return NONE;
        }

        public static DomainType forTechnique(CursedTechnique technique) {
            return switch (technique) {
                case LIMITLESS -> INFINITE_VOID;
                case SHRINE -> MALEVOLENT_SHRINE;
                default -> NONE;
            };
        }
    }

    public static final int DEFAULT_EXPAND_TICKS = 36;
    public static final int DEFAULT_CUTSCENE_TICKS = 48;
    public static final float DOMAIN_ACTIVATION_CE_COST = 180.0F;

    public static boolean isInsideDomain(double px, double py, double pz,
                                         double cx, double cy, double cz, double radius) {
        if (radius <= 0.0) {
            return false;
        }
        double dx = px - cx, dy = py - cy, dz = pz - cz;
        return (dx * dx + dy * dy + dz * dz) <= radius * radius;
    }

    public static boolean doDomainsOverlap(double ax, double ay, double az, double ar,
                                           double bx, double by, double bz, double br) {
        double dx = ax - bx, dy = ay - by, dz = az - bz;
        double sum = ar + br;
        return (dx * dx + dy * dy + dz * dz) <= sum * sum;
    }

    /**
     * Smooth ease-out-cubic barrier expansion progress [0..1].
     */
    public static double expansionProgress(int elapsedTicks, int expandTicks) {
        if (expandTicks <= 0) {
            return 1.0;
        }
        double t = Math.max(0.0, Math.min(1.0, (double) elapsedTicks / expandTicks));
        double inv = 1.0 - t;
        return 1.0 - inv * inv * inv;
    }

    /**
     * Advances clash balance in [-1, 1] (+ favors domain A, - favors domain B).
     */
    public static float stepClashBalance(float currentBalance, float ceRatioA, float ceRatioB, float stepRate) {
        float diff = ceRatioA - ceRatioB;
        float next = currentBalance + diff * stepRate;
        return Math.max(-1.0F, Math.min(1.0F, next));
    }

    /**
     * Sure-hit effects are blocked during an active clash or while a target maintains Simple Domain.
     */
    public static boolean isSureHitActive(boolean isClashing, boolean targetHasSimpleDomain) {
        return !isClashing && !targetHasSimpleDomain;
    }

    private DomainMath() {}
}
