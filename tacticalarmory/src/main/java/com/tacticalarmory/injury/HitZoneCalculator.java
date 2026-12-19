package com.tacticalarmory.injury;

public final class HitZoneCalculator {
    private HitZoneCalculator() {}

    /**
     * Classifies a projectile impact point into an anatomical limb zone relative to the target's body orientation.
     *
     * @param hitX          impact world X
     * @param hitY          impact world Y
     * @param hitZ          impact world Z
     * @param entityX       target center X
     * @param entityMinY    target feet Y
     * @param entityZ       target center Z
     * @param entityWidth   target bounding box width
     * @param entityHeight  target bounding box height
     * @param bodyYawDeg    target facing yaw in degrees (Minecraft convention: 0 = +Z, 90 = -X)
     * @param crawling      if true, target is prone/crawling so vertical bounds shift
     */
    public static HitZone classify(
            double hitX, double hitY, double hitZ,
            double entityX, double entityMinY, double entityZ,
            double entityWidth, double entityHeight,
            float bodyYawDeg, boolean crawling) {

        double relY = (hitY - entityMinY) / Math.max(0.2, entityHeight);
        double dx = hitX - entityX;
        double dz = hitZ - entityZ;

        // Right-hand lateral axis perpendicular to entity facing direction
        double yawRad = Math.toRadians(bodyYawDeg);
        double forwardX = -Math.sin(yawRad);
        double forwardZ = Math.cos(yawRad);
        // Right vector = cross(up, forward) flipped to Minecraft viewer right (-forwardZ, forwardX)
        double rightX = -forwardZ;
        double rightZ = forwardX;
        double lateral = dx * rightX + dz * rightZ;
        double halfWidth = Math.max(0.2, entityWidth * 0.5);
        double lateralNorm = lateral / halfWidth;

        if (crawling) {
            double forwardDot = dx * forwardX + dz * forwardZ;
            if (forwardDot > entityWidth * 0.25) return HitZone.HEAD;
            if (forwardDot < -entityWidth * 0.2) return lateralNorm < 0 ? HitZone.LEFT_LEG : HitZone.RIGHT_LEG;
            if (Math.abs(lateralNorm) > 0.45) return lateralNorm < 0 ? HitZone.LEFT_ARM : HitZone.RIGHT_ARM;
            return HitZone.CHEST;
        }

        // Standing / limping humanoid proportions
        if (relY >= 0.76) {
            return HitZone.HEAD;
        }
        if (relY < 0.40) {
            return lateralNorm < 0 ? HitZone.LEFT_LEG : HitZone.RIGHT_LEG;
        }
        // Upper torso band (0.40..0.76): outer bands hit left/right arm
        if (Math.abs(lateralNorm) >= 0.44) {
            return lateralNorm < 0 ? HitZone.LEFT_ARM : HitZone.RIGHT_ARM;
        }
        return HitZone.CHEST;
    }
}
