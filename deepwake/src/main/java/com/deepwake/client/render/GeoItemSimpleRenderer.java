package com.deepwake.client.render;

import com.deepwake.DeepwakeMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class GeoItemSimpleRenderer<T extends Item & GeoAnimatable> extends GeoItemRenderer<T> {
    public GeoItemSimpleRenderer(String modelName) {
        super(new DefaultedItemGeoModel<>(new ResourceLocation(DeepwakeMod.MODID, modelName)));
    }
}
