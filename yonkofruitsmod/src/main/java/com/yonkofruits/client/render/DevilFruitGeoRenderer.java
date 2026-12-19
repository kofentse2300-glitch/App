package com.yonkofruits.client.render;

import com.yonkofruits.YonkoFruitsMod;
import com.yonkofruits.item.DevilFruitItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class DevilFruitGeoRenderer extends GeoItemRenderer<DevilFruitItem> {
    public DevilFruitGeoRenderer() {
        super(new GeoModel<>() {
            @Override
            public ResourceLocation getModelResource(DevilFruitItem animatable) {
                return new ResourceLocation(YonkoFruitsMod.MOD_ID, "geo/devil_fruit_3d.geo.json");
            }

            @Override
            public ResourceLocation getTextureResource(DevilFruitItem animatable) {
                return new ResourceLocation(YonkoFruitsMod.MOD_ID, "textures/entity/fruit_" + animatable.getFruitType().getId() + ".png");
            }

            @Override
            public ResourceLocation getAnimationResource(DevilFruitItem animatable) {
                return new ResourceLocation(YonkoFruitsMod.MOD_ID, "animations/devil_fruit_3d.animation.json");
            }
        });
    }
}
