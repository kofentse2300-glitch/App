package com.valentinemod.client.render;

import com.valentinemod.core.ValentineConstants;
import com.valentinemod.item.CupidsBowItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class CupidsBowRenderer extends GeoItemRenderer<CupidsBowItem> {
    public CupidsBowRenderer() {
        super(new Model());
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    public RenderType getRenderType(CupidsBowItem animatable, ResourceLocation texture,
                                    @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }

    public static class Model extends GeoModel<CupidsBowItem> {
        private static final ResourceLocation GEO = new ResourceLocation(ValentineConstants.MOD_ID, "geo/cupids_bow.geo.json");
        private static final ResourceLocation TEX = new ResourceLocation(ValentineConstants.MOD_ID, "textures/weapon/cupids_bow.png");
        private static final ResourceLocation ANIM = new ResourceLocation(ValentineConstants.MOD_ID, "animations/cupids_bow.animation.json");

        @Override public ResourceLocation getModelResource(CupidsBowItem item) { return GEO; }
        @Override public ResourceLocation getTextureResource(CupidsBowItem item) { return TEX; }
        @Override public ResourceLocation getAnimationResource(CupidsBowItem item) { return ANIM; }
    }
}
