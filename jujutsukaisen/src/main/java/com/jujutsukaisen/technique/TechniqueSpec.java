package com.jujutsukaisen.technique;

import com.jujutsukaisen.capability.AbilitySlot;
import com.jujutsukaisen.capability.CursedTechnique;

/**
 * Pure balance & metadata lookup table for Limitless and Shrine ability kits.
 */
public final class TechniqueSpec {
    public record AbilityDef(
            CursedTechnique technique,
            AbilitySlot slot,
            String displayName,
            float ceCost,
            int cooldownTicks,
            float baseDamage,
            double range
    ) {}

    // Limitless [Gojo]
    public static final AbilityDef LIMITLESS_BLUE =
            new AbilityDef(CursedTechnique.LIMITLESS, AbilitySlot.ABILITY_R, "Lapse: Blue", 65.0F, 50, 3.0F, 14.0);
    public static final AbilityDef LIMITLESS_RED =
            new AbilityDef(CursedTechnique.LIMITLESS, AbilitySlot.ABILITY_Z, "Reversal: Red", 110.0F, 70, 14.0F, 18.0);
    public static final AbilityDef LIMITLESS_WARP =
            new AbilityDef(CursedTechnique.LIMITLESS, AbilitySlot.ABILITY_G, "Spatial Warp", 40.0F, 32, 0.0F, 18.0);
    public static final AbilityDef LIMITLESS_PURPLE =
            new AbilityDef(CursedTechnique.LIMITLESS, AbilitySlot.ABILITY_X, "Hollow Purple", 240.0F, 180, 28.0F, 30.0);

    // Shrine [Sukuna]
    public static final AbilityDef SHRINE_DISMANTLE =
            new AbilityDef(CursedTechnique.SHRINE, AbilitySlot.ABILITY_R, "Dismantle", 55.0F, 36, 7.5F, 22.0);
    public static final AbilityDef SHRINE_CLEAVE =
            new AbilityDef(CursedTechnique.SHRINE, AbilitySlot.ABILITY_Z, "Cleave", 105.0F, 68, 5.2F, 16.0);
    public static final AbilityDef SHRINE_STEP =
            new AbilityDef(CursedTechnique.SHRINE, AbilitySlot.ABILITY_G, "Spiderweb Step", 38.0F, 28, 6.0F, 10.0);
    public static final AbilityDef SHRINE_FUGA =
            new AbilityDef(CursedTechnique.SHRINE, AbilitySlot.ABILITY_X, "Fuga (Open)", 230.0F, 175, 26.0F, 26.0);

    public static AbilityDef lookup(CursedTechnique technique, AbilitySlot slot) {
        if (technique == CursedTechnique.LIMITLESS) {
            return switch (slot) {
                case ABILITY_R -> LIMITLESS_BLUE;
                case ABILITY_Z -> LIMITLESS_RED;
                case ABILITY_G -> LIMITLESS_WARP;
                case ABILITY_X -> LIMITLESS_PURPLE;
                default -> null;
            };
        }
        if (technique == CursedTechnique.SHRINE) {
            return switch (slot) {
                case ABILITY_R -> SHRINE_DISMANTLE;
                case ABILITY_Z -> SHRINE_CLEAVE;
                case ABILITY_G -> SHRINE_STEP;
                case ABILITY_X -> SHRINE_FUGA;
                default -> null;
            };
        }
        return null;
    }

    private TechniqueSpec() {}
}
