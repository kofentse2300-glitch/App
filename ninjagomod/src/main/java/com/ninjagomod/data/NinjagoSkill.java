package com.ninjagomod.data;

import javax.annotation.Nullable;

public enum NinjagoSkill {
    SPINJITZU_MASTERY("spinjitzu_mastery", "Spinjitzu Mastery", 1, null,
            "+40% tornado duration, deflects arrows & wider pull vortex."),
    ELEMENTAL_SURGE("elemental_surge", "Elemental Surge", 1, SPINJITZU_MASTERY,
            "+35% R/Z/G ability damage and -20% all cooldowns."),
    AIRJITZU_STEP("airjitzu_step", "Airjitzu Step", 2, SPINJITZU_MASTERY,
            "[Z] grants upward Airjitzu flight burst and 4s fall immunity."),
    FOUR_ARM_TECHNIQUE("four_arm_technique", "Four-Arm Technique", 2, ELEMENTAL_SURGE,
            "Grow two extra arms to hold all 4 Golden Weapons & unleash Quad-Barrage!"),
    WEAPON_FUSION("weapon_fusion", "Golden Weapon Fusion", 2, FOUR_ARM_TECHNIQUE,
            "Merge the 4 Golden Weapons into the Golden Mega-Weapon in your Tome."),
    NINJUTSU_MASTER("ninjutsu_master", "Ninjutsu Master Awakening", 3, WEAPON_FUSION,
            "Unlock all 4 elements + Golden Power: Ultimate Spinjitzu Convergence!");

    private final String id;
    private final String displayName;
    private final int cost;
    @Nullable
    private final NinjagoSkill parent;
    private final String description;

    NinjagoSkill(String id, String displayName, int cost, @Nullable NinjagoSkill parent, String description) {
        this.id = id;
        this.displayName = displayName;
        this.cost = cost;
        this.parent = parent;
        this.description = description;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getCost() {
        return cost;
    }

    @Nullable
    public NinjagoSkill getParent() {
        return parent;
    }

    public String getDescription() {
        return description;
    }

    public static NinjagoSkill byId(String id) {
        for (NinjagoSkill s : values()) {
            if (s.id.equalsIgnoreCase(id)) return s;
        }
        return null;
    }
}
