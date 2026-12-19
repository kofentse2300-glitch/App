package com.valentinemod.client.render;

import com.valentinemod.core.ValentineConstants;
import com.valentinemod.entity.HeartArrowEntity;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class HeartArrowRenderer extends ArrowRenderer<HeartArrowEntity> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(ValentineConstants.MOD_ID, "textures/entity/heart_arrow.png");

    public HeartArrowRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public ResourceLocation getTextureLocation(HeartArrowEntity entity) {
        return TEXTURE;
    }
}
