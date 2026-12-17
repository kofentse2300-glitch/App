package com.toonphysics.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.toonphysics.client.ClientCartoonRenderer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin<T extends LivingEntity, M extends EntityModel<T>> {
    @Shadow
    protected M model;

    @Unique
    private boolean toonphysics$modelPatched = false;

    @Inject(
        method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;scale(Lnet/minecraft/world/entity/LivingEntity;Lcom/mojang/blaze3d/vertex/PoseStack;F)V",
            shift = At.Shift.AFTER
        )
    )
    private void toonphysics$applySquashStretch(T entity, float entityYaw, float partialTicks, PoseStack poseStack,
                                                MultiBufferSource buffer, int packedLight, CallbackInfo ci) {
        ClientCartoonRenderer.applySquashStretchScale(entity, poseStack, partialTicks);
    }

    @Inject(
        method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V",
            shift = At.Shift.BEFORE
        )
    )
    private void toonphysics$beforeModelRender(T entity, float entityYaw, float partialTicks, PoseStack poseStack,
                                               MultiBufferSource buffer, int packedLight, CallbackInfo ci) {
        toonphysics$modelPatched = ClientCartoonRenderer.beforeModelRender(
                (LivingEntityRenderer<?, ?>) (Object) this, entity, this.model, partialTicks);
    }

    @Inject(
        method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V",
            shift = At.Shift.AFTER
        )
    )
    private void toonphysics$afterModelRender(T entity, float entityYaw, float partialTicks, PoseStack poseStack,
                                              MultiBufferSource buffer, int packedLight, CallbackInfo ci) {
        if (toonphysics$modelPatched) {
            ClientCartoonRenderer.afterModelRender(this.model);
            toonphysics$modelPatched = false;
        }
    }

    @Inject(
        method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at = @At("TAIL")
    )
    private void toonphysics$renderCartoonOverlays(T entity, float entityYaw, float partialTicks, PoseStack poseStack,
                                                   MultiBufferSource buffer, int packedLight, CallbackInfo ci) {
        if (toonphysics$modelPatched) {
            ClientCartoonRenderer.afterModelRender(this.model);
            toonphysics$modelPatched = false;
        }
        ClientCartoonRenderer.renderPostOverlays(
                (LivingEntityRenderer<?, ?>) (Object) this, entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }
}
