package com.realballistics.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.realballistics.trauma.MobTraumaData;
import com.realballistics.trauma.MobTraumaManager;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Rotates full entity bodies smoothly into prone crawling, slumped chest-clutch bleed-out,
 * or dramatic headshot collapse poses — works for both humanoids and non-humanoid mobs!
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin<T extends LivingEntity> {

    @Inject(method = "setupRotations(Lnet/minecraft/world/entity/LivingEntity;Lcom/mojang/blaze3d/vertex/PoseStack;FFF)V", at = @At("TAIL"))
    private void realballistics$applyBodyCollapse(T entity, PoseStack pose, float ageInTicks,
                                                  float rotationYaw, float partialTick, CallbackInfo ci) {
        MobTraumaData t = MobTraumaManager.getClient(entity.getId());
        if (t == null || !t.hasAnyTrauma()) return;

        // Crawling flat on belly with slight lateral drag sway
        if (t.crawlBlend > 0.02f && !t.clutchingChest) {
            float c = t.crawlBlend;
            pose.translate(0.0, 0.22 * c, 0.0);
            pose.mulPose(Axis.XP.rotationDegrees(-88.0f * c));
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(t.animPhase) * 6.5f * c));
        }
        // Clutching chest bleeding out on back/side
        else if (t.clutchBlend > 0.02f) {
            float c = t.clutchBlend;
            float tremor = Mth.sin(ageInTicks * 1.4f) * 2.2f * c;
            pose.translate(0.0, 0.24 * c, 0.0);
            pose.mulPose(Axis.XP.rotationDegrees(82.0f * c + tremor));
            pose.mulPose(Axis.ZP.rotationDegrees(18.0f * c));
        }
        // Limping bobbing side lean
        else if (t.limping && entity.isAlive()) {
            float bob = Mth.sin(t.animPhase);
            float dir = t.leftLegCrippled ? 1.0f : -1.0f;
            pose.translate(0.0, -Math.max(0.0f, bob) * 0.14, 0.0);
            pose.mulPose(Axis.ZP.rotationDegrees(dir * (6.0f + bob * 5.0f)));
        }
    }
}
