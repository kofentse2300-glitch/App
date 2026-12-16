package com.apexsupercars.entity;

import com.apexsupercars.ApexSupercarsMod;
import net.minecraft.resources.ResourceLocation;

public enum SupercarVariant {
    CRIMSON(0, "crimson", "Apollo IE Crimson", 0xFFD91E2A,
            new ResourceLocation(ApexSupercarsMod.MODID, "textures/entity/car_crimson.png")),
    OBSIDIAN(1, "obsidian", "Apollo IE Obsidian Carbon", 0xFFEBAE2A,
            new ResourceLocation(ApexSupercarsMod.MODID, "textures/entity/car_obsidian.png")),
    COBALT(2, "cobalt", "Apollo IE Cobalt", 0xFF2E92F5,
            new ResourceLocation(ApexSupercarsMod.MODID, "textures/entity/car_cobalt.png"));

    public final int id;
    public final String key;
    public final String displayName;
    public final int accentColor;
    public final ResourceLocation texture;

    SupercarVariant(int id, String key, String displayName, int accentColor, ResourceLocation texture) {
        this.id = id;
        this.key = key;
        this.displayName = displayName;
        this.accentColor = accentColor;
        this.texture = texture;
    }

    public static SupercarVariant byId(int id) {
        for (SupercarVariant v : values()) {
            if (v.id == id) return v;
        }
        return CRIMSON;
    }

    public static SupercarVariant byKey(String key) {
        for (SupercarVariant v : values()) {
            if (v.key.equalsIgnoreCase(key)) return v;
        }
        return CRIMSON;
    }
}
