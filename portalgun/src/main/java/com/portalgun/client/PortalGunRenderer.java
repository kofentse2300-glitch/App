package com.portalgun.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.portalgun.item.PortalGunItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class PortalGunRenderer extends GeoItemRenderer<PortalGunItem> {
    private final PortalGunModel portalModel;

    public PortalGunRenderer() {
        this(new PortalGunModel());
    }

    private PortalGunRenderer(PortalGunModel model) {
        super(model);
        this.portalModel = model;
        // Full-bright emissive core, gyroscope rings, dorsal status bar, muzzle lip & claw tips
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext transformType, PoseStack poseStack,
                             MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        this.portalModel.setActiveColorState(PortalGunItem.getColorState(stack));
        super.renderByItem(stack, transformType, poseStack, bufferSource, packedLight, packedOverlay);
    }

    @Override
    public RenderType getRenderType(PortalGunItem animatable, ResourceLocation texture,
                                    @Nullable MultiBufferSource bufferSource, float partialTick) {
        // Translucent so the frosted 16-sided glass chamber clearly reveals the spinning core!
        return RenderType.entityTranslucent(texture);
    }
}
