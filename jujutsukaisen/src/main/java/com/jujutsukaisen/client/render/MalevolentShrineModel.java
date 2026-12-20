package com.jujutsukaisen.client.render;

import com.jujutsukaisen.JujutsuKaisenMod;
import com.jujutsukaisen.entity.vfx.MalevolentShrineEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class MalevolentShrineModel extends GeoModel<MalevolentShrineEntity> {
    private static final ResourceLocation MODEL =
            new ResourceLocation(JujutsuKaisenMod.MOD_ID, "geo/malevolent_shrine.geo.json");
    private static final ResourceLocation ANIMATION =
            new ResourceLocation(JujutsuKaisenMod.MOD_ID, "animations/malevolent_shrine.animation.json");

    @Override
    public ResourceLocation getModelResource(MalevolentShrineEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(MalevolentShrineEntity animatable) {
        return TextureAssets.getShrineObsidianTexture();
    }

    @Override
    public ResourceLocation getAnimationResource(MalevolentShrineEntity animatable) {
        return ANIMATION;
    }
}
