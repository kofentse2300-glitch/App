package com.portalgun.client;

import com.portalgun.PortalGunMod;
import com.portalgun.item.PortalGunItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class PortalGunModel extends GeoModel<PortalGunItem> {
    private static final ResourceLocation MODEL =
        new ResourceLocation(PortalGunMod.MOD_ID, "geo/portal_gun.geo.json");
    private static final ResourceLocation ANIM =
        new ResourceLocation(PortalGunMod.MOD_ID, "animations/portal_gun.animation.json");
    private static final ResourceLocation TEX_IDLE =
        new ResourceLocation(PortalGunMod.MOD_ID, "textures/item/portal_gun_idle.png");
    private static final ResourceLocation TEX_BLUE =
        new ResourceLocation(PortalGunMod.MOD_ID, "textures/item/portal_gun_blue.png");
    private static final ResourceLocation TEX_ORANGE =
        new ResourceLocation(PortalGunMod.MOD_ID, "textures/item/portal_gun_orange.png");

    private int activeColorState = 0;

    public void setActiveColorState(int state) {
        this.activeColorState = state;
    }

    @Override
    public ResourceLocation getModelResource(PortalGunItem animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(PortalGunItem animatable) {
        return switch (activeColorState) {
            case 1 -> TEX_BLUE;
            case 2 -> TEX_ORANGE;
            default -> TEX_IDLE;
        };
    }

    @Override
    public ResourceLocation getAnimationResource(PortalGunItem animatable) {
        return ANIM;
    }
}
