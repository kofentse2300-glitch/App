package com.abyssalvoyage.entity;

/**
 * Shared contract for ocean creatures that can be tranquilized with the shotgun/sniper
 * and captured with the harpoon gun.
 */
public interface SedatableCreature {
    float getSedation();
    float getMaxSedation();
    void addSedation(float amount);
    boolean isFullySedated();
    String getSpeciesDisplayName();
    String getSpeciesId();

    default boolean canCaptureWithHarpoon() {
        return isFullySedated() || getSedation() >= getMaxSedation() * 0.55f;
    }
}
