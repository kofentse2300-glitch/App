package com.mythicfruits.client.render;

import com.mythicfruits.client.model.DevilFruitGeoModel;
import com.mythicfruits.item.DevilFruitItem;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class DevilFruitItemRenderer extends GeoItemRenderer<DevilFruitItem> {
    public DevilFruitItemRenderer(String name) {
        super(new DevilFruitGeoModel(name));
    }
}
