package com.tacticalarmory.gun;

public enum GunSpec {
    M4A1(
            "m4a1_rifle", "ammo_556",
            6.5F, 30, 3, 44, 1,
            0.016F, 0.004F, 1.8F, 0.45F, 110.0F,
            0.22F, 0.72F, true, true, 1.0F, 0.85F, 1.15F
    ),
    GLOCK19(
            "glock19_pistol", "ammo_9mm",
            5.0F, 15, 5, 32, 1,
            0.022F, 0.006F, 2.2F, 0.35F, 65.0F,
            0.16F, 0.84F, false, false, 0.55F, 1.45F, 1.50F
    ),
    REMINGTON870(
            "remington870_shotgun", "ammo_12gauge",
            3.8F, 8, 16, 52, 8,
            0.085F, 0.055F, 5.2F, 1.25F, 36.0F,
            0.42F, 0.82F, false, false, 1.35F, 0.70F, 0.78F
    ),
    M24(
            "m24_sniper", "ammo_762",
            16.0F, 5, 28, 60, 1,
            0.028F, 0.0008F, 6.4F, 1.4F, 190.0F,
            0.52F, 0.30F, false, true, 1.45F, 0.60F, 0.68F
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

    GunSpec(String id, String ammoId, float damagePerPellet, int magSize, int fireIntervalTicks,
            int reloadTicks, int pellets, float hipSpread, float adsSpread,
            float recoilPitch, float recoilYaw, float maxRange, float dentPower,
            float adsFovMultiplier, boolean fullAuto, boolean hasOptic,
            float modelScale, float shotSoundPitch, float reloadSoundPitch) {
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
    }

    public boolean usesScopeOverlay() {
        return this == M24;
    }
}
