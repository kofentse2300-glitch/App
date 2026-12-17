package com.devilfruitsmod.core;

public enum VfxType {
    STRETCH_FIST,          // Single smooth tapered curved rubber/Haki arm + sculpted rounded fist attached to player
    TWIN_PALM,             // Dual smooth stretched arms + sculpted open palms (Bazooka / Grizzly / Leo)
    GATLING_BARRAGE,       // Rapid overlapping translucent tapered fists + sonic snap cones
    RIFLE_SPIRAL,          // Corkscrew helical rubber arm + rotating piercing spiral shock cone
    ROCKET_TETHER,         // Twin taut elastic slingshot arms from shoulders to anchor point
    JET_STREAK,            // Razor-fast rose-white supersonic tapered Mach streak + rings
    RED_HAWK_FLAME,        // Obsidian Haki fist wreathed in clean swirling golden-crimson fire ribbons + fire ring
    GIANT_FIST_SLAM,       // Colossal sculpted Haki/Nika fist + flared forearm + shockwave rings (Elephant/Red Roc/KKG/Bajrang)
    GIANT_AXE_LEG,         // Colossal descending smooth sculpted rubber/Haki leg & foot + vertical arc ribbon
    CULVERIN_PYTHON,       // Multi-bend sharp-angled smooth homing rubber arm with circular air-kick bounce rings at each bend
    RHINO_DROPKICK,        // Twin giant spring-coiled Haki legs & feet charging forward + Mach cones
    JET_ORGAN_FAN,         // Iconic shimmering fan of 8 smooth curving Haki afterimage arms + rapid fists
    DAWN_WHIP_ARC,         // 360-deg sweeping elongated ivory-white rubber leg & clean curved comic ribbon
    DAWN_ROCKET_COMET,     // White elastic slingshot rings + smooth luminous Nika cloud comet cone
    STAR_GUN_BURST,        // Corkscrew white fist impact + crisp multi-pointed 3D golden-white comic stars + black-red lightning
    LIGHTNING_SPEAR,       // Flexible curved rubberized golden 3D lightning bolt held/hurled downward + thunder ring
    BAJRANG_COLOSSUS,      // Monumental island-sized Haki fist + crimson Ryou halo rings + scalloped Nika sky clouds + dark-red lightning
    SHOCK_RING,            // Crisp expanding smooth beveled air/ground shockwave ring
    STEAM_PUFF,            // 3-4 clean sleek rising tapered curved anime steam ribbons (minimal, zero clutter)
    LIGHTNING_STRIKE,      // Crisp single dramatic vertical/diagonal Conqueror or awakening lightning bolt
    COMBO_SLASH_FIST,      // Snappy short smooth attached stretchy combo punch/kick arc
    CLOUD_BURST;           // Clean scalloped ivory-white Nika cloud ring expanding outward (Gear 4/5)

    public static VfxType byOrdinal(int ord) {
        VfxType[] vals = values();
        if (ord < 0 || ord >= vals.length) return SHOCK_RING;
        return vals[ord];
    }
}
