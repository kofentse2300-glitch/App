package com.ninjagomod.client.render;

import com.ninjagomod.NinjagoMod;
import com.ninjagomod.item.GoldenWeaponItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class GoldenWeaponRenderer extends GeoItemRenderer<GoldenWeaponItem> {
    public GoldenWeaponRenderer() {
        super(new Model());
    }

    public static class Model extends GeoModel<GoldenWeaponItem> {
        @Override
        public ResourceLocation getModelResource(GoldenWeaponItem item) {
            return new ResourceLocation(NinjagoMod.MOD_ID, "geo/" + item.getWeaponId() + ".geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(GoldenWeaponItem item) {
            return new ResourceLocation(NinjagoMod.MOD_ID, "textures/item/" + item.getWeaponId() + ".png");
        }

        @Override
        public ResourceLocation getAnimationResource(GoldenWeaponItem item) {
            return new ResourceLocation(NinjagoMod.MOD_ID, "animations/" + item.getWeaponId() + ".animation.json");
        }
    }
}
