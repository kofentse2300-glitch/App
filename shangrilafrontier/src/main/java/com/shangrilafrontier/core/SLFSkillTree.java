package com.shangrilafrontier.core;

import java.util.List;

public final class SLFSkillTree {
    public enum Branch {
        VORPAL_BLADE("Vorpal Blade Mastery", 0xFF5CE1FF),
        PHANTOM_AGILITY("Phantom Agility", 0xFF7EFFB2),
        COLOSSUS_HUNTER("Colossus Hunter", 0xFFFFC95C);

        public final String title;
        public final int accentColor;

        Branch(String title, int accentColor) {
            this.title = title;
            this.accentColor = accentColor;
        }
    }

    public record SkillNode(String id, String name, String desc, Branch branch, int tier, int cost, String requires) {}

    public static final List<SkillNode> NODES = List.of(
        new SkillNode("crit_surge", "Vorpal Edge", "+22% critical damage vs higher-HP foes", Branch.VORPAL_BLADE, 0, 1, ""),
        new SkillNode("crescent_combo", "Crescent Combo", "Combos build +35% faster Togetsu Fusion", Branch.VORPAL_BLADE, 1, 2, "crit_surge"),
        new SkillNode("twin_moon_res", "Twin Moon Resonance", "Crescent Vorpal releases wider dual-moon wave", Branch.VORPAL_BLADE, 2, 3, "crescent_combo"),

        new SkillNode("swift_step", "Rabituza Stride", "+15% movement speed & smoother sprint", Branch.PHANTOM_AGILITY, 0, 1, ""),
        new SkillNode("shadow_dash", "Shadow Step", "R-skill dashes forward with brief invulnerability", Branch.PHANTOM_AGILITY, 1, 2, "swift_step"),
        new SkillNode("air_parry", "Sky Parry", "Reduces incoming boss damage by 25% when airborne", Branch.PHANTOM_AGILITY, 2, 3, "shadow_dash"),

        new SkillNode("vorpal_soul", "Vorpal Soul", "+6 Max Health and faster stamina recovery", Branch.COLOSSUS_HUNTER, 0, 1, ""),
        new SkillNode("giant_slayer", "Giant Slayer", "+30% damage against Seven Colossi bosses", Branch.COLOSSUS_HUNTER, 1, 2, "vorpal_soul"),
        new SkillNode("clearsky_guard", "Clear Sky Guard", "Suppresses Lycagon Mark penalty & resists lightning", Branch.COLOSSUS_HUNTER, 2, 3, "giant_slayer")
    );

    public static SkillNode byId(String id) {
        for (SkillNode n : NODES) {
            if (n.id.equals(id)) return n;
        }
        return null;
    }

    public static int xpForNextLevel(int level) {
        return 60 + Math.max(0, level - 1) * 45;
    }

    private SLFSkillTree() {}
}
