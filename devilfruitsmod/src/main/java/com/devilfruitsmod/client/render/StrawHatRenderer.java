package com.devilfruitsmod.client.render;

import com.devilfruitsmod.DevilFruitsMod;
import com.devilfruitsmod.item.StrawHatItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

public class StrawHatRenderer extends GeoArmorRenderer<StrawHatItem> {
    public StrawHatRenderer() {
        super(new Model());
    }

    @Override
    public RenderType getRenderType(StrawHatItem animatable, ResourceLocation texture,
                                    @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityCutoutNoCull(texture);
    }

    public static class Model extends GeoModel<StrawHatItem> {
        private static final ResourceLocation GEO = new ResourceLocation(DevilFruitsMod.MOD_ID, "geo/straw_hat.geo.json");
        private static final ResourceLocation TEX = new ResourceLocation(DevilFruitsMod.MOD_ID, "textures/armor/straw_hat.png");
        private static final ResourceLocation ANIM = new ResourceLocation(DevilFruitsMod.MOD_ID, "animations/straw_hat.animation.json");

        @Override public ResourceLocation getModelResource(StrawHatItem item) { return GEO; }
        @Override public ResourceLocation getTextureResource(StrawHatItem item) { return TEX; }
        @Override public ResourceLocation getAnimationResource(StrawHatItem item) { return ANIM; }
    }
}
