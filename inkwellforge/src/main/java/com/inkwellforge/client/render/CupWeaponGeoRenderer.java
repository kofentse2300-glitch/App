package com.inkwellforge.client.render;

import com.inkwellforge.InkwellForgeMod;
import com.inkwellforge.item.CupWeaponItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class CupWeaponGeoRenderer extends GeoItemRenderer<CupWeaponItem> {
    public CupWeaponGeoRenderer() {
        super(new WeaponModel());
    }

    public static class WeaponModel extends GeoModel<CupWeaponItem> {
        @Override
        public ResourceLocation getModelResource(CupWeaponItem item) {
            return new ResourceLocation(InkwellForgeMod.MOD_ID, "geo/weapon_" + item.getWeaponType().getId() + ".geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(CupWeaponItem item) {
            return new ResourceLocation(InkwellForgeMod.MOD_ID, "textures/item/weapon_" + item.getWeaponType().getId() + ".png");
        }

        @Override
        public ResourceLocation getAnimationResource(CupWeaponItem item) {
            return new ResourceLocation(InkwellForgeMod.MOD_ID, "animations/cup_weapon.animation.json");
        }
    }
}
