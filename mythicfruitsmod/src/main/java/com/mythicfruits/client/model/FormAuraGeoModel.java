package com.mythicfruits.client.model;

import com.mythicfruits.MythicFruitsMod;
import com.mythicfruits.item.FormAuraArmorItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class FormAuraGeoModel extends GeoModel<FormAuraArmorItem> {
    private final String name;
    public FormAuraGeoModel(String name) { this.name = name; }

    @Override public ResourceLocation getModelResource(FormAuraArmorItem anim) {
        return new ResourceLocation(MythicFruitsMod.MOD_ID, "geo/armor/" + name + ".geo.json");
    }
    @Override public ResourceLocation getTextureResource(FormAuraArmorItem anim) {
        return new ResourceLocation(MythicFruitsMod.MOD_ID, "textures/armor/" + name + ".png");
    }
    @Override public ResourceLocation getAnimationResource(FormAuraArmorItem anim) {
        return new ResourceLocation(MythicFruitsMod.MOD_ID, "animations/armor/" + name + ".animation.json");
    }
}
