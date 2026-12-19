package com.valentinemod.client.render;

import com.valentinemod.core.ValentineConstants;
import com.valentinemod.item.RoseBouquetItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class RoseBouquetRenderer extends GeoItemRenderer<RoseBouquetItem> {
    public RoseBouquetRenderer() {
        super(new Model());
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    public RenderType getRenderType(RoseBouquetItem animatable, ResourceLocation texture,
                                    @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }

    public static class Model extends GeoModel<RoseBouquetItem> {
        private static final ResourceLocation GEO = new ResourceLocation(ValentineConstants.MOD_ID, "geo/rose_bouquet.geo.json");
        private static final ResourceLocation TEX = new ResourceLocation(ValentineConstants.MOD_ID, "textures/weapon/rose_bouquet.png");
        private static final ResourceLocation ANIM = new ResourceLocation(ValentineConstants.MOD_ID, "animations/rose_bouquet.animation.json");

        @Override public ResourceLocation getModelResource(RoseBouquetItem item) { return GEO; }
        @Override public ResourceLocation getTextureResource(RoseBouquetItem item) { return TEX; }
        @Override public ResourceLocation getAnimationResource(RoseBouquetItem item) { return ANIM; }
    }
}
