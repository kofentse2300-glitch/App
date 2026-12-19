package com.yonkofruits.core;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class FruitCatalog {
    public static final float MAX_ENERGY = 100.0f;
    public static final float ENERGY_REGEN_PER_TICK = 0.65f;

    private static final Map<FruitType, List<FormDefinition>> FORMS = new EnumMap<>(FruitType.class);
    private static final Map<FruitType, List<AbilityDefinition>> ABILITIES = new EnumMap<>(FruitType.class);

    static {
        FORMS.put(FruitType.NONE, List.of(
                new FormDefinition("none", "Normal", FruitType.NONE, 0, false, false, 0.0, 1.0, 0.0,
                        "", "", "", "", "", 0xFFFFFFFF)
        ));

        // 1. Gum-Gum / Hito Hito no Mi, Model: Nika
        FORMS.put(FruitType.GUM_NIKA, List.of(
                new FormDefinition("nika_base", "Base (Rubber)", FruitType.GUM_NIKA, 0, false, false, 2.0, 1.0, 0.03,
                        "", "nika_idle", "nika_run", "nika_transform", "Gomu Gomu!", 0xFFEF4444),
                new FormDefinition("nika_gear2", "Gear 2", FruitType.GUM_NIKA, 1, false, false, 3.0, 1.25, 0.09,
                        "nika_avatar", "nika_idle", "nika_run", "nika_transform", "GEAR SECOND!", 0xFFFB7185),
                new FormDefinition("nika_gear3", "Gear 3 (Giant)", FruitType.GUM_NIKA, 2, false, false, 5.0, 1.5, 0.01,
                        "nika_avatar", "nika_idle", "nika_run", "nika_transform", "GEAR THIRD!", 0xFF991B1B),
                new FormDefinition("nika_gear4_bounce", "Gear 4: Bounce-Man", FruitType.GUM_NIKA, 3, true, false, 9.0, 1.85, 0.08,
                        "nika_avatar", "nika_idle", "nika_run", "nika_transform", "BOUNCE-MAN!", 0xFFDC2626),
                new FormDefinition("nika_gear4_snake", "Gear 4: Snake-Man", FruitType.GUM_NIKA, 4, true, false, 7.0, 1.75, 0.14,
                        "nika_avatar", "nika_idle", "nika_run", "nika_transform", "SNAKE-MAN!", 0xFFF43F5E),
                new FormDefinition("nika_gear5", "Gear 5: Sun God Nika", FruitType.GUM_NIKA, 5, true, false, 12.0, 2.35, 0.15,
                        "nika_avatar", "nika_drum", "nika_run", "nika_drum", "GEAR FIFTH! SUN GOD NIKA!", 0xFFFFFFFF)
        ));

        ABILITIES.put(FruitType.GUM_NIKA, List.of(
                new AbilityDefinition("nika_pistol", FruitType.GUM_NIKA, 0, "Z", "Jet / Dawn Pistol",
                        "GOMU GOMU NO... PISTOL!", 24, 10f, 11f, 20f, 2.2f, false, 0,
                        "nika_punch", "nika_fist", 16, 0xFFFFFFFF, 0xFFEF4444),
                new AbilityDefinition("nika_gatling", FruitType.GUM_NIKA, 1, "X", "Kong / Dawn Gatling",
                        "GOMU GOMU NO... GATLING!", 52, 20f, 5.5f, 15f, 3.8f, true, 1,
                        "nika_punch", "nika_fist", 22, 0xFFFB7185, 0xFF18181B),
                new AbilityDefinition("nika_red_hawk", FruitType.GUM_NIKA, 2, "C", "Red Hawk / Over Kong",
                        "GOMU GOMU NO... RED HAWK!", 68, 24f, 20f, 14f, 4.5f, true, 2,
                        "nika_punch", "nika_fist", 24, 0xFFF97316, 0xFFDC2626),
                new AbilityDefinition("nika_rocket", FruitType.GUM_NIKA, 3, "V", "Dawn Rocket",
                        "GOMU GOMU NO... ROCKET!", 38, 12f, 9f, 26f, 2.5f, false, 0,
                        "nika_run", "shockwave_ring", 14, 0xFFFDE68A, 0xFFFFFFFF),
                new AbilityDefinition("nika_drum", FruitType.GUM_NIKA, 4, "G", "Drums of Liberation",
                        "DOOM-DUT-DA-DA! CONQUEROR'S HAKI!", 100, 30f, 14f, 0f, 11.0f, false, 0,
                        "nika_drum", "shockwave_ring", 32, 0xFFFFFFFF, 0xFFEF4444),
                new AbilityDefinition("nika_bajrang", FruitType.GUM_NIKA, 5, "B", "Bajrang Gun",
                        "GOMU GOMU NO... BAJRANG GUN!", 160, 48f, 34f, 18f, 8.5f, true, 4,
                        "nika_transform", "nika_fist", 40, 0xFF18181B, 0xFFEF4444)
        ));

        // 2. Uo Uo no Mi, Model: Seiryu (Azure Dragon)
        FORMS.put(FruitType.DRAGON, List.of(
                new FormDefinition("dragon_base", "Base (Draconic Scales)", FruitType.DRAGON, 0, false, false, 4.0, 1.0, 0.01,
                        "", "dragon_idle", "dragon_fly", "dragon_transform", "Seiryu Scales!", 0xFF38BDF8),
                new FormDefinition("dragon_hybrid", "Hybrid Form", FruitType.DRAGON, 1, true, false, 10.0, 1.7, 0.07,
                        "dragon_hybrid", "dragon_idle", "dragon_fly", "dragon_transform", "WORORORO! HYBRID FORM!", 0xFF0EA5E9),
                new FormDefinition("dragon_beast", "Full Azure Dragon", FruitType.DRAGON, 2, true, true, 14.0, 2.15, 0.11,
                        "dragon_beast", "dragon_fly", "dragon_fly", "dragon_transform", "UO UO NO MI: AZURE DRAGON!", 0xFF0284C7)
        ));

        ABILITIES.put(FruitType.DRAGON, List.of(
                new AbilityDefinition("dragon_boro", FruitType.DRAGON, 0, "Z", "Boro Breath",
                        "BORO BREATH!", 75, 28f, 22f, 36f, 3.8f, true, 3,
                        "dragon_breath", "beam_bolt", 26, 0xFFF97316, 0xFFFDE047),
                new AbilityDefinition("dragon_kaifu", FruitType.DRAGON, 1, "X", "Kaifu (Demolition Gust)",
                        "DEMOLITION GUST!", 42, 16f, 12f, 28f, 3.5f, false, 0,
                        "dragon_breath", "shockwave_ring", 18, 0xFF38BDF8, 0xFFE0F2FE),
                new AbilityDefinition("dragon_tatsumaki", FruitType.DRAGON, 2, "C", "Tatsumaki (Twister)",
                        "DRAGON TWISTER!", 88, 26f, 10f, 14f, 8.0f, true, 1,
                        "dragon_transform", "tornado_vortex", 48, 0xFF0EA5E9, 0xFFF8FAFC),
                new AbilityDefinition("dragon_clouds", FruitType.DRAGON, 3, "V", "Homura Gumo (Flame Clouds)",
                        "FLAME CLOUDS!", 45, 14f, 0f, 0f, 5.0f, false, 0,
                        "dragon_fly", "shockwave_ring", 20, 0xFFF97316, 0xFFEF4444),
                new AbilityDefinition("dragon_ragnaraku", FruitType.DRAGON, 4, "G", "Thunder Bagua",
                        "RAIMEI HAKKE!", 64, 24f, 25f, 16f, 4.2f, true, 2,
                        "dragon_slam", "shockwave_ring", 20, 0xFF7E22CE, 0xFFEF4444),
                new AbilityDefinition("dragon_kaen_daiko", FruitType.DRAGON, 5, "B", "Kaen Daiko (Flame Dragon)",
                        "FLAMING DRUM DRAGON!", 170, 52f, 36f, 26f, 9.0f, true, 4,
                        "dragon_transform", "dragon_beast", 44, 0xFFEA580C, 0xFFFEF08A)
        ));

        // 3. Jiki Jiki no Mi (Magnet Fruit)
        FORMS.put(FruitType.MAGNET, List.of(
                new FormDefinition("magnet_base", "Base (Scrap Aura)", FruitType.MAGNET, 0, false, false, 3.0, 1.0, 0.01,
                        "", "magnet_idle", "magnet_idle", "magnet_transform", "Jiki Jiki!", 0xFFE879F9),
                new FormDefinition("magnet_gibson", "Punk Gibson Armor", FruitType.MAGNET, 1, false, false, 8.0, 1.45, 0.02,
                        "magnet_mech", "magnet_idle", "magnet_idle", "magnet_transform", "PUNK GIBSON!", 0xFFA855F7),
                new FormDefinition("magnet_rotten", "Punk Rotten Mech", FruitType.MAGNET, 2, true, false, 13.0, 1.95, 0.05,
                        "magnet_mech", "magnet_idle", "magnet_idle", "magnet_transform", "PUNK ROTTEN!", 0xFFD946EF)
        ));

        ABILITIES.put(FruitType.MAGNET, List.of(
                new AbilityDefinition("magnet_repel", FruitType.MAGNET, 0, "Z", "Repel",
                        "REPEL!", 32, 12f, 10f, 10f, 7.5f, false, 0,
                        "magnet_repel", "shockwave_ring", 16, 0xFFE879F9, 0xFF818CF8),
                new AbilityDefinition("magnet_attract", FruitType.MAGNET, 1, "X", "Attract",
                        "ATTRACT!", 36, 12f, 6f, 18f, 9.0f, false, 0,
                        "magnet_attract", "shockwave_ring", 20, 0xFF818CF8, 0xFF38BDF8),
                new AbilityDefinition("magnet_gibson", FruitType.MAGNET, 2, "C", "Punk Gibson Slam",
                        "PUNK GIBSON!", 58, 22f, 20f, 10f, 5.0f, true, 2,
                        "magnet_repel", "magnet_mech", 22, 0xFF64748B, 0xFFE879F9),
                new AbilityDefinition("magnet_bull", FruitType.MAGNET, 3, "V", "Punk Corna Dio",
                        "PUNK CORNA DIO!", 92, 30f, 24f, 26f, 4.2f, true, 2,
                        "magnet_transform", "magnet_bull", 36, 0xFF94A3B8, 0xFFD946EF),
                new AbilityDefinition("magnet_assign", FruitType.MAGNET, 4, "G", "Assign (Awakening)",
                        "ASSIGN! NORTH & SOUTH!", 84, 28f, 16f, 16f, 8.5f, false, 0,
                        "magnet_attract", "shockwave_ring", 28, 0xFFF472B6, 0xFF38BDF8),
                new AbilityDefinition("magnet_damned_punk", FruitType.MAGNET, 5, "B", "Damned Punk Railgun",
                        "DAMNED PUNK!", 145, 44f, 35f, 44f, 3.6f, true, 3,
                        "magnet_railgun", "magnet_cannon", 36, 0xFFE879F9, 0xFF22D3EE)
        ));

        // 4. Tori Tori no Mi, Model: Phoenix
        FORMS.put(FruitType.PHOENIX, List.of(
                new FormDefinition("phoenix_base", "Base (Blue Embers)", FruitType.PHOENIX, 0, false, false, 2.0, 1.0, 0.03,
                        "", "phoenix_idle", "phoenix_fly", "phoenix_transform", "Blue Flame!", 0xFF22D3EE),
                new FormDefinition("phoenix_hybrid", "Hybrid Phoenix Wings", FruitType.PHOENIX, 1, true, false, 7.0, 1.45, 0.11,
                        "phoenix_hybrid", "phoenix_idle", "phoenix_fly", "phoenix_transform", "PHOENIX HYBRID!", 0xFF06B6D4),
                new FormDefinition("phoenix_beast", "Full Phoenix Form", FruitType.PHOENIX, 2, true, true, 10.0, 1.75, 0.16,
                        "phoenix_beast", "phoenix_fly", "phoenix_fly", "phoenix_transform", "TORI TORI NO MI: PHOENIX!", 0xFF0891B2)
        ));

        ABILITIES.put(FruitType.PHOENIX, List.of(
                new AbilityDefinition("phoenix_bluebird", FruitType.PHOENIX, 0, "Z", "Bluebird Kick",
                        "BLUEBIRD!", 36, 14f, 15f, 22f, 3.2f, false, 0,
                        "phoenix_dive", "shockwave_ring", 18, 0xFF22D3EE, 0xFFFACC15),
                new AbilityDefinition("phoenix_hooin", FruitType.PHOENIX, 1, "X", "Imperial Flame (Hoo-in)",
                        "HOO-IN!", 48, 18f, 13f, 12f, 7.0f, false, 0,
                        "phoenix_transform", "shockwave_ring", 24, 0xFF06B6D4, 0xFFFDE047),
                new AbilityDefinition("phoenix_thistle", FruitType.PHOENIX, 2, "C", "Undying Thistle Shield",
                        "UNDYING THISTLE!", 64, 20f, 8f, 0f, 5.5f, false, 0,
                        "phoenix_heal", "shockwave_ring", 36, 0xFF38BDF8, 0xFFE0F2FE),
                new AbilityDefinition("phoenix_regen", FruitType.PHOENIX, 3, "V", "Phoenix Regeneration",
                        "FLAMES OF REGENERATION!", 76, 22f, 0f, 0f, 4.5f, false, 0,
                        "phoenix_heal", "shockwave_ring", 26, 0xFF22D3EE, 0xFFFACC15),
                new AbilityDefinition("phoenix_talons", FruitType.PHOENIX, 4, "G", "Crane Talons",
                        "CRANE TALONS!", 52, 18f, 18f, 14f, 4.8f, false, 0,
                        "phoenix_dive", "phoenix_hybrid", 20, 0xFF0EA5E9, 0xFFFDE047),
                new AbilityDefinition("phoenix_resurrection", FruitType.PHOENIX, 5, "B", "Resurrection Blaze",
                        "TENSEI NO SOEN!", 150, 42f, 28f, 0f, 12.0f, false, 0,
                        "phoenix_heal", "phoenix_beast", 42, 0xFF06B6D4, 0xFFFEF08A)
        ));
    }

    private FruitCatalog() {}

    public static List<FormDefinition> getForms(FruitType fruit) {
        return FORMS.getOrDefault(fruit == null ? FruitType.NONE : fruit, FORMS.get(FruitType.NONE));
    }

    public static FormDefinition getForm(FruitType fruit, int index) {
        List<FormDefinition> forms = getForms(fruit);
        if (forms.isEmpty()) return FORMS.get(FruitType.NONE).get(0);
        int clamped = Math.max(0, Math.min(index, forms.size() - 1));
        return forms.get(clamped);
    }

    public static int nextFormIndex(FruitType fruit, int currentIndex, boolean resetToBase) {
        if (resetToBase) return 0;
        List<FormDefinition> forms = getForms(fruit);
        if (forms.size() <= 1) return 0;
        return (currentIndex + 1) % forms.size();
    }

    public static List<AbilityDefinition> getAbilities(FruitType fruit) {
        return ABILITIES.getOrDefault(fruit == null ? FruitType.NONE : fruit, List.of());
    }

    public static AbilityDefinition getAbility(FruitType fruit, int slot) {
        List<AbilityDefinition> list = getAbilities(fruit);
        for (AbilityDefinition ability : list) {
            if (ability.slot() == slot) return ability;
        }
        return null;
    }

    public static List<FruitType> playableFruits() {
        return List.of(FruitType.GUM_NIKA, FruitType.DRAGON, FruitType.MAGNET, FruitType.PHOENIX);
    }
}
