package com.realballistics.mixin;

import com.realballistics.item.GunItem;
import com.realballistics.trauma.MobTraumaData;
import com.realballistics.trauma.MobTraumaManager;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Injects realistic locational mob trauma animations (head snap back, limping gait, crawling arm pulls,
 * chest-clutching bleed-out tremors, dangling crippled arms) AND player tactical two-handed gun stance!
 */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin<T extends LivingEntity> {
    @Shadow @Final public ModelPart head;
    @Shadow @Final public ModelPart hat;
    @Shadow @Final public ModelPart body;
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;
    @Shadow @Final public ModelPart rightLeg;
    @Shadow @Final public ModelPart leftLeg;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void realballistics$applyAnimations(T entity, float limbSwing, float limbSwingAmount,
                                                float ageInTicks, float netHeadYaw, float headPitch,
                                                CallbackInfo ci) {
        // 1. Tactical two-handed firing/ready stance for players holding guns
        if (entity instanceof Player player && player.getMainHandItem().getItem() instanceof GunItem) {
            float aimPitch = (float) Math.toRadians(headPitch);
            rightArm.xRot = -1.52f + aimPitch * 0.85f;
            rightArm.yRot = -0.08f;
            rightArm.zRot = 0.0f;

            leftArm.xRot = -1.42f + aimPitch * 0.85f;
            leftArm.yRot = 0.58f;
            leftArm.zRot = 0.14f;

            // Subtle breathing torso micro-motion
            float breath = Mth.sin(ageInTicks * 0.09f) * 0.025f;
            body.xRot += breath;
            rightArm.xRot += breath;
            leftArm.xRot += breath;
            return;
        }

        // 2. Realistic locational mob trauma poses
        MobTraumaData t = MobTraumaManager.getClient(entity.getId());
        if (t == null || !t.hasAnyTrauma()) return;

        float phase = t.animPhase;

        // Hit recoil flinch impulse
        if (t.hitRecoilTicks > 0) {
            float flinch = t.hitRecoilTicks / 8.0f;
            body.xRot += t.hitRecoilPitch * flinch;
            body.yRot += t.hitRecoilYaw * flinch;
            head.xRot += t.hitRecoilPitch * 1.4f * flinch;
        }

        // Headshot: head snaps sharply backward!
        if (t.headBendBlend > 0.01f) {
            float snap = t.headshotKilled ? -1.45f : (-1.15f * Math.max(t.headSnapBack, t.headBendBlend * 0.65f));
            head.xRot = Mth.lerp(Math.min(1.0f, t.headBendBlend), head.xRot, snap);
            head.zRot += Mth.sin(ageInTicks * 0.9f) * 0.16f * t.headSnapBack;
        }

        // Chest shot: downed clutching chest with both arms trembling while bleeding out!
        if (t.clutchBlend > 0.02f) {
            float c = t.clutchBlend;
            float tremor = Mth.sin(ageInTicks * 1.35f) * 0.07f;
            float gasp = Mth.sin(ageInTicks * 0.35f) * 0.10f;

            // Both arms crossed tight over chest
            rightArm.xRot = Mth.lerp(c, rightArm.xRot, -1.08f + gasp + tremor);
            rightArm.yRot = Mth.lerp(c, rightArm.yRot, -0.78f);
            rightArm.zRot = Mth.lerp(c, rightArm.zRot, 0.25f);

            leftArm.xRot = Mth.lerp(c, leftArm.xRot, -1.08f + gasp - tremor);
            leftArm.yRot = Mth.lerp(c, leftArm.yRot, 0.78f);
            leftArm.zRot = Mth.lerp(c, leftArm.zRot, -0.25f);

            // Curled agonizing torso & bent legs
            body.xRot = Mth.lerp(c, body.xRot, 0.42f + gasp);
            rightLeg.xRot = Mth.lerp(c, rightLeg.xRot, -0.95f);
            leftLeg.xRot = Mth.lerp(c, leftLeg.xRot, -0.72f);
            head.xRot = Mth.lerp(c, head.xRot, -0.55f + tremor);
        } else if (t.crawlBlend > 0.02f) {
            // Both legs shot -> prone belly crawl with alternating arm pulling!
            float c = t.crawlBlend;
            float pullR = Mth.sin(phase);
            float pullL = Mth.sin(phase + (float) Math.PI);

            rightArm.xRot = Mth.lerp(c, rightArm.xRot, -2.1f + pullR * 0.65f);
            rightArm.zRot = Mth.lerp(c, rightArm.zRot, 0.35f + Math.max(0, pullR) * 0.28f);

            leftArm.xRot = Mth.lerp(c, leftArm.xRot, -2.1f + pullL * 0.65f);
            leftArm.zRot = Mth.lerp(c, leftArm.zRot, -0.35f - Math.max(0, pullL) * 0.28f);

            // Dead/dragged trailing legs splayed flat
            rightLeg.xRot = Mth.lerp(c, rightLeg.xRot, 0.18f);
            rightLeg.zRot = Mth.lerp(c, rightLeg.zRot, 0.18f);
            leftLeg.xRot = Mth.lerp(c, leftLeg.xRot, 0.18f);
            leftLeg.zRot = Mth.lerp(c, leftLeg.zRot, -0.18f);

            // Head lifted straining forward
            head.xRot = Mth.lerp(c, head.xRot, -1.05f + Mth.sin(phase * 0.5f) * 0.08f);
        } else {
            // Single leg crippled -> asymmetric limping gait!
            if (t.limping) {
                float limpCycle = Mth.sin(phase);
                if (t.leftLegCrippled) {
                    leftLeg.xRot = -0.35f + Math.abs(limpCycle) * 0.18f;
                    leftLeg.zRot = -0.22f;
                    body.zRot += 0.18f + limpCycle * 0.10f;
                    head.zRot -= 0.12f;
                }
                if (t.rightLegCrippled) {
                    rightLeg.xRot = -0.35f + Math.abs(limpCycle) * 0.18f;
                    rightLeg.zRot = 0.22f;
                    body.zRot += -0.18f - limpCycle * 0.10f;
                    head.zRot += 0.12f;
                }
                body.xRot += 0.18f; // hunched forward favoring good leg
            }

            // Crippled arms hang limp/useless
            if (t.leftArmCrippled) {
                leftArm.xRot = 0.28f + Mth.sin(ageInTicks * 0.22f) * 0.08f;
                leftArm.zRot = -0.42f;
            }
            if (t.rightArmCrippled) {
                rightArm.xRot = 0.28f + Mth.sin(ageInTicks * 0.24f) * 0.08f;
                rightArm.zRot = 0.42f;
            }
        }

        hat.copyFrom(head);
    }
}
