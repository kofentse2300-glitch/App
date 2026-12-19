package com.tacticalarmory.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tacticalarmory.TacticalArmoryMod;
import com.tacticalarmory.gun.GunItem;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class GeoGunRenderer extends GeoItemRenderer<GunItem> {
    private boolean showGlovedHands = true;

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

    @Override
    public RenderType getRenderType(GunItem animatable, ResourceLocation texture,
                                    @Nullable MultiBufferSource bufferSource, float partialTick) {
        // Guaranteed solid opaque depth-writing render pass (never translucent bleed-through!)
        return RenderType.entityCutoutNoCull(texture);
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext transformType, PoseStack poseStack,
                             MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        this.showGlovedHands = (transformType == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                || transformType == ItemDisplayContext.FIRST_PERSON_LEFT_HAND);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        super.renderByItem(stack, transformType, poseStack, bufferSource, packedLight, packedOverlay);
    }

    @Override
    public void preRender(PoseStack poseStack, GunItem animatable, BakedGeoModel model,
                          MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender,
                          float partialTick, int packedLight, int packedOverlay,
                          float red, float green, float blue, float alpha) {
        model.getBone("right_arm").ifPresent(b -> b.setHidden(!showGlovedHands));
        model.getBone("left_arm").ifPresent(b -> b.setHidden(!showGlovedHands));
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender,
                partialTick, packedLight, packedOverlay, 1.0F, 1.0F, 1.0F, 1.0F);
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
