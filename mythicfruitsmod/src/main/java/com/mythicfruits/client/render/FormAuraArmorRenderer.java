package com.mythicfruits.client.render;

import com.mythicfruits.client.model.FormAuraGeoModel;
import com.mythicfruits.item.FormAuraArmorItem;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

public class FormAuraArmorRenderer extends GeoArmorRenderer<FormAuraArmorItem> {
    public FormAuraArmorRenderer(String name) {
        super(new FormAuraGeoModel(name));
    }
}
