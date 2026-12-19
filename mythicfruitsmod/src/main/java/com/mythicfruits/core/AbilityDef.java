package com.mythicfruits.core;

public record AbilityDef(
        FruitType fruit,
        int slot,
        String keyLabel,
        String id,
        String displayName,
        int cooldownTicks,
        float baseDamage,
        float staminaCost,
        String playerAnim,
        String entityModel,
        String vfxKind
) {
    public static final AbilityDef[] ALL = new AbilityDef[]{
            new AbilityDef(FruitType.GUM_GUM, 0, "Z", "gum_pistol", "Pistol / Dawn Pistol", 35, 10.0f, 12.0f, "pistol_punch", "elastic_fist", "haki_punch"),
            new AbilityDef(FruitType.GUM_GUM, 1, "X", "gum_gatling", "Jet / Dawn Gatling", 65, 4.0f, 20.0f, "gatling_barrage", "elastic_fist", "gatling"),
            new AbilityDef(FruitType.GUM_GUM, 2, "C", "gum_rocket", "Gum-Gum Rocket", 55, 8.0f, 16.0f, "rocket_launch", "shockwave_ring", "dash_wind"),
            new AbilityDef(FruitType.GUM_GUM, 3, "V", "gum_bajrang", "King Kong / Bajrang Gun", 180, 26.0f, 45.0f, "gigant_slam", "elastic_fist", "nika_slam"),
            new AbilityDef(FruitType.GUM_GUM, 4, "R", "gum_drums", "Drums of Liberation", 120, 7.0f, 24.0f, "transform_roar", "shockwave_ring", "drums_haki"),

            new AbilityDef(FruitType.DRAGON, 0, "Z", "dragon_bolo", "Bolo Breath", 70, 14.0f, 22.0f, "bolo_breath_channel", "dragon_beam", "fire_beam"),
            new AbilityDef(FruitType.DRAGON, 1, "X", "dragon_kaifu", "Kaifu Wind Blades", 45, 9.0f, 15.0f, "kaifu_slash", "wind_crescent", "wind_slash"),
            new AbilityDef(FruitType.DRAGON, 2, "C", "dragon_twister", "Tatsumaki Twister", 90, 11.0f, 25.0f, "twister_spin", "wind_crescent", "cyclone"),
            new AbilityDef(FruitType.DRAGON, 3, "V", "dragon_flaming", "Flaming Drum Dragon", 200, 28.0f, 48.0f, "bolo_breath_channel", "dragon_beam", "magma_surge"),
            new AbilityDef(FruitType.DRAGON, 4, "R", "dragon_raimei", "Raimei Hakke", 110, 20.0f, 30.0f, "raimei_hakke_swing", "shockwave_ring", "thunder_bagua"),

            new AbilityDef(FruitType.MAGNET, 0, "Z", "magnet_repel", "Repel / Attract Pulse", 40, 8.0f, 14.0f, "magnet_repel", "shockwave_ring", "mag_pulse"),
            new AbilityDef(FruitType.MAGNET, 1, "X", "magnet_gibson", "Punk Gibson", 60, 15.0f, 20.0f, "pistol_punch", "scrap_gauntlet", "scrap_smash"),
            new AbilityDef(FruitType.MAGNET, 2, "C", "magnet_vise", "Punk Vise", 95, 16.0f, 26.0f, "magnet_attract", "scrap_gauntlet", "twin_crush"),
            new AbilityDef(FruitType.MAGNET, 3, "V", "magnet_railgun", "Damned Punk Railgun", 210, 32.0f, 52.0f, "railgun_aim", "railgun_cannon", "railgun_beam"),
            new AbilityDef(FruitType.MAGNET, 4, "R", "magnet_assign", "Assign (Awakening)", 130, 12.0f, 28.0f, "magnet_attract", "shockwave_ring", "mag_assign"),

            new AbilityDef(FruitType.PHOENIX, 0, "Z", "phoenix_bluebird", "Bluebird Dive", 45, 12.0f, 14.0f, "phoenix_dive", "phoenix_shield", "bluebird"),
            new AbilityDef(FruitType.PHOENIX, 1, "X", "phoenix_brand", "Phoenix Brand", 55, 10.0f, 18.0f, "phoenix_brand_sweep", "wind_crescent", "blue_fire_arc"),
            new AbilityDef(FruitType.PHOENIX, 2, "C", "phoenix_cyclone", "Resurrection Cyclone", 100, 6.0f, 22.0f, "twister_spin", "shockwave_ring", "heal_dome"),
            new AbilityDef(FruitType.PHOENIX, 3, "V", "phoenix_meteor", "Undying Blue Meteor", 195, 25.0f, 44.0f, "phoenix_dive", "phoenix_shield", "phoenix_nova"),
            new AbilityDef(FruitType.PHOENIX, 4, "R", "phoenix_shield", "Fujizami Guard", 90, 5.0f, 18.0f, "shield_cast", "phoenix_shield", "flame_guard")
    };

    public static AbilityDef get(FruitType fruit, int slot) {
        for (AbilityDef def : ALL) {
            if (def.fruit == fruit && def.slot == slot) return def;
        }
        return null;
    }

    public static AbilityDef[] forFruit(FruitType fruit) {
        int count = 0;
        for (AbilityDef def : ALL) if (def.fruit == fruit) count++;
        AbilityDef[] res = new AbilityDef[count];
        int idx = 0;
        for (AbilityDef def : ALL) if (def.fruit == fruit) res[idx++] = def;
        return res;
    }
}
