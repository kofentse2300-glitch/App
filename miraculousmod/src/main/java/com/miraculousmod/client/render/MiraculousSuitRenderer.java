package com.miraculousmod.client.render;

import com.miraculousmod.MiraculousMod;
import com.miraculousmod.item.MiraculousSuitItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class MiraculousSuitRenderer extends GeoArmorRenderer<MiraculousSuitItem> {
    public MiraculousSuitRenderer() {
        super(new Model());
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    public RenderType getRenderType(MiraculousSuitItem animatable, ResourceLocation texture,
                                    @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }

    public static class Model extends GeoModel<MiraculousSuitItem> {
        @Override
        public ResourceLocation getModelResource(MiraculousSuitItem item) {
            return new ResourceLocation(MiraculousMod.MOD_ID, "geo/suit_" + item.getMiraculousType().getId() + ".geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(MiraculousSuitItem item) {
            return new ResourceLocation(MiraculousMod.MOD_ID, "textures/armor/suit_" + item.getMiraculousType().getId() + ".png");
        }

        @Override
        public ResourceLocation getAnimationResource(MiraculousSuitItem item) {
            return new ResourceLocation(MiraculousMod.MOD_ID, "animations/suit_" + item.getMiraculousType().getId() + ".animation.json");
        }
    }
}
