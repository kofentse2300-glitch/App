package com.jujutsukaisen.client.render;

import com.jujutsukaisen.JujutsuKaisenMod;
import com.jujutsukaisen.entity.vfx.CursedVfxEntity;
import com.jujutsukaisen.entity.vfx.VfxModelType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class CursedVfxModel extends GeoModel<CursedVfxEntity> {

    @Override
    public ResourceLocation getModelResource(CursedVfxEntity animatable) {
        return new ResourceLocation(JujutsuKaisenMod.MOD_ID, animatable.getModelType().getGeoPath());
    }

    @Override
    public ResourceLocation getTextureResource(CursedVfxEntity animatable) {
        VfxModelType type = animatable.getModelType();
        return switch (type) {
            case SLASH_ARC -> TextureAssets.getSlashBladeTexture();
            case DOMAIN_BARRIER -> TextureAssets.getDomainInkTexture();
            default -> TextureAssets.getEnergySwirlTexture();
        };
    }

    @Override
    public ResourceLocation getAnimationResource(CursedVfxEntity animatable) {
        return new ResourceLocation(JujutsuKaisenMod.MOD_ID, animatable.getModelType().getAnimationPath());
    }
}
