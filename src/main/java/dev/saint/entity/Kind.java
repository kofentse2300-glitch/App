package dev.saint.entity;

import java.util.Locale;

/** Every custom monster. One entity type each, one shared SfMonster class. */
public enum Kind {
    DROWNED_FISHMAN("biped", 22, 5, 0.26, 0.6f, 1.95f, 1.0f, false, "saintfrontier:fish_scale", 0.5f),
    DEEP_HUSK("biped", 30, 6, 0.24, 0.7f, 2.1f, 1.1f, false, "saintfrontier:fish_scale", 0.3f),
    FROST_WOLF("quad", 20, 4, 0.36, 0.8f, 0.95f, 1.0f, false, null, 0f),
    SNOW_WYRMLING("quad", 30, 6, 0.30, 1.0f, 1.0f, 1.25f, false, "saintfrontier:dragon_scale_item", 0.55f),
    STONE_GOLEM("biped", 60, 9, 0.18, 1.2f, 3.4f, 1.7f, false, "saintfrontier:dragon_scale_item", 0.25f),
    THORN_SPRITE("floater", 12, 3, 0.28, 0.6f, 0.8f, 0.9f, true, "saintfrontier:elf_leaf", 0.6f),
    ROTWOOD_STALKER("biped", 32, 6, 0.25, 0.7f, 2.6f, 1.3f, false, "saintfrontier:elf_leaf", 0.6f),
    EMBER_IMP("biped", 16, 4, 0.32, 0.5f, 1.3f, 0.7f, false, "saintfrontier:oni_coal", 0.6f),
    BONE_ONI("biped", 42, 8, 0.24, 0.8f, 2.5f, 1.35f, false, "saintfrontier:oni_coal", 0.5f),
    HAUNT("floater", 24, 5, 0.26, 0.7f, 1.2f, 1.2f, true, null, 0f),
    ELDRITCH_EYE("floater", 26, 6, 0.22, 0.9f, 1.4f, 1.5f, true, "saintfrontier:star_shard", 0.5f),
    VOID_CRAWLER("quad", 34, 7, 0.30, 1.1f, 1.0f, 1.3f, false, "saintfrontier:star_shard", 0.5f);

    public final String model;
    public final int health;
    public final float damage;
    public final double speed;
    public final float width, height, scale;
    public final boolean flying;
    public final String drop;
    public final float dropChance;

    Kind(String model, int health, float damage, double speed, float width, float height, float scale, boolean flying, String drop, float dropChance) {
        this.model = model;
        this.health = health;
        this.damage = damage;
        this.speed = speed;
        this.width = width;
        this.height = height;
        this.scale = scale;
        this.flying = flying;
        this.drop = drop;
        this.dropChance = dropChance;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Kind byId(String id) {
        for (Kind k : values()) if (k.id().equals(id)) return k;
        return null;
    }
}
