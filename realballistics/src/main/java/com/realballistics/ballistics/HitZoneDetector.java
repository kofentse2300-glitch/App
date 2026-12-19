package com.realballistics.ballistics;

import com.realballistics.trauma.MobTraumaData;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Classifies a world-space bullet hit point on a LivingEntity into an anatomical HitZone
 * using the entity's yaw-oriented local coordinate frame.
 */
public final class HitZoneDetector {
    private HitZoneDetector() {}

    public static HitZone classify(LivingEntity target, Vec3 hitPos, MobTraumaData trauma) {
        AABB box = target.getBoundingBox();
        double minY = box.minY;
        double height = Math.max(0.4, box.getYsize());
        double normY = (hitPos.y - minY) / height;

        // Horizontal offset transformed into target's local right/forward frame
        Vec3 center = box.getCenter();
        double dx = hitPos.x - center.x;
        double dz = hitPos.z - center.z;
        float yawRad = (float) Math.toRadians(target.yBodyRot);
        // Entity right vector in Minecraft: (-cos(yaw), 0, -sin(yaw))
        double rightX = -Math.cos(yawRad);
        double rightZ = -Math.sin(yawRad);
        double localRight = dx * rightX + dz * rightZ;
        double halfWidth = Math.max(0.18, box.getXsize() * 0.5);
        double normRight = localRight / halfWidth;

        // If mob is crawling prone or collapsed clutching chest, bias hits realistically
        if (trauma != null && (trauma.crawling || trauma.clutchingChest)) {
            double fwdX = -Math.sin(yawRad);
            double fwdZ = Math.cos(yawRad);
            double localFwd = dx * fwdX + dz * fwdZ;
            if (localFwd > halfWidth * 0.55) {
                return HitZone.HEAD;
            }
            if (localFwd < -halfWidth * 0.45) {
                return normRight < 0 ? HitZone.LEFT_LEG : HitZone.RIGHT_LEG;
            }
            return HitZone.CHEST;
        }

        // Standard upright anatomical proportions
        if (normY >= 0.72) {
            return HitZone.HEAD;
        }
        if (normY < 0.38) {
            return normRight < 0 ? HitZone.LEFT_LEG : HitZone.RIGHT_LEG;
        }
        // Upper torso vs outer arms
        if (Math.abs(normRight) > 0.44) {
            return normRight < 0 ? HitZone.LEFT_ARM : HitZone.RIGHT_ARM;
        }
        return HitZone.CHEST;
    }
}
