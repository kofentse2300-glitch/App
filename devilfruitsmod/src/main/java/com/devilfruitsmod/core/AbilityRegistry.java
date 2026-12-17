package com.devilfruitsmod.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Complete registry of all 32 Gum-Gum / Nika abilities across all 6 forms.
 * Every single cooldown is strictly within 4..16 ticks (0.20s..0.80s).
 */
public final class AbilityRegistry {
    public static final int MIN_COOLDOWN_TICKS = 4;  // 0.20s
    public static final int MAX_COOLDOWN_TICKS = 16; // 0.80s

    private static final Map<String, AbilityDef> BY_ID = new LinkedHashMap<>();
    private static final Map<GearForm, List<AbilityDef>> BY_FORM = new EnumMap<>(GearForm.class);

    static {
        for (GearForm f : GearForm.values()) {
            BY_FORM.put(f, new ArrayList<>());
        }

        // --- NO GEAR (BASE) ---
        reg("pistol", "Gum-Gum Pistol", GearForm.BASE, AbilitySlot.R, false, 6, 8.0f, 14.0, 1.5, 0.0f, "ability_pistol", CameraStyle.NONE, "R");
        reg("bazooka", "Gum-Gum Bazooka", GearForm.BASE, AbilitySlot.G, false, 9, 10.5f, 11.0, 2.4, 0.0f, "ability_bazooka", CameraStyle.NONE, "G");
        reg("gatling", "Gum-Gum Gatling", GearForm.BASE, AbilitySlot.Z, false, 10, 14.0f, 10.0, 3.0, 0.0f, "ability_gatling", CameraStyle.NONE, "Z");
        reg("rifle", "Gum-Gum Rifle", GearForm.BASE, AbilitySlot.C, false, 9, 11.5f, 13.0, 1.7, 1.5f, "ability_rifle", CameraStyle.NONE, "C");
        reg("rocket", "Gum-Gum Rocket", GearForm.BASE, AbilitySlot.X, false, 11, 7.5f, 28.0, 2.2, 0.0f, "ability_rocket", CameraStyle.NONE, "X");

        // --- GEAR 2 ---
        reg("jet_pistol", "Jet Pistol", GearForm.GEAR_2, AbilitySlot.R, false, 4, 11.0f, 17.0, 1.7, 0.0f, "ability_jet_pistol", CameraStyle.NONE, "R");
        reg("jet_bazooka", "Jet Bazooka", GearForm.GEAR_2, AbilitySlot.G, false, 7, 14.5f, 14.0, 2.8, 0.0f, "ability_jet_bazooka", CameraStyle.NONE, "G");
        reg("jet_gatling", "Jet Gatling", GearForm.GEAR_2, AbilitySlot.Z, false, 8, 19.0f, 12.5, 3.4, 0.0f, "ability_jet_gatling", CameraStyle.NONE, "Z");
        reg("jet_rocket", "Jet Rocket", GearForm.GEAR_2, AbilitySlot.C, false, 9, 10.5f, 34.0, 2.6, 0.0f, "ability_jet_rocket", CameraStyle.NONE, "C");
        reg("red_hawk", "Red Hawk", GearForm.GEAR_2, AbilitySlot.X, false, 15, 22.0f, 16.0, 3.4, 3.2f, "ability_red_hawk", CameraStyle.RED_HAWK, "X");

        // --- GEAR 3 ---
        reg("elephant_gun", "Elephant Gun", GearForm.GEAR_3, AbilitySlot.R, false, 10, 20.0f, 16.0, 3.6, 2.9f, "ability_elephant_gun", CameraStyle.NONE, "R");
        reg("elephant_gatling", "Elephant Gatling", GearForm.GEAR_3, AbilitySlot.G, false, 13, 28.0f, 14.0, 4.8, 2.0f, "ability_elephant_gatling", CameraStyle.NONE, "G");
        reg("giant_axe", "Giant Battle Axe", GearForm.GEAR_3, AbilitySlot.Z, false, 12, 24.0f, 10.0, 5.2, 4.2f, "ability_giant_axe", CameraStyle.GIANT_AXE, "Z");
        reg("grizzly_magnum", "Grizzly Magnum", GearForm.GEAR_3, AbilitySlot.C, false, 14, 26.0f, 18.0, 4.8, 4.0f, "ability_grizzly_magnum", CameraStyle.GRIZZLY_MAGNUM, "C");
        reg("red_roc", "Red Roc", GearForm.GEAR_3, AbilitySlot.X, false, 16, 32.0f, 16.0, 5.4, 5.0f, "ability_red_roc", CameraStyle.RED_ROC, "X");

        // --- GEAR 4: BOUNCE-MAN ---
        reg("kong_gun", "Kong Gun", GearForm.GEAR_4_BOUNCE, AbilitySlot.R, false, 9, 24.0f, 20.0, 3.6, 2.7f, "ability_kong_gun", CameraStyle.NONE, "R");
        reg("kong_gatling", "Kong Gatling", GearForm.GEAR_4_BOUNCE, AbilitySlot.G, false, 12, 32.0f, 16.0, 4.8, 1.9f, "ability_kong_gatling", CameraStyle.NONE, "G");
        reg("leo_bazooka", "Leo Bazooka", GearForm.GEAR_4_BOUNCE, AbilitySlot.Z, false, 11, 27.0f, 18.0, 4.4, 3.0f, "ability_leo_bazooka", CameraStyle.GRIZZLY_MAGNUM, "Z");
        reg("culverin", "Culverin", GearForm.GEAR_4_BOUNCE, AbilitySlot.C, false, 9, 22.0f, 26.0, 2.8, 0.0f, "ability_culverin", CameraStyle.NONE, "C");
        reg("rhino_schneider", "Rhino Schneider", GearForm.GEAR_4_BOUNCE, AbilitySlot.X, false, 11, 24.0f, 18.0, 3.4, 2.1f, "ability_rhino_schneider", CameraStyle.RHINO_SCHNEIDER, "X");
        reg("king_kong_gun", "King Kong Gun", GearForm.GEAR_4_BOUNCE, AbilitySlot.V, false, 16, 44.0f, 22.0, 7.5, 7.2f, "ability_king_kong_gun", CameraStyle.KING_KONG_GUN, "V / ⇧R");

        // --- GEAR 4: SNAKE-MAN ---
        reg("jet_kong_gun", "Jet Kong Gun", GearForm.GEAR_4_SNAKE, AbilitySlot.R, false, 5, 20.0f, 22.0, 3.0, 2.0f, "ability_jet_kong_gun", CameraStyle.NONE, "R");
        reg("jet_culverin", "Jet Culverin", GearForm.GEAR_4_SNAKE, AbilitySlot.G, false, 6, 23.0f, 32.0, 3.0, 0.0f, "ability_jet_culverin", CameraStyle.NONE, "G");
        reg("jet_leo_bazooka", "Jet Leo Bazooka", GearForm.GEAR_4_SNAKE, AbilitySlot.Z, false, 9, 28.0f, 18.0, 4.2, 2.8f, "ability_jet_leo_bazooka", CameraStyle.GRIZZLY_MAGNUM, "Z");
        reg("jet_organ", "Jet Organ", GearForm.GEAR_4_SNAKE, AbilitySlot.C, false, 10, 34.0f, 24.0, 5.5, 0.0f, "ability_jet_organ", CameraStyle.NONE, "C");
        reg("jet_king_kong_gun", "Jet King Kong Gun", GearForm.GEAR_4_SNAKE, AbilitySlot.X, false, 15, 42.0f, 26.0, 7.0, 6.8f, "ability_jet_king_kong_gun", CameraStyle.JET_KING_KONG_GUN, "X");

        // --- GEAR 5: SUN GOD NIKA ---
        reg("dawn_whip", "Dawn Whip", GearForm.GEAR_5, AbilitySlot.R, false, 7, 26.0f, 9.5, 9.0, 0.0f, "ability_dawn_whip", CameraStyle.NONE, "R");
        reg("dawn_rocket", "Dawn Rocket", GearForm.GEAR_5, AbilitySlot.G, false, 9, 30.0f, 30.0, 4.0, 2.4f, "ability_dawn_rocket", CameraStyle.RHINO_SCHNEIDER, "G");
        reg("star_gun", "Star Gun", GearForm.GEAR_5, AbilitySlot.Z, false, 12, 36.0f, 16.0, 4.6, 2.2f, "ability_star_gun", CameraStyle.STAR_GUN, "Z");
        reg("gigant", "Gigant", GearForm.GEAR_5, AbilitySlot.C, false, 13, 0.0f, 0.0, 4.0, 0.0f, "ability_gigant", CameraStyle.GIGANT, "C");
        reg("lightning_grab", "Lightning Grab", GearForm.GEAR_5, AbilitySlot.X, false, 14, 38.0f, 36.0, 6.0, 4.6f, "ability_lightning_grab", CameraStyle.LIGHTNING_GRAB, "X");
        reg("bajrang_gun", "Bajrang Gun", GearForm.GEAR_5, AbilitySlot.V, false, 16, 68.0f, 28.0, 11.5, 9.5f, "ability_bajrang_gun", CameraStyle.BAJRANG_GUN, "V / ⇧X");
    }

    private static void reg(String id, String name, GearForm form, AbilitySlot slot, boolean shift,
                            int cdTicks, float dmg, double range, double radius, float terrainRadius,
                            String anim, CameraStyle cam, String keyLabel) {
        if (cdTicks < MIN_COOLDOWN_TICKS || cdTicks > MAX_COOLDOWN_TICKS) {
            throw new IllegalArgumentException("Cooldown out of 0.2-0.8s range for " + id + ": " + cdTicks);
        }
        AbilityDef def = new AbilityDef(id, name, form, slot, shift, cdTicks, dmg, range, radius, terrainRadius, anim, cam, keyLabel);
        BY_ID.put(id, def);
        BY_FORM.get(form).add(def);
    }

    public static AbilityDef get(String id) {
        return BY_ID.get(id);
    }

    public static List<AbilityDef> all() {
        return Collections.unmodifiableList(new ArrayList<>(BY_ID.values()));
    }

    public static List<AbilityDef> forForm(GearForm form) {
        return Collections.unmodifiableList(BY_FORM.getOrDefault(form, List.of()));
    }

    /**
     * Resolves an input slot (with optional Shift modifier) to the active AbilityDef.
     * Supports Shift+R -> King Kong Gun in Bounce-Man, Shift+X -> Bajrang Gun in Gear 5,
     * and Shift+R -> Jet King Kong Gun in Snake-Man for effortless muscle memory.
     */
    public static AbilityDef resolve(GearForm form, AbilitySlot slot, boolean sneaking) {
        if (form == GearForm.GEAR_4_BOUNCE && sneaking && slot == AbilitySlot.R) {
            return BY_ID.get("king_kong_gun");
        }
        if (form == GearForm.GEAR_4_SNAKE && sneaking && slot == AbilitySlot.R) {
            return BY_ID.get("jet_king_kong_gun");
        }
        if (form == GearForm.GEAR_5 && sneaking && slot == AbilitySlot.X) {
            return BY_ID.get("bajrang_gun");
        }
        for (AbilityDef def : forForm(form)) {
            if (def.slot() == slot) {
                return def;
            }
        }
        return null;
    }

    private AbilityRegistry() {}
}
