package com.realballistics.item;

public enum GunType {
    M4A1(
            "m4a1_rifle",
            30,
            3,       // fire interval ticks (~600 RPM effective)
            7.5f,    // damage per bullet
            1.6f,    // spread degrees
            2.1f,    // vertical recoil pitch kick
            0.55f,   // horizontal recoil sway
            42,      // reload duration ticks (2.1s)
            85.0,    // range
            1,       // pellets
            22,      // block dent per hit (integrity out of 100)
            0.05f,   // knockback
            true     // supports full auto
    ),
    M9A3(
            "m9_pistol",
            15,
            5,
            5.5f,
            1.9f,
            2.6f,
            0.40f,
            30,      // reload 1.5s
            55.0,
            1,
            16,
            0.03f,
            false
    ),
    M870(
            "m870_shotgun",
            6,
            17,      // pump action delay
            3.6f,    // per pellet x 8 = 28.8 close range
            6.8f,
            5.8f,
            1.35f,
            54,      // reload 2.7s
            34.0,
            8,
            11,      // per pellet -> up to 88 dent up close!
            0.14f,
            false
    );

    public final String id;
    public final int magSize;
    public final int fireIntervalTicks;
    public final float damage;
    public final float spreadDegrees;
    public final float recoilPitch;
    public final float recoilYaw;
    public final int reloadTicks;
    public final double range;
    public final int pellets;
    public final int blockDent;
    public final float knockback;
    public final boolean supportsAuto;

    GunType(String id, int magSize, int fireIntervalTicks, float damage, float spreadDegrees,
            float recoilPitch, float recoilYaw, int reloadTicks, double range, int pellets,
            int blockDent, float knockback, boolean supportsAuto) {
        this.id = id;
        this.magSize = magSize;
        this.fireIntervalTicks = fireIntervalTicks;
        this.damage = damage;
        this.spreadDegrees = spreadDegrees;
        this.recoilPitch = recoilPitch;
        this.recoilYaw = recoilYaw;
        this.reloadTicks = reloadTicks;
        this.range = range;
        this.pellets = pellets;
        this.blockDent = blockDent;
        this.knockback = knockback;
        this.supportsAuto = supportsAuto;
    }
}
