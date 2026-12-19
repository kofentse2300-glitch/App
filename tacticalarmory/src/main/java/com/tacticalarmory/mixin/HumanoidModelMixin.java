package com.tacticalarmory.mixin;

import com.tacticalarmory.client.anim.MobAnimHelper;
import com.tacticalarmory.gun.GunItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin<T extends LivingEntity> {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void tacticalarmory$applyCustomHumanoidAnims(
            T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
            float netHeadYaw, float headPitch, CallbackInfo ci) {
        HumanoidModel<?> self = (HumanoidModel<?>) (Object) this;
        MobAnimHelper.applyHumanoidPose(entity, self, ageInTicks);

        // Realistic two-handed tactical rifle stance in third-person
        if (entity instanceof Player player && player.getMainHandItem().getItem() instanceof GunItem) {
            self.rightArm.xRot = -1.42F + self.head.xRot * 0.72F;
            self.rightArm.yRot = -0.10F + self.head.yRot;
            self.leftArm.xRot = -1.35F + self.head.xRot * 0.72F;
            self.leftArm.yRot = 0.52F + self.head.yRot;
        }
    }
}
