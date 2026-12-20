package com.abyssalvoyage.core;

/**
 * Pure server-authoritative state machine for the Deepsea Rod R-spam reeling minigame.
 */
public final class FishingMinigameLogic {
    public enum CatchRarity {
        COMMON("Coastal Catch", 0xFF7DD3FC, 0.50, 0.009, 0.068),
        UNCOMMON("Reef Striker", 0xFF34D399, 0.25, 0.012, 0.062),
        RARE("Trench Predator", 0xFFFBBF24, 0.15, 0.015, 0.056),
        MYTHIC("Abyssal Mythic", 0xFFE879F9, 0.10, 0.019, 0.048);

        public final String label;
        public final int argbColor;
        public final double weight;
        public final double fightDrainPerTick;
        public final double reelGainPerPress;

        CatchRarity(String label, int argbColor, double weight, double fightDrainPerTick, double reelGainPerPress) {
            this.label = label;
            this.argbColor = argbColor;
            this.weight = weight;
            this.fightDrainPerTick = fightDrainPerTick;
            this.reelGainPerPress = reelGainPerPress;
        }
    }

    public enum Result {
        IN_PROGRESS,
        CAUGHT,
        ESCAPED,
        SNAPPED
    }

    public static final class ReelState {
        public double progress;
        public double tension;
        public int ticksRemaining;
        public int ticksSinceLastPress;
        public int pressesCount;
        public final CatchRarity rarity;
        public final String fishName;

        public ReelState(CatchRarity rarity, String fishName) {
            this.rarity = rarity;
            this.fishName = fishName;
            this.progress = 0.28;
            this.tension = 0.22;
            this.ticksRemaining = switch (rarity) {
                case COMMON -> 180;
                case UNCOMMON -> 220;
                case RARE -> 250;
                case MYTHIC -> 300;
            };
            this.ticksSinceLastPress = 0;
            this.pressesCount = 0;
        }

        public Result applyReelPress() {
            pressesCount++;
            ticksSinceLastPress = 0;
            progress = Math.min(1.0, progress + rarity.reelGainPerPress);
            tension = Math.min(1.0, tension + 0.085);
            if (progress >= 1.0) {
                return Result.CAUGHT;
            }
            if (tension >= 0.995) {
                return Result.SNAPPED;
            }
            return Result.IN_PROGRESS;
        }

        public Result tick() {
            ticksRemaining--;
            ticksSinceLastPress++;
            boolean surge = (ticksRemaining % 34) < 11;
            double drain = rarity.fightDrainPerTick * (surge ? 1.45 : 0.80);
            if (ticksSinceLastPress > 6) {
                progress = Math.max(0.0, progress - drain);
            } else {
                progress = Math.max(0.0, progress - drain * 0.25);
            }
            double cool = surge ? 0.015 : 0.032;
            tension = Math.max(0.05, tension - cool);
            if (progress >= 1.0) {
                return Result.CAUGHT;
            }
            if (progress <= 0.001 || ticksRemaining <= 0) {
                return Result.ESCAPED;
            }
            return Result.IN_PROGRESS;
        }
    }

    private FishingMinigameLogic() {}

    public static CatchRarity rollRarity(double random01, boolean deepWater, boolean squallOrTsunami) {
        double r = Math.max(0.0, Math.min(0.9999, random01));
        double mythicChance = 0.06 + (deepWater ? 0.07 : 0.0) + (squallOrTsunami ? 0.08 : 0.0);
        double rareChance = 0.14 + (deepWater ? 0.08 : 0.0);
        double uncommonChance = 0.26;
        if (r < mythicChance) return CatchRarity.MYTHIC;
        if (r < mythicChance + rareChance) return CatchRarity.RARE;
        if (r < mythicChance + rareChance + uncommonChance) return CatchRarity.UNCOMMON;
        return CatchRarity.COMMON;
    }

    public static String rollFishName(CatchRarity rarity, double random01) {
        int idx = (int) Math.floor(Math.max(0.0, Math.min(0.9999, random01)) * 3.0);
        return switch (rarity) {
            case COMMON -> new String[]{"Silver Herring", "Saltwater Cod", "Azure Salmon"}[idx];
            case UNCOMMON -> new String[]{"Reef Barracuda", "Abyssal Lanternfish", "Razor Piranha Juvenile"}[idx];
            case RARE -> new String[]{"Trench Swordfish", "Megalodon Remora", "Stormfront Marlin"}[idx];
            case MYTHIC -> new String[]{"Crown of the Kraken", "Void-Fin Coelacanth", "Sunlit Leviathan Koi"}[idx];
        };
    }
}
