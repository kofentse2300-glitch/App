package com.blockbody.eval;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

public final class BlockEvaluationSummary {
    public static final double BASE_HEAD_HEALTH = 4.0; // 2.0 hearts

    private final double maxHealth;
    private final double armor;
    private final double toughness;
    private final double attackDamage;
    private final double attackSpeedBonus;
    private final double moveSpeedBonus;
    private final float jumpBoost;
    private final float fallDamageReduction;
    private final double knockbackResistance;
    private final float stepHeightBonus;
    private final float miningSpeedMultiplier;
    private final int miningHarvestTier;
    private final Set<BlockTrait> activeTraits;
    private final String synergyName;

    public BlockEvaluationSummary(
            double maxHealth,
            double armor,
            double toughness,
            double attackDamage,
            double attackSpeedBonus,
            double moveSpeedBonus,
            float jumpBoost,
            float fallDamageReduction,
            double knockbackResistance,
            float stepHeightBonus,
            float miningSpeedMultiplier,
            int miningHarvestTier,
            EnumSet<BlockTrait> activeTraits,
            String synergyName
    ) {
        this.maxHealth = maxHealth;
        this.armor = armor;
        this.toughness = toughness;
        this.attackDamage = attackDamage;
        this.attackSpeedBonus = attackSpeedBonus;
        this.moveSpeedBonus = moveSpeedBonus;
        this.jumpBoost = jumpBoost;
        this.fallDamageReduction = Math.min(1.0f, Math.max(0.0f, fallDamageReduction));
        this.knockbackResistance = Math.min(1.0, Math.max(0.0, knockbackResistance));
        this.stepHeightBonus = stepHeightBonus;
        this.miningSpeedMultiplier = miningSpeedMultiplier;
        this.miningHarvestTier = miningHarvestTier;
        this.activeTraits = Collections.unmodifiableSet(activeTraits);
        this.synergyName = synergyName;
    }

    public double maxHealth() { return maxHealth; }
    public double maxHearts() { return maxHealth / 2.0; }
    public double armor() { return armor; }
    public double toughness() { return toughness; }
    public double attackDamage() { return attackDamage; }
    public double attackSpeedBonus() { return attackSpeedBonus; }
    public double moveSpeedBonus() { return moveSpeedBonus; }
    public float jumpBoost() { return jumpBoost; }
    public float fallDamageReduction() { return fallDamageReduction; }
    public double knockbackResistance() { return knockbackResistance; }
    public float stepHeightBonus() { return stepHeightBonus; }
    public float miningSpeedMultiplier() { return miningSpeedMultiplier; }
    public int miningHarvestTier() { return miningHarvestTier; }
    public Set<BlockTrait> activeTraits() { return activeTraits; }
    public boolean hasTrait(BlockTrait trait) { return activeTraits.contains(trait); }
    public String synergyName() { return synergyName; }
}
