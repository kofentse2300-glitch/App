package com.devilfruitsmod.client.render;

import com.devilfruitsmod.item.StrawHatItem;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class StrawHatItemRenderer extends GeoItemRenderer<StrawHatItem> {
    public StrawHatItemRenderer() {
        super(new StrawHatRenderer.Model());
    }
}
