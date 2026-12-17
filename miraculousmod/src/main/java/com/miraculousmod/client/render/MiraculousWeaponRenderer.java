package com.miraculousmod.client.render;

import com.miraculousmod.MiraculousMod;
import com.miraculousmod.item.MiraculousWeaponItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class MiraculousWeaponRenderer extends GeoItemRenderer<MiraculousWeaponItem> {
    public MiraculousWeaponRenderer() {
        super(new Model());
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    public RenderType getRenderType(MiraculousWeaponItem animatable, ResourceLocation texture,
                                    @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }

    public static class Model extends GeoModel<MiraculousWeaponItem> {
        @Override
        public ResourceLocation getModelResource(MiraculousWeaponItem item) {
            return new ResourceLocation(MiraculousMod.MOD_ID, "geo/weapon_" + item.getMiraculousType().getId() + ".geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(MiraculousWeaponItem item) {
            return new ResourceLocation(MiraculousMod.MOD_ID, "textures/weapon/weapon_" + item.getMiraculousType().getId() + ".png");
        }

        @Override
        public ResourceLocation getAnimationResource(MiraculousWeaponItem item) {
            return new ResourceLocation(MiraculousMod.MOD_ID, "animations/weapon_" + item.getMiraculousType().getId() + ".animation.json");
        }
    }
}
