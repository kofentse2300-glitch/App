package com.ninjagomod.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.ninjagomod.NinjagoMod;
import com.ninjagomod.data.NinjagoElement;
import com.ninjagomod.entity.ElementalProjectileEntity;
import com.ninjagomod.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class ElementalProjectileRenderer extends EntityRenderer<ElementalProjectileEntity> {
    private static final ResourceLocation FALLBACK_TEX =
            new ResourceLocation(NinjagoMod.MOD_ID, "textures/item/golden_mega_weapon.png");

    public ElementalProjectileRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(ElementalProjectileEntity entity, float yaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        float spin = (entity.tickCount + partialTicks) * 28.0F;
        poseStack.mulPose(Axis.YP.rotationDegrees(spin));
        poseStack.mulPose(Axis.XP.rotationDegrees(spin * 0.5F));
        poseStack.scale(0.85F, 0.85F, 0.85F);

        ItemStack visualStack = resolveVisualItem(entity);
        Minecraft.getInstance().getItemRenderer().renderStatic(
                visualStack,
                ItemDisplayContext.GROUND,
                0xF000F0,
                OverlayTexture.NO_OVERLAY,
                poseStack,
                buffer,
                entity.level(),
                entity.getId()
        );
        poseStack.popPose();
        super.render(entity, yaw, partialTicks, poseStack, buffer, packedLight);
    }

    private ItemStack resolveVisualItem(ElementalProjectileEntity entity) {
        if (entity.isDarkMode()) return new ItemStack(ModItems.DARK_MEGA_WEAPON.get());
        NinjagoElement el = entity.getElement();
        return switch (el) {
            case FIRE -> new ItemStack(ModItems.SWORD_OF_FIRE.get());
            case LIGHTNING -> new ItemStack(ModItems.NUNCHUCKS_OF_LIGHTNING.get());
            case EARTH -> new ItemStack(ModItems.SCYTHE_OF_QUAKES.get());
            case ICE -> new ItemStack(ModItems.SHURIKENS_OF_ICE.get());
            default -> new ItemStack(ModItems.GOLDEN_MEGA_WEAPON.get());
        };
    }

    @Override
    public ResourceLocation getTextureLocation(ElementalProjectileEntity entity) {
        return FALLBACK_TEX;
    }
}
