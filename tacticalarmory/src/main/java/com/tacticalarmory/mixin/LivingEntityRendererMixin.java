package com.tacticalarmory.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tacticalarmory.client.anim.MobAnimHelper;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin<T extends LivingEntity, M extends EntityModel<T>> {
    @Inject(method = "setupRotations", at = @At("TAIL"))
    private void tacticalarmory$applyInjuryBodyRotations(
            T entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTicks, CallbackInfo ci) {
        MobAnimHelper.applyBodyRotations(entity, poseStack, ageInTicks);
    }
}
