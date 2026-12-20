package com.jujutsukaisen.entity.vfx;

/**
 * Enum defining all Phase 3 GeckoLib 4 3D VFX variants, their asset paths, animation names,
 * rendering modes, and safe default scales/lifetimes. Pure Java for deterministic JUnit testing.
 */
public enum VfxModelType {
    CURSED_ORB(0, "orb", "cursed_vfx", "animation.cursed_vfx.pulse_spin", 1.8F, 48, true, true, 0.025F),
    SLASH_ARC(1, "slash", "cursed_slash_arc", "animation.cursed_slash_arc.play", 2.2F, 14, false, true, 0.060F),
    ENERGY_SPHERE(2, "sphere", "energy_sphere", "animation.energy_sphere.play", 2.0F, 60, true, true, 0.032F),
    SHOCKWAVE_RING(3, "shockwave", "shockwave_ring", "animation.shockwave_ring.play", 2.6F, 20, false, true, 0.045F),
    ENERGY_VORTEX(4, "vortex", "energy_vortex", "animation.energy_vortex.play", 2.2F, 65, true, true, 0.050F),
    SPATIAL_CRACK(5, "crack", "spatial_crack", "animation.spatial_crack.play", 2.3F, 18, false, true, 0.020F),
    DOMAIN_BARRIER(6, "barrier", "domain_barrier", "animation.domain_barrier.expand", 4.5F, 160, true, false, 0.014F);

    private final int id;
    private final String serializedName;
    private final String assetName;
    private final String animationName;
    private final float defaultScale;
    private final int defaultLifeTicks;
    private final boolean looping;
    private final boolean additive;
    private final float scrollSpeed;

    VfxModelType(int id, String serializedName, String assetName, String animationName,
                 float defaultScale, int defaultLifeTicks, boolean looping, boolean additive, float scrollSpeed) {
        this.id = id;
        this.serializedName = serializedName;
        this.assetName = assetName;
        this.animationName = animationName;
        this.defaultScale = defaultScale;
        this.defaultLifeTicks = defaultLifeTicks;
        this.looping = looping;
        this.additive = additive;
        this.scrollSpeed = scrollSpeed;
    }

    public int getId() {
        return id;
    }

    public String getSerializedName() {
        return serializedName;
    }

    public String getGeoPath() {
        return "geo/" + assetName + ".geo.json";
    }

    public String getAnimationPath() {
        return "animations/" + assetName + ".animation.json";
    }

    public String getAnimationName() {
        return animationName;
    }

    public float getDefaultScale() {
        return defaultScale;
    }

    public int getDefaultLifeTicks() {
        return defaultLifeTicks;
    }

    public boolean isLooping() {
        return looping;
    }

    public boolean isAdditive() {
        return additive;
    }

    public float getScrollSpeed() {
        return scrollSpeed;
    }

    public static VfxModelType byId(int id) {
        for (VfxModelType t : values()) {
            if (t.id == id) {
                return t;
            }
        }
        return CURSED_ORB;
    }

    public static VfxModelType byName(String name) {
        if (name == null) {
            return CURSED_ORB;
        }
        String norm = name.trim().toLowerCase();
        for (VfxModelType t : values()) {
            if (t.serializedName.equals(norm) || t.assetName.equals(norm)) {
                return t;
            }
        }
        return CURSED_ORB;
    }
}
