package com.deepwake.client.render;

import com.deepwake.DeepwakeMod;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class GeoEntitySimpleRenderer<T extends LivingEntity & GeoAnimatable> extends GeoEntityRenderer<T> {
    public GeoEntitySimpleRenderer(EntityRendererProvider.Context ctx, String modelName) {
        super(ctx, new DefaultedEntityGeoModel<>(new ResourceLocation(DeepwakeMod.MODID, modelName)));
    }
}
