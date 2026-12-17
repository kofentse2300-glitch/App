package com.miraculousmod.core;

import java.util.List;

/**
 * Pure metadata definition for all 8 Miraculouses.
 * Intentionally free of Minecraft imports so JUnit can verify invariants directly.
 */
public enum MiraculousType {
    LADYBUG(
        "ladybug", "Ladybug", "Tikki", "Creation", "Ladybug Earrings", "Yo-Yo",
        "Tikki, Spots On!", "Spots Off!",
        0xE6193C, 0xFF5C8A, 0x16141C,
        "Yo-Yo Grapple", 40,
        "Spinning Shield", 140,
        "Lucky Charm", 360,
        5.5f, 1.32, 0.56, 2,
        List.of("Crimson Whip Flick", "Rising Crescent Spin", "Twin-Orbit Cyclone", "Spot-Strike Slam")
    ),
    CAT(
        "cat", "Cat Noir", "Plagg", "Destruction", "Cat Ring", "Baton",
        "Plagg, Claws Out!", "Claws In!",
        0x1D202B, 0x39FF7A, 0xF2C94C,
        "Baton Pole-Vault", 45,
        "Cyclone Rush", 120,
        "Cataclysm", 380,
        6.2f, 1.46, 0.64, 2,
        List.of("Panther Backhand", "Twin-Stick Cross-Slash", "Helicopter Sweep Kick", "Feral Pounce Crusher")
    ),
    FOX(
        "fox", "Rena Rouge", "Trixx", "Illusion", "Fox Necklace", "Flute",
        "Trixx, Let's Pounce!", "Let's Rest!",
        0xE86A17, 0xFFB84D, 0xF7F2E8,
        "Phantom Fox-Dash", 60,
        "Disorienting Chord", 150,
        "Mirage", 340,
        5.0f, 1.40, 0.60, 2,
        List.of("Amber Jab", "Fox-Step Back-Spin", "Flurry of Nine Notes", "Crescendo Somersault")
    ),
    TURTLE(
        "turtle", "Carapace", "Wayzz", "Protection", "Turtle Bracelet", "Shield",
        "Wayzz, Shell On!", "Shell Off!",
        0x228048, 0x4CFFA0, 0xA6E26B,
        "Ricochet Shield", 70,
        "Aegis Counter-Pulse", 130,
        "Shelter", 380,
        6.0f, 1.22, 0.50, 1,
        List.of("Buckler Bash", "Edge-Cleaver Arc", "Spinning Shell Ram", "Aegis Meteor Slam")
    ),
    BEE(
        "bee", "Queen Bee", "Pollen", "Subjection", "Bee Comb", "Spinning Top",
        "Pollen, Buzz On!", "Buzz Off!",
        0xF2B705, 0xFFE65C, 0x18161C,
        "Hive-Zip Dash", 48,
        "Pollen Vortex", 125,
        "Venom", 360,
        5.4f, 1.36, 0.58, 2,
        List.of("Stinger Whip", "Gyro Ricochet", "Hornet Hover-Spin", "Royal Guillotine Drop")
    ),
    BUTTERFLY(
        "butterfly", "Hawk Moth", "Nooroo", "Transmission", "Butterfly Brooch", "Cane",
        "Nooroo, Dark Wings Rise!", "Dark Wings Fall!",
        0x5A2E85, 0xC96BFF, 0xE5E0F5,
        "Dark-Wings Step", 65,
        "Akuma Swarm", 135,
        "Evilize", 400,
        5.8f, 1.28, 0.54, 1,
        List.of("Cane-Pommel Strike", "Hidden Rapier Thrust", "Crescent Flourish", "Sovereign Impale")
    ),
    PEACOCK(
        "peacock", "Mayura", "Duusu", "Emotion", "Peacock Brooch", "Fan",
        "Duusu, Spread My Feathers!", "Fall My Feathers!",
        0x1B3B8C, 0x1CCAD8, 0xFF4FD8,
        "Feather-Gale Vault", 55,
        "Amok Barrage", 120,
        "Amokize", 440,
        5.2f, 1.34, 0.62, 2,
        List.of("Plume Slice", "Waltz Reverse-Cut", "Gale of Feathers", "Empress Fan-Tempest")
    ),
    DRAGON(
        "dragon", "Ryuko", "Longg", "Perfection", "Dragon Choker", "Dragon Sword",
        "Longg, Bring The Storm!", "Open Sky!",
        0xC41628, 0xFFD15C, 0x5CE1E6,
        "Elemental Surge", 58,
        "Shift Dragon Stance", 30,
        "Tri-Dragon Tempest", 420,
        6.4f, 1.38, 0.58, 2,
        List.of("Cloud-Parting Slash", "Flowing River Cut", "Thunder-Fang Thrust", "Sovereign Dragon Fang")
    );

    public static final int CUTSCENE_TICKS = 64;
    public static final int DETRANSFORM_TICKS = 22;

    private final String id;
    private final String heroName;
    private final String kwamiName;
    private final String concept;
    private final String jewelName;
    private final String weaponName;
    private final String transformPhrase;
    private final String detransformPhrase;
    private final int primaryColor;
    private final int glowColor;
    private final int accentColor;
    private final String abilityRName;
    private final int cooldownRTicks;
    private final String abilityZName;
    private final int cooldownZTicks;
    private final String abilityGName;
    private final int cooldownGTicks;
    private final float baseComboDamage;
    private final double sprintSpeedMultiplier;
    private final double bonusJumpVelocity;
    private final int maxAirJumps;
    private final List<String> comboStepNames;

    MiraculousType(
        String id, String heroName, String kwamiName, String concept, String jewelName, String weaponName,
        String transformPhrase, String detransformPhrase,
        int primaryColor, int glowColor, int accentColor,
        String abilityRName, int cooldownRTicks,
        String abilityZName, int cooldownZTicks,
        String abilityGName, int cooldownGTicks,
        float baseComboDamage, double sprintSpeedMultiplier, double bonusJumpVelocity, int maxAirJumps,
        List<String> comboStepNames
    ) {
        this.id = id;
        this.heroName = heroName;
        this.kwamiName = kwamiName;
        this.concept = concept;
        this.jewelName = jewelName;
        this.weaponName = weaponName;
        this.transformPhrase = transformPhrase;
        this.detransformPhrase = detransformPhrase;
        this.primaryColor = primaryColor;
        this.glowColor = glowColor;
        this.accentColor = accentColor;
        this.abilityRName = abilityRName;
        this.cooldownRTicks = cooldownRTicks;
        this.abilityZName = abilityZName;
        this.cooldownZTicks = cooldownZTicks;
        this.abilityGName = abilityGName;
        this.cooldownGTicks = cooldownGTicks;
        this.baseComboDamage = baseComboDamage;
        this.sprintSpeedMultiplier = sprintSpeedMultiplier;
        this.bonusJumpVelocity = bonusJumpVelocity;
        this.maxAirJumps = maxAirJumps;
        this.comboStepNames = comboStepNames;
    }

    public String getId() { return id; }
    public String getHeroName() { return heroName; }
    public String getKwamiName() { return kwamiName; }
    public String getConcept() { return concept; }
    public String getJewelName() { return jewelName; }
    public String getWeaponName() { return weaponName; }
    public String getTransformPhrase() { return transformPhrase; }
    public String getDetransformPhrase() { return detransformPhrase; }
    public int getPrimaryColor() { return primaryColor; }
    public int getGlowColor() { return glowColor; }
    public int getAccentColor() { return accentColor; }
    public String getAbilityRName() { return abilityRName; }
    public int getCooldownRTicks() { return cooldownRTicks; }
    public String getAbilityZName() { return abilityZName; }
    public int getCooldownZTicks() { return cooldownZTicks; }
    public String getAbilityGName() { return abilityGName; }
    public int getCooldownGTicks() { return cooldownGTicks; }
    public float getBaseComboDamage() { return baseComboDamage; }
    public double getSprintSpeedMultiplier() { return sprintSpeedMultiplier; }
    public double getBonusJumpVelocity() { return bonusJumpVelocity; }
    public int getMaxAirJumps() { return maxAirJumps; }
    public List<String> getComboStepNames() { return comboStepNames; }

    public String getTransformAnim() { return "transform_" + id; }
    public String getRunAnim() { return "run_" + id; }
    public String getAirAnim() { return "air_" + id; }
    public String getComboAnim(int oneBasedStep) { return "combo_" + id + "_" + Math.max(1, Math.min(4, oneBasedStep)); }
    public String getAbilityAnim(char key) { return "ability_" + id + "_" + Character.toLowerCase(key); }

    public int getCooldownForSlot(int slot) {
        return switch (slot) {
            case 0 -> cooldownRTicks;
            case 1 -> cooldownZTicks;
            case 2 -> cooldownGTicks;
            default -> 20;
        };
    }

    public static MiraculousType byId(String id) {
        if (id == null || id.isEmpty()) return null;
        for (MiraculousType t : values()) {
            if (t.id.equalsIgnoreCase(id)) return t;
        }
        return null;
    }

    public static MiraculousType byOrdinal(int ord) {
        MiraculousType[] vals = values();
        if (ord < 0 || ord >= vals.length) return null;
        return vals[ord];
    }
}
