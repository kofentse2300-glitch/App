package com.blockbody.client;

import com.blockbody.body.BodyAccess;
import com.blockbody.body.BodySlot;
import com.blockbody.body.BodyState;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientBodyManager {
    private static final Map<Integer, Float> PREV_ROLL = new ConcurrentHashMap<>();
    private static final Map<Integer, Float> CURR_ROLL = new ConcurrentHashMap<>();

    // Snapshot to restore ModelPart state cleanly after rendering
    private static boolean savedValid = false;
    private static boolean sBody, sJacket, sRArm, sRSleeve, sLArm, sLSleeve, sRLeg, sRPants, sLLeg, sLPants;
    private static float sHeadY, sHeadZ, sHeadXRot, sHatY, sHatZ, sHatXRot;
    private static float sBodyY, sRArmY, sLArmY;

    private ClientBodyManager() {}

    public static void tickPlayerRoll(Player player) {
        BodyState state = BodyAccess.get(player);
        int id = player.getId();
        float curr = CURR_ROLL.getOrDefault(id, 0.0f);
        PREV_ROLL.put(id, curr);

        if (state.isJustRollingHead()) {
            double dx = player.getX() - player.xo;
            double dz = player.getZ() - player.zo;
            double horiz = Math.hypot(dx, dz);
            if (horiz > 0.004) {
                // Determine forward vs backward dot product relative to body yaw
                float yawRad = player.yBodyRot * Mth.DEG_TO_RAD;
                double lookX = -Math.sin(yawRad);
                double lookZ = Math.cos(yawRad);
                double sign = (dx * lookX + dz * lookZ) >= 0 ? 1.0 : -1.0;
                curr += (float) (sign * horiz * 4.2);
                CURR_ROLL.put(id, curr);
            }
        } else {
            CURR_ROLL.put(id, 0.0f);
            PREV_ROLL.put(id, 0.0f);
        }
    }

    public static float getRollAngle(int entityId, float partialTick) {
        float prev = PREV_ROLL.getOrDefault(entityId, 0.0f);
        float curr = CURR_ROLL.getOrDefault(entityId, 0.0f);
        return Mth.lerp(partialTick, prev, curr);
    }

    public static boolean beforeModelRender(LivingEntity entity, EntityModel<?> rawModel, float partialTicks) {
        if (!(entity instanceof Player player) || !(rawModel instanceof PlayerModel<?> model)) {
            return false;
        }
        BodyState state = BodyAccess.get(player);

        // Save original visibility & offsets
        sBody = model.body.visible;
        sJacket = model.jacket.visible;
        sRArm = model.rightArm.visible;
        sRSleeve = model.rightSleeve.visible;
        sLArm = model.leftArm.visible;
        sLSleeve = model.leftSleeve.visible;
        sRLeg = model.rightLeg.visible;
        sRPants = model.rightPants.visible;
        sLLeg = model.leftLeg.visible;
        sLPants = model.leftPants.visible;

        sHeadY = model.head.y;
        sHeadZ = model.head.z;
        sHeadXRot = model.head.xRot;
        sHatY = model.hat.y;
        sHatZ = model.hat.z;
        sHatXRot = model.hat.xRot;
        sBodyY = model.body.y;
        sRArmY = model.rightArm.y;
        sLArmY = model.leftArm.y;
        savedValid = true;

        // Always hide vanilla skin torso/arms/legs (either missing or rendered as 3D blocks by BlockBodyRenderLayer)
        model.body.visible = false;
        model.jacket.visible = false;
        model.rightArm.visible = false;
        model.rightSleeve.visible = false;
        model.leftArm.visible = false;
        model.leftSleeve.visible = false;
        model.rightLeg.visible = false;
        model.rightPants.visible = false;
        model.leftLeg.visible = false;
        model.leftPants.visible = false;

        boolean hasTorso = state.hasTorso();
        boolean hasLegs = state.hasAnyLeg();

        if (!hasTorso && !hasLegs) {
            // Rolling Head on ground!
            float roll = getRollAngle(player.getId(), partialTicks);
            float cornerLift = 0.8f * Math.abs(Mth.sin(roll * 2.0f));
            float pivotY = 20.0f - cornerLift + 4.0f * Mth.cos(roll);
            float pivotZ = 4.0f * Mth.sin(roll);

            applyHeadPose(model.head, pivotY, pivotZ, roll);
            applyHeadPose(model.hat, pivotY, pivotZ, roll);

            // If player somehow put an arm without torso/legs, lower arms slightly near head
            model.rightArm.y = sRArmY + 18.0f;
            model.leftArm.y = sLArmY + 18.0f;
        } else if (hasTorso && !hasLegs) {
            // Torso sitting directly on ground (12px lower)
            model.body.y = sBodyY + 12.0f;
            model.rightArm.y = sRArmY + 12.0f;
            model.leftArm.y = sLArmY + 12.0f;
            model.head.y = sHeadY + 12.0f;
            model.hat.y = sHatY + 12.0f;
        } else if (!hasTorso && hasLegs) {
            // Head sitting directly on legs (12px lower)
            model.head.y = sHeadY + 12.0f;
            model.hat.y = sHatY + 12.0f;
            model.rightArm.y = sRArmY + 10.0f;
            model.leftArm.y = sLArmY + 10.0f;
        }

        // Sync outer sleeve/jacket/pants positions if anything queries them
        model.jacket.copyFrom(model.body);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);

        return true;
    }

    private static void applyHeadPose(ModelPart part, float y, float z, float xRot) {
        part.y = y;
        part.z = z;
        part.xRot = xRot;
    }

    public static void afterModelRender(EntityModel<?> rawModel) {
        if (!savedValid || !(rawModel instanceof PlayerModel<?> model)) {
            return;
        }
        model.body.visible = sBody;
        model.jacket.visible = sJacket;
        model.rightArm.visible = sRArm;
        model.rightSleeve.visible = sRSleeve;
        model.leftArm.visible = sLArm;
        model.leftSleeve.visible = sLSleeve;
        model.rightLeg.visible = sRLeg;
        model.rightPants.visible = sRPants;
        model.leftLeg.visible = sLLeg;
        model.leftPants.visible = sLPants;

        model.head.y = sHeadY;
        model.head.z = sHeadZ;
        model.head.xRot = sHeadXRot;
        model.hat.y = sHatY;
        model.hat.z = sHatZ;
        model.hat.xRot = sHatXRot;
        model.body.y = sBodyY;
        model.rightArm.y = sRArmY;
        model.leftArm.y = sLArmY;
        savedValid = false;
    }

    public static BodySlot getArmBodySlot(Player player, HumanoidArm arm) {
        boolean rightIsMain = player.getMainArm() == HumanoidArm.RIGHT;
        if (arm == HumanoidArm.RIGHT) {
            return rightIsMain ? BodySlot.MAIN_ARM : BodySlot.OFF_ARM;
        } else {
            return rightIsMain ? BodySlot.OFF_ARM : BodySlot.MAIN_ARM;
        }
    }
}
