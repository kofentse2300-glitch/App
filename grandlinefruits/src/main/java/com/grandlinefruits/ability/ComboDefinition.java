package com.grandlinefruits.ability;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class ComboDefinition {
    public static final long COMBO_COOLDOWN_MS = 300L; // 0.3 seconds exact combo cooldown
    public static final int STEPS_PER_FORM = 4;

    private static final Map<GearForm, List<ComboDefinition>> COMBOS_BY_FORM = new EnumMap<>(GearForm.class);
    private static final List<ComboDefinition> ALL = new ArrayList<>();

    static {
        // No Gear (4 unique hits)
        add(GearForm.NO_GEAR, 0, "base_1", "Snap Jab", "combo_base_1", 5.0f, 0.5f, 0.25f, false, false, false, AttackStyle.PISTOL);
        add(GearForm.NO_GEAR, 1, "base_2", "Left Stretch Hook", "combo_base_2", 5.5f, 0.7f, 0.30f, false, false, false, AttackStyle.RIFLE);
        add(GearForm.NO_GEAR, 2, "base_3", "Gomu Whip Kick", "combo_base_3", 6.5f, 1.1f, 0.35f, false, false, false, AttackStyle.WHIP);
        add(GearForm.NO_GEAR, 3, "base_4", "Rubber Uppercut", "combo_base_4", 8.0f, 1.6f, 0.45f, false, false, false, AttackStyle.BAZOOKA);

        // Gear 2 (4 unique hits)
        add(GearForm.GEAR_2, 0, "g2_1", "Jet Jab", "combo_g2_1", 7.0f, 0.6f, 0.55f, false, false, false, AttackStyle.PISTOL);
        add(GearForm.GEAR_2, 1, "g2_2", "Mach Cross", "combo_g2_2", 7.8f, 0.8f, 0.60f, false, false, false, AttackStyle.RIFLE);
        add(GearForm.GEAR_2, 2, "g2_3", "Jet Stamp Kick", "combo_g2_3", 9.0f, 1.3f, 0.65f, false, false, false, AttackStyle.WHIP);
        add(GearForm.GEAR_2, 3, "g2_4", "Blazing Spin Hook", "combo_g2_4", 11.0f, 1.9f, 0.75f, true, true, false, AttackStyle.RIFLE);

        // Gear 3 (4 unique hits)
        add(GearForm.GEAR_3, 0, "g3_1", "Giant Knuckle", "combo_g3_1", 10.0f, 1.4f, 0.25f, true, false, false, AttackStyle.PISTOL);
        add(GearForm.GEAR_3, 1, "g3_2", "Titan Backhand", "combo_g3_2", 11.5f, 1.8f, 0.30f, true, false, false, AttackStyle.WHIP);
        add(GearForm.GEAR_3, 2, "g3_3", "Colossal Heel", "combo_g3_3", 13.0f, 2.2f, 0.35f, true, false, false, AttackStyle.OVERHEAD_SLAM);
        add(GearForm.GEAR_3, 3, "g3_4", "Dual Giant Slam", "combo_g3_4", 15.5f, 2.8f, 0.40f, true, false, false, AttackStyle.BAZOOKA);

        // Gear 4 Bounce-Man (4 unique hits)
        add(GearForm.GEAR_4_BOUNCE, 0, "g4b_1", "Spring Piston", "combo_g4b_1", 11.5f, 1.5f, 0.50f, true, false, false, AttackStyle.PISTOL);
        add(GearForm.GEAR_4_BOUNCE, 1, "g4b_2", "Armament Hook", "combo_g4b_2", 12.5f, 1.8f, 0.55f, true, false, false, AttackStyle.CULVERIN);
        add(GearForm.GEAR_4_BOUNCE, 2, "g4b_3", "Bound Knee", "combo_g4b_3", 14.0f, 2.2f, 0.65f, true, false, false, AttackStyle.ROCKET);
        add(GearForm.GEAR_4_BOUNCE, 3, "g4b_4", "Cannonball Slam", "combo_g4b_4", 17.0f, 3.2f, 0.70f, true, false, false, AttackStyle.BAZOOKA);

        // Gear 4 Snake-Man (4 unique hits)
        add(GearForm.GEAR_4_SNAKE, 0, "g4s_1", "Fang Jab", "combo_g4s_1", 10.5f, 1.0f, 0.65f, true, false, false, AttackStyle.PISTOL);
        add(GearForm.GEAR_4_SNAKE, 1, "g4s_2", "Viper Whip", "combo_g4s_2", 11.5f, 1.2f, 0.70f, true, false, false, AttackStyle.CULVERIN);
        add(GearForm.GEAR_4_SNAKE, 2, "g4s_3", "Python Barrage", "combo_g4s_3", 13.0f, 1.6f, 0.75f, true, false, false, AttackStyle.GATLING);
        add(GearForm.GEAR_4_SNAKE, 3, "g4s_4", "Coiled Fang Strike", "combo_g4s_4", 16.0f, 2.5f, 0.85f, true, false, false, AttackStyle.CULVERIN);

        // Gear 5 Nika (4 unique hits)
        add(GearForm.GEAR_5, 0, "g5_1", "Toon Slap", "combo_g5_1", 14.0f, 1.8f, 0.55f, false, false, true, AttackStyle.WHIP);
        add(GearForm.GEAR_5, 1, "g5_2", "Rubber Mallet Fist", "combo_g5_2", 15.5f, 2.2f, 0.60f, false, false, true, AttackStyle.PISTOL);
        add(GearForm.GEAR_5, 2, "g5_3", "Dawn Cartwheel", "combo_g5_3", 17.5f, 2.6f, 0.70f, false, false, true, AttackStyle.WHIP);
        add(GearForm.GEAR_5, 3, "g5_4", "Sun-God Haymaker", "combo_g5_4", 22.0f, 3.6f, 0.80f, true, false, true, AttackStyle.STAR_GUN);
    }

    private final GearForm form;
    private final int step;
    private final String id;
    private final String displayName;
    private final String animName;
    private final float damage;
    private final float knockback;
    private final float lungeSpeed;
    private final boolean haki;
    private final boolean flame;
    private final boolean nika;
    private final AttackStyle style;

    private ComboDefinition(GearForm form, int step, String id, String displayName, String animName,
                            float damage, float knockback, float lungeSpeed,
                            boolean haki, boolean flame, boolean nika, AttackStyle style) {
        this.form = form;
        this.step = step;
        this.id = id;
        this.displayName = displayName;
        this.animName = animName;
        this.damage = damage;
        this.knockback = knockback;
        this.lungeSpeed = lungeSpeed;
        this.haki = haki;
        this.flame = flame;
        this.nika = nika;
        this.style = style;
    }

    private static void add(GearForm form, int step, String id, String displayName, String animName,
                            float damage, float knockback, float lungeSpeed,
                            boolean haki, boolean flame, boolean nika, AttackStyle style) {
        ComboDefinition def = new ComboDefinition(form, step, id, displayName, animName,
                damage, knockback, lungeSpeed, haki, flame, nika, style);
        COMBOS_BY_FORM.computeIfAbsent(form, k -> new ArrayList<>()).add(def);
        ALL.add(def);
    }

    public static ComboDefinition getStep(GearForm form, int step) {
        List<ComboDefinition> list = COMBOS_BY_FORM.get(form);
        return list.get(Math.floorMod(step, list.size()));
    }

    public static ComboDefinition byId(String id) {
        for (ComboDefinition d : ALL) {
            if (d.id.equals(id)) return d;
        }
        return null;
    }

    public static List<ComboDefinition> all() {
        return Collections.unmodifiableList(ALL);
    }

    public GearForm getForm() { return form; }
    public int getStep() { return step; }
    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public String getAnimName() { return animName; }
    public float getDamage() { return damage; }
    public float getKnockback() { return knockback; }
    public float getLungeSpeed() { return lungeSpeed; }
    public boolean hasHaki() { return haki; }
    public boolean hasFlame() { return flame; }
    public boolean isNika() { return nika; }
    public AttackStyle getStyle() { return style; }
}
