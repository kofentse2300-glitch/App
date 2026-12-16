package com.ninjagomod.client.render;

import com.ninjagomod.NinjagoMod;
import com.ninjagomod.item.NinjagoArmorItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

public class NinjagoArmorRenderer extends GeoArmorRenderer<NinjagoArmorItem> {
    public NinjagoArmorRenderer() {
        super(new Model());
    }

    public static class Model extends GeoModel<NinjagoArmorItem> {
        private static final ResourceLocation MODEL =
                new ResourceLocation(NinjagoMod.MOD_ID, "geo/ninja_armor.geo.json");
        private static final ResourceLocation ANIM =
                new ResourceLocation(NinjagoMod.MOD_ID, "animations/ninja_armor.animation.json");

        @Override
        public ResourceLocation getModelResource(NinjagoArmorItem item) {
            return MODEL;
        }

        @Override
        public ResourceLocation getTextureResource(NinjagoArmorItem item) {
            return new ResourceLocation(NinjagoMod.MOD_ID,
                    "textures/models/armor/" + item.getElement().getId() + "_gi.png");
        }

        @Override
        public ResourceLocation getAnimationResource(NinjagoArmorItem item) {
            return ANIM;
        }
    }
}
