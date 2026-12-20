package com.jujutsukaisen.client.render;

import com.jujutsukaisen.JujutsuKaisenMod;
import com.jujutsukaisen.entity.vfx.CursedVfxEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class CursedVfxModel extends GeoModel<CursedVfxEntity> {
    private static final ResourceLocation MODEL =
            new ResourceLocation(JujutsuKaisenMod.MOD_ID, "geo/cursed_vfx.geo.json");
    private static final ResourceLocation ANIMATION =
            new ResourceLocation(JujutsuKaisenMod.MOD_ID, "animations/cursed_vfx.animation.json");

    @Override
    public ResourceLocation getModelResource(CursedVfxEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(CursedVfxEntity animatable) {
        return TextureAssets.getEnergySwirlTexture();
    }

    @Override
    public ResourceLocation getAnimationResource(CursedVfxEntity animatable) {
        return ANIMATION;
    }
}
