package com.tacticalarmory.gun;

public enum GunSpec {
    M4A1(
            "m4a1_rifle", "ammo_556",
            6.5F, 30, 3, 29, 1,
            0.015F, 0.003F, 2.1F, 0.55F, 110.0F,
            0.34F, 0.72F, true, true, 1.0F, 0.85F, 1.15F, false
    ),
    GLOCK19(
            "glock19_pistol", "ammo_9mm",
            5.0F, 15, 5, 23, 1,
            0.020F, 0.005F, 2.5F, 0.40F, 65.0F,
            0.26F, 0.84F, false, false, 0.55F, 1.45F, 1.50F, true
    ),
    REMINGTON870(
            "remington870_shotgun", "ammo_12gauge",
            4.0F, 8, 15, 34, 8,
            0.080F, 0.048F, 6.2F, 1.45F, 38.0F,
            0.52F, 0.80F, false, false, 1.35F, 0.70F, 0.78F, false
    ),
    M24(
            "m24_sniper", "ammo_762",
            17.5F, 5, 26, 38, 1,
            0.024F, 0.0006F, 7.6F, 1.65F, 195.0F,
            0.72F, 0.28F, false, true, 1.45F, 0.60F, 0.68F, false
    );

    public final String id;
    public final String ammoId;
    public final float damagePerPellet;
    public final int magSize;
    public final int fireIntervalTicks;
    public final int reloadTicks;
    public final int pellets;
    public final float hipSpread;
    public final float adsSpread;
    public final float recoilPitch;
    public final float recoilYaw;
    public final float maxRange;
    public final float dentPower;
    public final float adsFovMultiplier;
    public final boolean fullAuto;
    public final boolean hasOptic;
    public final float modelScale;
    public final float shotSoundPitch;
    public final float reloadSoundPitch;
    public final boolean isPistol;

    GunSpec(String id, String ammoId, float damagePerPellet, int magSize, int fireIntervalTicks,
            int reloadTicks, int pellets, float hipSpread, float adsSpread,
            float recoilPitch, float recoilYaw, float maxRange, float dentPower,
            float adsFovMultiplier, boolean fullAuto, boolean hasOptic,
            float modelScale, float shotSoundPitch, float reloadSoundPitch, boolean isPistol) {
        this.id = id;
        this.ammoId = ammoId;
        this.damagePerPellet = damagePerPellet;
        this.magSize = magSize;
        this.fireIntervalTicks = fireIntervalTicks;
        this.reloadTicks = reloadTicks;
        this.pellets = pellets;
        this.hipSpread = hipSpread;
        this.adsSpread = adsSpread;
        this.recoilPitch = recoilPitch;
        this.recoilYaw = recoilYaw;
        this.maxRange = maxRange;
        this.dentPower = dentPower;
        this.adsFovMultiplier = adsFovMultiplier;
        this.fullAuto = fullAuto;
        this.hasOptic = hasOptic;
        this.modelScale = modelScale;
        this.shotSoundPitch = shotSoundPitch;
        this.reloadSoundPitch = reloadSoundPitch;
        this.isPistol = isPistol;
    }

    public boolean usesScopeOverlay() {
        return this == M24;
    }
}
