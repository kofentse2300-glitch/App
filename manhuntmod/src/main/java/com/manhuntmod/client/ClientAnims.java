package com.manhuntmod.client;

import com.manhuntmod.item.MachineGunItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public class ClientAnims {
    private static HumanoidModel.ArmPose gunPose;

    public static HumanoidModel.ArmPose gunArmPose() {
        if (gunPose == null) {
            gunPose = HumanoidModel.ArmPose.create("VALKYRIE_GUN", true, ClientAnims::applyGunArms);
        }
        return gunPose;
    }

    private static void applyGunArms(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        ModelPartPair pair = arm == HumanoidArm.RIGHT
                ? new ModelPartPair(model.rightArm, model.leftArm, 1.0F)
                : new ModelPartPair(model.leftArm, model.rightArm, -1.0F);

        ItemStack stack = entity.getMainHandItem();
        if (!(stack.getItem() instanceof MachineGunItem)) {
            stack = entity.getOffhandItem();
        }
        int rel = MachineGunItem.getReloadTicks(stack);
        if (rel > 0) {
            float prog = 1.0F - (rel / (float) MachineGunItem.RELOAD_DURATION);
            float dip = Mth.sin(prog * (float) Math.PI);
            pair.main().xRot = -1.25F + dip * 0.45F;
            pair.main().yRot = pair.sgn() * -0.25F;
            pair.off().xRot = -1.1F + Mth.sin(prog * (float) Math.PI * 2.0F) * 0.35F;
            pair.off().yRot = pair.sgn() * 0.55F;
            return;
        }

        // Crisp two-handed rifle aim stance
        pair.main().xRot = -1.48F + model.head.xRot * 0.65F;
        pair.main().yRot = model.head.yRot - pair.sgn() * 0.12F;
        pair.off().xRot = -1.35F + model.head.xRot * 0.65F;
        pair.off().yRot = model.head.yRot + pair.sgn() * 0.68F;
    }

    private record ModelPartPair(net.minecraft.client.model.geom.ModelPart main,
                                 net.minecraft.client.model.geom.ModelPart off,
                                 float sgn) {}
}
