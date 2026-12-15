package com.tidalwave.surfmod.client;

import com.tidalwave.surfmod.TidalWaveMod;
import com.tidalwave.surfmod.entity.AbstractSurfboardEntity;
import com.tidalwave.surfmod.entity.BizarreSurfboardEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.model.GeoModel;

public class SurfboardGeoModel<T extends AbstractSurfboardEntity & GeoAnimatable> extends GeoModel<T> {

    private static final ResourceLocation STANDARD_MODEL =
            new ResourceLocation(TidalWaveMod.MOD_ID, "geo/surfboard.geo.json");
    private static final ResourceLocation BIZARRE_MODEL =
            new ResourceLocation(TidalWaveMod.MOD_ID, "geo/bizarre_surfboard.geo.json");

    private static final ResourceLocation STANDARD_TEX =
            new ResourceLocation(TidalWaveMod.MOD_ID, "textures/entity/surfboard.png");
    private static final ResourceLocation BIZARRE_TEX =
            new ResourceLocation(TidalWaveMod.MOD_ID, "textures/entity/bizarre_surfboard.png");

    private static final ResourceLocation STANDARD_ANIM =
            new ResourceLocation(TidalWaveMod.MOD_ID, "animations/surfboard.animation.json");
    private static final ResourceLocation BIZARRE_ANIM =
            new ResourceLocation(TidalWaveMod.MOD_ID, "animations/bizarre_surfboard.animation.json");

    @Override
    public ResourceLocation getModelResource(T animatable) {
        return animatable instanceof BizarreSurfboardEntity ? BIZARRE_MODEL : STANDARD_MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(T animatable) {
        return animatable instanceof BizarreSurfboardEntity ? BIZARRE_TEX : STANDARD_TEX;
    }

    @Override
    public ResourceLocation getAnimationResource(T animatable) {
        return animatable instanceof BizarreSurfboardEntity ? BIZARRE_ANIM : STANDARD_ANIM;
    }
}
