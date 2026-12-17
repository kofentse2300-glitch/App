package com.grandlinefruits.ability;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class DevilFruitAbility {
    public static final long MIN_COOLDOWN_MS = 200L;
    public static final long MAX_COOLDOWN_MS = 800L;

    private static final Map<String, DevilFruitAbility> BY_ID = new LinkedHashMap<>();
    private static final Map<GearForm, List<DevilFruitAbility>> BY_FORM = new EnumMap<>(GearForm.class);

    static {
        for (GearForm f : GearForm.values()) {
            BY_FORM.put(f, new ArrayList<>());
        }
    }

    // --- NO GEAR ---
    public static final DevilFruitAbility GUM_GUM_PISTOL = register(new DevilFruitAbility(
            "gum_gum_pistol", GearForm.NO_GEAR, AbilitySlot.R, "Gum-Gum Pistol",
            350L, 7.5f, 16.0f, 1.4f, 0.0f, 1.2f,
            false, false, false, false, AttackStyle.PISTOL, "anim_pistol", CameraProfile.PUNCH_IN, "rubber_stretch"));

    public static final DevilFruitAbility GUM_GUM_BAZOOKA = register(new DevilFruitAbility(
            "gum_gum_bazooka", GearForm.NO_GEAR, AbilitySlot.G, "Gum-Gum Bazooka",
            600L, 10.0f, 12.0f, 2.5f, 2.0f, 2.8f,
            false, false, false, false, AttackStyle.BAZOOKA, "anim_bazooka", CameraProfile.PUNCH_IN, "rubber_snap"));

    public static final DevilFruitAbility GUM_GUM_GATLING = register(new DevilFruitAbility(
            "gum_gum_gatling", GearForm.NO_GEAR, AbilitySlot.Z, "Gum-Gum Gatling",
            550L, 3.2f, 11.0f, 2.2f, 0.0f, 0.45f,
            false, false, false, false, AttackStyle.GATLING, "anim_gatling", CameraProfile.PUNCH_IN, "rubber_snap"));

    public static final DevilFruitAbility GUM_GUM_RIFLE = register(new DevilFruitAbility(
            "gum_gum_rifle", GearForm.NO_GEAR, AbilitySlot.C, "Gum-Gum Rifle",
            450L, 9.5f, 15.0f, 1.6f, 0.0f, 1.7f,
            false, false, false, false, AttackStyle.RIFLE, "anim_rifle", CameraProfile.PUNCH_IN, "rubber_stretch"));

    public static final DevilFruitAbility GUM_GUM_ROCKET = register(new DevilFruitAbility(
            "gum_gum_rocket", GearForm.NO_GEAR, AbilitySlot.X, "Gum-Gum Rocket",
            500L, 6.5f, 22.0f, 2.0f, 0.0f, 1.5f,
            false, false, false, false, AttackStyle.ROCKET, "anim_rocket", CameraProfile.ROCKET_SPEED, "rubber_stretch"));

    // --- GEAR 2 ---
    public static final DevilFruitAbility JET_PISTOL = register(new DevilFruitAbility(
            "jet_pistol", GearForm.GEAR_2, AbilitySlot.R, "Jet Pistol",
            250L, 11.5f, 20.0f, 1.8f, 0.0f, 1.6f,
            false, false, false, false, AttackStyle.PISTOL, "anim_pistol", CameraProfile.PUNCH_IN, "gear2_steam"));

    public static final DevilFruitAbility JET_BAZOOKA = register(new DevilFruitAbility(
            "jet_bazooka", GearForm.GEAR_2, AbilitySlot.G, "Jet Bazooka",
            450L, 14.5f, 16.0f, 3.0f, 2.6f, 3.4f,
            false, false, false, false, AttackStyle.BAZOOKA, "anim_bazooka", CameraProfile.COLOSSAL_IMPACT, "gear2_steam"));

    public static final DevilFruitAbility JET_GATLING = register(new DevilFruitAbility(
            "jet_gatling", GearForm.GEAR_2, AbilitySlot.Z, "Jet Gatling",
            400L, 4.4f, 13.5f, 2.6f, 0.0f, 0.55f,
            false, false, false, false, AttackStyle.GATLING, "anim_gatling", CameraProfile.PUNCH_IN, "rubber_snap"));

    public static final DevilFruitAbility JET_ROCKET = register(new DevilFruitAbility(
            "jet_rocket", GearForm.GEAR_2, AbilitySlot.C, "Jet Rocket",
            350L, 9.5f, 28.0f, 2.4f, 0.0f, 2.0f,
            false, false, false, false, AttackStyle.ROCKET, "anim_rocket", CameraProfile.ROCKET_SPEED, "gear2_steam"));

    public static final DevilFruitAbility RED_HAWK = register(new DevilFruitAbility(
            "red_hawk", GearForm.GEAR_2, AbilitySlot.X, "Red Hawk",
            750L, 19.0f, 18.0f, 3.4f, 3.2f, 3.0f,
            true, true, false, false, AttackStyle.RIFLE, "anim_red_hawk", CameraProfile.COLOSSAL_IMPACT, "haki_clash"));

    // --- GEAR 3 ---
    public static final DevilFruitAbility ELEPHANT_GUN = register(new DevilFruitAbility(
            "elephant_gun", GearForm.GEAR_3, AbilitySlot.R, "Elephant Gun",
            550L, 18.5f, 18.0f, 3.8f, 3.5f, 3.2f,
            true, false, false, false, AttackStyle.PISTOL, "anim_elephant_gun", CameraProfile.COLOSSAL_IMPACT, "heavy_impact"));

    public static final DevilFruitAbility ELEPHANT_GATLING = register(new DevilFruitAbility(
            "elephant_gatling", GearForm.GEAR_3, AbilitySlot.G, "Elephant Gatling",
            700L, 7.2f, 16.0f, 4.0f, 2.2f, 1.4f,
            true, false, false, false, AttackStyle.GATLING, "anim_gatling", CameraProfile.COLOSSAL_IMPACT, "heavy_impact"));

    public static final DevilFruitAbility GIANT_BATTLE_AXE = register(new DevilFruitAbility(
            "giant_battle_axe", GearForm.GEAR_3, AbilitySlot.Z, "Giant Battle Axe",
            650L, 21.0f, 14.0f, 4.4f, 4.2f, 2.5f,
            true, false, false, false, AttackStyle.OVERHEAD_SLAM, "anim_battle_axe", CameraProfile.OVERHEAD_AXE, "heavy_impact"));

    public static final DevilFruitAbility GRIZZLY_MAGNUM = register(new DevilFruitAbility(
            "grizzly_magnum", GearForm.GEAR_3, AbilitySlot.C, "Grizzly Magnum",
            750L, 23.0f, 16.0f, 4.6f, 4.0f, 4.4f,
            true, false, false, false, AttackStyle.BAZOOKA, "anim_grizzly_magnum", CameraProfile.COLOSSAL_IMPACT, "heavy_impact"));

    public static final DevilFruitAbility RED_ROC = register(new DevilFruitAbility(
            "red_roc", GearForm.GEAR_3, AbilitySlot.X, "Red Roc",
            800L, 27.0f, 18.0f, 5.0f, 4.8f, 4.0f,
            true, true, false, false, AttackStyle.OVERHEAD_SLAM, "anim_red_roc", CameraProfile.COLOSSAL_IMPACT, "heavy_impact"));

    // --- GEAR 4 BOUNCE-MAN ---
    public static final DevilFruitAbility KONG_GUN = register(new DevilFruitAbility(
            "kong_gun", GearForm.GEAR_4_BOUNCE, AbilitySlot.R, "Kong Gun",
            500L, 22.0f, 22.0f, 3.6f, 3.4f, 4.2f,
            true, false, false, false, AttackStyle.PISTOL, "anim_kong_gun", CameraProfile.COLOSSAL_IMPACT, "gear4_bounce"));

    public static final DevilFruitAbility KING_KONG_GUN = register(new DevilFruitAbility(
            "king_kong_gun", GearForm.GEAR_4_BOUNCE, AbilitySlot.SHIFT_R, "King Kong Gun",
            800L, 34.0f, 24.0f, 6.2f, 6.0f, 5.4f,
            true, false, true, false, AttackStyle.BAJRANG, "anim_king_kong_gun", CameraProfile.BAJRANG_SKY, "heavy_impact"));

    public static final DevilFruitAbility KONG_GATLING = register(new DevilFruitAbility(
            "kong_gatling", GearForm.GEAR_4_BOUNCE, AbilitySlot.G, "Kong Gatling",
            650L, 8.0f, 18.0f, 3.8f, 2.0f, 1.8f,
            true, false, false, false, AttackStyle.GATLING, "anim_gatling", CameraProfile.COLOSSAL_IMPACT, "gear4_bounce"));

    public static final DevilFruitAbility LEO_BAZOOKA = register(new DevilFruitAbility(
            "leo_bazooka", GearForm.GEAR_4_BOUNCE, AbilitySlot.Z, "Leo Bazooka",
            700L, 25.0f, 20.0f, 4.2f, 3.8f, 5.0f,
            true, false, false, false, AttackStyle.BAZOOKA, "anim_grizzly_magnum", CameraProfile.COLOSSAL_IMPACT, "haki_clash"));

    public static final DevilFruitAbility CULVERIN = register(new DevilFruitAbility(
            "culverin", GearForm.GEAR_4_BOUNCE, AbilitySlot.C, "Culverin",
            450L, 18.5f, 26.0f, 2.8f, 0.0f, 2.6f,
            true, false, false, false, AttackStyle.CULVERIN, "anim_culverin", CameraProfile.CULVERIN_WHIP, "rubber_stretch"));

    public static final DevilFruitAbility RHINO_SCHNEIDER = register(new DevilFruitAbility(
            "rhino_schneider", GearForm.GEAR_4_BOUNCE, AbilitySlot.X, "Rhino Schneider",
            600L, 21.5f, 22.0f, 3.6f, 3.0f, 4.5f,
            true, false, false, false, AttackStyle.ROCKET, "anim_rhino_schneider", CameraProfile.ROCKET_SPEED, "gear4_bounce"));

    // --- GEAR 4 SNAKE-MAN ---
    public static final DevilFruitAbility JET_KONG_GUN = register(new DevilFruitAbility(
            "jet_kong_gun", GearForm.GEAR_4_SNAKE, AbilitySlot.R, "Jet Kong Gun",
            400L, 20.5f, 24.0f, 3.2f, 2.8f, 3.4f,
            true, false, false, false, AttackStyle.PISTOL, "anim_kong_gun", CameraProfile.PUNCH_IN, "haki_clash"));

    public static final DevilFruitAbility SNAKE_KING_KONG_GUN = register(new DevilFruitAbility(
            "snake_king_kong_gun", GearForm.GEAR_4_SNAKE, AbilitySlot.SHIFT_R, "King Kong Gun",
            800L, 32.0f, 24.0f, 5.8f, 5.4f, 5.0f,
            true, false, true, false, AttackStyle.BAJRANG, "anim_king_kong_gun", CameraProfile.BAJRANG_SKY, "heavy_impact"));

    public static final DevilFruitAbility JET_CULVERIN = register(new DevilFruitAbility(
            "jet_culverin", GearForm.GEAR_4_SNAKE, AbilitySlot.G, "Jet Culverin",
            350L, 17.0f, 32.0f, 2.6f, 0.0f, 2.2f,
            true, false, false, false, AttackStyle.CULVERIN, "anim_culverin", CameraProfile.CULVERIN_WHIP, "rubber_snap"));

    public static final DevilFruitAbility JET_LEO_BAZOOKA = register(new DevilFruitAbility(
            "jet_leo_bazooka", GearForm.GEAR_4_SNAKE, AbilitySlot.Z, "Jet Leo Bazooka",
            550L, 23.0f, 22.0f, 3.8f, 3.4f, 4.6f,
            true, false, false, false, AttackStyle.BAZOOKA, "anim_bazooka", CameraProfile.COLOSSAL_IMPACT, "haki_clash"));

    public static final DevilFruitAbility JET_ORGAN = register(new DevilFruitAbility(
            "jet_organ", GearForm.GEAR_4_SNAKE, AbilitySlot.C, "Jet Organ",
            500L, 7.6f, 18.0f, 4.2f, 0.0f, 1.3f,
            true, false, false, false, AttackStyle.GATLING, "anim_jet_organ", CameraProfile.CULVERIN_WHIP, "rubber_snap"));

    public static final DevilFruitAbility KING_COBRA = register(new DevilFruitAbility(
            "king_cobra", GearForm.GEAR_4_SNAKE, AbilitySlot.X, "King Cobra",
            750L, 28.0f, 28.0f, 4.4f, 4.0f, 4.2f,
            true, false, true, false, AttackStyle.CULVERIN, "anim_king_cobra", CameraProfile.CULVERIN_WHIP, "haki_clash"));

    // --- GEAR 5 (NIKA) ---
    public static final DevilFruitAbility DAWN_WHIP = register(new DevilFruitAbility(
            "dawn_whip", GearForm.GEAR_5, AbilitySlot.R, "Dawn Whip",
            300L, 18.0f, 14.0f, 5.2f, 0.0f, 3.2f,
            false, false, false, true, AttackStyle.WHIP, "anim_dawn_whip", CameraProfile.CULVERIN_WHIP, "gear5_drums"));

    public static final DevilFruitAbility DAWN_ROCKET = register(new DevilFruitAbility(
            "dawn_rocket", GearForm.GEAR_5, AbilitySlot.G, "Dawn Rocket",
            400L, 22.0f, 32.0f, 3.4f, 2.5f, 4.2f,
            false, false, false, true, AttackStyle.ROCKET, "anim_dawn_rocket", CameraProfile.ROCKET_SPEED, "rubber_snap"));

    public static final DevilFruitAbility STAR_GUN = register(new DevilFruitAbility(
            "star_gun", GearForm.GEAR_5, AbilitySlot.Z, "Dawn Star Gun",
            550L, 27.5f, 20.0f, 4.6f, 3.8f, 4.8f,
            true, false, true, true, AttackStyle.STAR_GUN, "anim_star_gun", CameraProfile.COLOSSAL_IMPACT, "gear5_drums"));

    public static final DevilFruitAbility GIGANT = register(new DevilFruitAbility(
            "gigant", GearForm.GEAR_5, AbilitySlot.C, "Gigant",
            700L, 26.0f, 12.0f, 6.8f, 5.2f, 4.0f,
            false, false, false, true, AttackStyle.GIGANT, "anim_gigant", CameraProfile.OVERHEAD_AXE, "heavy_impact"));

    public static final DevilFruitAbility LIGHTNING_GRAB = register(new DevilFruitAbility(
            "lightning_grab", GearForm.GEAR_5, AbilitySlot.X, "Lightning Grab",
            600L, 29.0f, 36.0f, 5.0f, 4.2f, 3.4f,
            false, false, true, true, AttackStyle.LIGHTNING_SPEAR, "anim_lightning_grab", CameraProfile.COLOSSAL_IMPACT, "lightning_crackle"));

    public static final DevilFruitAbility BAJRANG_GUN = register(new DevilFruitAbility(
            "bajrang_gun", GearForm.GEAR_5, AbilitySlot.SHIFT_X, "Bajrang Gun",
            800L, 48.0f, 28.0f, 9.5f, 8.2f, 6.5f,
            true, false, true, true, AttackStyle.BAJRANG, "anim_bajrang_gun", CameraProfile.BAJRANG_SKY, "heavy_impact"));

    private final String id;
    private final GearForm form;
    private final AbilitySlot slot;
    private final String displayName;
    private final long cooldownMs;
    private final float damage;
    private final float range;
    private final float hitRadius;
    private final float craterRadius;
    private final float knockback;
    private final boolean haki;
    private final boolean flame;
    private final boolean lightning;
    private final boolean nika;
    private final AttackStyle style;
    private final String animName;
    private final CameraProfile cameraProfile;
    private final String soundId;

    private DevilFruitAbility(String id, GearForm form, AbilitySlot slot, String displayName,
                              long cooldownMs, float damage, float range, float hitRadius, float craterRadius,
                              float knockback, boolean haki, boolean flame, boolean lightning, boolean nika,
                              AttackStyle style, String animName, CameraProfile cameraProfile, String soundId) {
        if (cooldownMs < MIN_COOLDOWN_MS || cooldownMs > MAX_COOLDOWN_MS) {
            throw new IllegalArgumentException("Cooldown must be in [200, 800] ms for " + id);
        }
        this.id = id;
        this.form = form;
        this.slot = slot;
        this.displayName = displayName;
        this.cooldownMs = cooldownMs;
        this.damage = damage;
        this.range = range;
        this.hitRadius = hitRadius;
        this.craterRadius = craterRadius;
        this.knockback = knockback;
        this.haki = haki;
        this.flame = flame;
        this.lightning = lightning;
        this.nika = nika;
        this.style = style;
        this.animName = animName;
        this.cameraProfile = cameraProfile;
        this.soundId = soundId;
    }

    private static DevilFruitAbility register(DevilFruitAbility ability) {
        BY_ID.put(ability.id, ability);
        BY_FORM.get(ability.form).add(ability);
        return ability;
    }

    public String getId() { return id; }
    public GearForm getForm() { return form; }
    public AbilitySlot getSlot() { return slot; }
    public String getDisplayName() { return displayName; }
    public long getCooldownMs() { return cooldownMs; }
    public float getDamage() { return damage; }
    public float getRange() { return range; }
    public float getHitRadius() { return hitRadius; }
    public float getCraterRadius() { return craterRadius; }
    public float getKnockback() { return knockback; }
    public boolean hasHaki() { return haki; }
    public boolean hasFlame() { return flame; }
    public boolean hasLightning() { return lightning; }
    public boolean isNika() { return nika; }
    public AttackStyle getStyle() { return style; }
    public String getAnimName() { return animName; }
    public CameraProfile getCameraProfile() { return cameraProfile; }
    public String getSoundId() { return soundId; }

    public static DevilFruitAbility byId(String id) {
        return BY_ID.get(id);
    }

    public static Map<String, DevilFruitAbility> all() {
        return Collections.unmodifiableMap(BY_ID);
    }

    public static List<DevilFruitAbility> forForm(GearForm form) {
        return Collections.unmodifiableList(BY_FORM.getOrDefault(form, List.of()));
    }

    public static DevilFruitAbility resolve(GearForm form, AbilitySlot requested, boolean shiftHeld) {
        if (shiftHeld) {
            AbilitySlot shiftSlot = requested == AbilitySlot.R ? AbilitySlot.SHIFT_R
                    : (requested == AbilitySlot.X ? AbilitySlot.SHIFT_X : requested);
            for (DevilFruitAbility a : forForm(form)) {
                if (a.slot == shiftSlot) return a;
            }
            if (form == GearForm.GEAR_5 && requested == AbilitySlot.R) {
                return BAJRANG_GUN;
            }
        }
        for (DevilFruitAbility a : forForm(form)) {
            if (a.slot == requested) return a;
        }
        return null;
    }
}
