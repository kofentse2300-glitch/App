package com.valentinemod.client.render;

import com.valentinemod.armor.CupidSeraphArmorItem;
import com.valentinemod.core.ValentineConstants;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class CupidSeraphArmorRenderer extends GeoArmorRenderer<CupidSeraphArmorItem> {
    public CupidSeraphArmorRenderer() {
        super(new Model());
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    public RenderType getRenderType(CupidSeraphArmorItem animatable, ResourceLocation texture,
                                    @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }

    public static class Model extends GeoModel<CupidSeraphArmorItem> {
        private static final ResourceLocation GEO = new ResourceLocation(ValentineConstants.MOD_ID, "geo/cupid_seraph_armor.geo.json");
        private static final ResourceLocation TEX = new ResourceLocation(ValentineConstants.MOD_ID, "textures/armor/cupid_seraph_armor.png");
        private static final ResourceLocation ANIM = new ResourceLocation(ValentineConstants.MOD_ID, "animations/cupid_seraph_armor.animation.json");

        @Override public ResourceLocation getModelResource(CupidSeraphArmorItem item) { return GEO; }
        @Override public ResourceLocation getTextureResource(CupidSeraphArmorItem item) { return TEX; }
        @Override public ResourceLocation getAnimationResource(CupidSeraphArmorItem item) { return ANIM; }
    }
}
