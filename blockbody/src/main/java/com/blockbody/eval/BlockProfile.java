package com.blockbody.eval;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

public final class BlockProfile {
    private final String categoryLabel;
    private final int heartCoreHalfHearts;
    private final int torsoHalfHearts;
    private final int limbHalfHearts;
    private final double torsoArmor;
    private final double limbArmor;
    private final double toughness;
    private final double armAttackDamage;
    private final double armAttackSpeed;
    private final float miningSpeedMultiplier;
    private final int miningHarvestTier;
    private final double legSpeedBonus;
    private final float legJumpBoost;
    private final float fallDamageReduction;
    private final double knockbackResist;
    private final EnumSet<BlockTrait> traits;

    public BlockProfile(
            String categoryLabel,
            int heartCoreHalfHearts,
            int torsoHalfHearts,
            int limbHalfHearts,
            double torsoArmor,
            double limbArmor,
            double toughness,
            double armAttackDamage,
            double armAttackSpeed,
            float miningSpeedMultiplier,
            int miningHarvestTier,
            double legSpeedBonus,
            float legJumpBoost,
            float fallDamageReduction,
            double knockbackResist,
            EnumSet<BlockTrait> traits
    ) {
        this.categoryLabel = categoryLabel;
        this.heartCoreHalfHearts = heartCoreHalfHearts;
        this.torsoHalfHearts = torsoHalfHearts;
        this.limbHalfHearts = limbHalfHearts;
        this.torsoArmor = torsoArmor;
        this.limbArmor = limbArmor;
        this.toughness = toughness;
        this.armAttackDamage = armAttackDamage;
        this.armAttackSpeed = armAttackSpeed;
        this.miningSpeedMultiplier = miningSpeedMultiplier;
        this.miningHarvestTier = miningHarvestTier;
        this.legSpeedBonus = legSpeedBonus;
        this.legJumpBoost = legJumpBoost;
        this.fallDamageReduction = fallDamageReduction;
        this.knockbackResist = knockbackResist;
        this.traits = traits.isEmpty() ? EnumSet.noneOf(BlockTrait.class) : EnumSet.copyOf(traits);
    }

    public String categoryLabel() { return categoryLabel; }
    public int heartCoreHalfHearts() { return heartCoreHalfHearts; }
    public int torsoHalfHearts() { return torsoHalfHearts; }
    public int limbHalfHearts() { return limbHalfHearts; }
    public double torsoArmor() { return torsoArmor; }
    public double limbArmor() { return limbArmor; }
    public double toughness() { return toughness; }
    public double armAttackDamage() { return armAttackDamage; }
    public double armAttackSpeed() { return armAttackSpeed; }
    public float miningSpeedMultiplier() { return miningSpeedMultiplier; }
    public int miningHarvestTier() { return miningHarvestTier; }
    public double legSpeedBonus() { return legSpeedBonus; }
    public float legJumpBoost() { return legJumpBoost; }
    public float fallDamageReduction() { return fallDamageReduction; }
    public double knockbackResist() { return knockbackResist; }
    public Set<BlockTrait> traits() { return Collections.unmodifiableSet(traits); }
    public boolean hasTrait(BlockTrait trait) { return traits.contains(trait); }
}
