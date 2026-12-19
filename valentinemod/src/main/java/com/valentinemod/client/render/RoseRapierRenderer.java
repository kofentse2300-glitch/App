package com.valentinemod.client.render;

import com.valentinemod.core.ValentineConstants;
import com.valentinemod.item.RoseRapierItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class RoseRapierRenderer extends GeoItemRenderer<RoseRapierItem> {
    public RoseRapierRenderer() {
        super(new Model());
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    public RenderType getRenderType(RoseRapierItem animatable, ResourceLocation texture,
                                    @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }

    public static class Model extends GeoModel<RoseRapierItem> {
        private static final ResourceLocation GEO = new ResourceLocation(ValentineConstants.MOD_ID, "geo/rose_rapier.geo.json");
        private static final ResourceLocation TEX = new ResourceLocation(ValentineConstants.MOD_ID, "textures/weapon/rose_rapier.png");
        private static final ResourceLocation ANIM = new ResourceLocation(ValentineConstants.MOD_ID, "animations/rose_rapier.animation.json");

        @Override public ResourceLocation getModelResource(RoseRapierItem item) { return GEO; }
        @Override public ResourceLocation getTextureResource(RoseRapierItem item) { return TEX; }
        @Override public ResourceLocation getAnimationResource(RoseRapierItem item) { return ANIM; }
    }
}
