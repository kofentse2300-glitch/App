package com.mythicfruits.client.model;

import com.mythicfruits.MythicFruitsMod;
import com.mythicfruits.item.DevilFruitItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class DevilFruitGeoModel extends GeoModel<DevilFruitItem> {
    private final String name;
    public DevilFruitGeoModel(String name) { this.name = name; }

    @Override public ResourceLocation getModelResource(DevilFruitItem anim) {
        return new ResourceLocation(MythicFruitsMod.MOD_ID, "geo/item/" + name + ".geo.json");
    }
    @Override public ResourceLocation getTextureResource(DevilFruitItem anim) {
        return new ResourceLocation(MythicFruitsMod.MOD_ID, "textures/item/" + name + ".png");
    }
    @Override public ResourceLocation getAnimationResource(DevilFruitItem anim) {
        return new ResourceLocation(MythicFruitsMod.MOD_ID, "animations/item/" + name + ".animation.json");
    }
}
