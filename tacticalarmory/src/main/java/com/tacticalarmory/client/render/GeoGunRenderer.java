package com.tacticalarmory.client.render;

import com.tacticalarmory.TacticalArmoryMod;
import com.tacticalarmory.gun.GunItem;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class GeoGunRenderer extends GeoItemRenderer<GunItem> {
    public GeoGunRenderer() {
        super(new GeoModel<>() {
            @Override
            public ResourceLocation getModelResource(GunItem animatable) {
                return new ResourceLocation(TacticalArmoryMod.MOD_ID, "geo/item/" + animatable.spec.id + ".geo.json");
            }

            @Override
            public ResourceLocation getTextureResource(GunItem animatable) {
                return new ResourceLocation(TacticalArmoryMod.MOD_ID, "textures/item/" + animatable.spec.id + ".png");
            }

            @Override
            public ResourceLocation getAnimationResource(GunItem animatable) {
                return new ResourceLocation(TacticalArmoryMod.MOD_ID, "animations/item/" + animatable.spec.id + ".animation.json");
            }
        });
    }

    public static IClientItemExtensions createClientExtensions() {
        return new IClientItemExtensions() {
            private GeoGunRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (this.renderer == null) this.renderer = new GeoGunRenderer();
                return this.renderer;
            }
        };
    }
}
