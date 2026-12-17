package com.devilfruitsmod.client.render;

import com.devilfruitsmod.DevilFruitsMod;
import com.devilfruitsmod.item.GumGumFruitItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class GumGumFruitRenderer extends GeoItemRenderer<GumGumFruitItem> {
    public GumGumFruitRenderer() {
        super(new Model());
    }

    public static class Model extends GeoModel<GumGumFruitItem> {
        private static final ResourceLocation GEO = new ResourceLocation(DevilFruitsMod.MOD_ID, "geo/gum_gum_fruit.geo.json");
        private static final ResourceLocation TEX = new ResourceLocation(DevilFruitsMod.MOD_ID, "textures/item/gum_gum_fruit.png");
        private static final ResourceLocation ANIM = new ResourceLocation(DevilFruitsMod.MOD_ID, "animations/gum_gum_fruit.animation.json");

        @Override public ResourceLocation getModelResource(GumGumFruitItem item) { return GEO; }
        @Override public ResourceLocation getTextureResource(GumGumFruitItem item) { return TEX; }
        @Override public ResourceLocation getAnimationResource(GumGumFruitItem item) { return ANIM; }
    }
}
