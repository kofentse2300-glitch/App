package com.blockbody.eval;

public enum BlockTrait {
    FIRE_IMMUNITY("Fireproof Core", 0xFF6B2B, "Immune to fire, lava, and magma burns"),
    IGNITE_ON_HIT("Blazing Strike", 0xFF9F1C, "Punches ignite targets for 4s"),
    FREEZE_ON_HIT("Frostbite", 0x72DDF7, "Punches chill and slow targets"),
    THORNS("Spined Armor", 0x52B788, "Damages melee attackers and boosts punch pierce"),
    BOUNCE_SLIME("Elastic Bounce", 0x80ED99, "High bounce, zero fall damage, and knockback punches"),
    STICKY_HONEY("Honey Grip", 0xF4A261, "Slows struck foes and cushions falls"),
    EXPLOSIVE_CORE("Volatile Blast", 0xE63946, "Triggers shockwave bursts on heavy strikes or low HP"),
    AQUATIC("Tidal Conduit", 0x00B4D8, "Water breathing and swift swim speed"),
    LUMINOUS("Radiant Aura", 0xFFE66D, "Grants Night Vision and makes struck foes glow"),
    STEALTH_GLASS("Refractive Stealth", 0xA8DADC, "Monsters spot you only at close range"),
    REGEN_NATURE("Living Growth", 0x70E000, "Gentle passive regeneration and natural vitality"),
    SOUL_STRIDE("Soul Stride", 0x4EA8DE, "Rapid sprint boost and Wither resistance"),
    ICE_SKATE("Glacial Glide", 0xADE8F4, "High-speed momentum and slick stride"),
    WALL_CLIMB("Scaffold Grip", 0xDDA15E, "Climb up solid walls by pressing forward"),
    HASTE_ENERGY("Redstone Surge", 0xEF233C, "Boosts mining speed, attack speed, and Haste"),
    HEAVY_SLAM("Titan Slam", 0x9B9ECE, "Step up full blocks and deal heavy impact"),
    LOOT_FORTUNE("Gilded Fortune", 0xFFD166, "Increases Luck and bonus combat XP"),
    WITHER_TOUCH("Withering Decay", 0x6D597A, "Inflicts Wither on melee targets"),
    LEVITATION_FEATHER("Feather Drift", 0xE0AAFF, "Lowers fall damage and softens landings"),
    SHIELD_WARD("Aegis Ward", 0x4CC9F0, "Periodically grants Absorption shield hearts");

    private final String displayName;
    private final int color;
    private final String description;

    BlockTrait(String displayName, int color, String description) {
        this.displayName = displayName;
        this.color = color;
        this.description = description;
    }

    public String displayName() {
        return displayName;
    }

    public int color() {
        return color;
    }

    public String description() {
        return description;
    }
}
