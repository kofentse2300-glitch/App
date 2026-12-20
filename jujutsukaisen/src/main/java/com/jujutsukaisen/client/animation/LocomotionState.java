package com.jujutsukaisen.client.animation;

/**
 * Pure locomotion state machine driving smooth PlayerAnimator transitions.
 * Decoupled from Minecraft entity classes so state transitions can be deterministically unit-tested.
 */
public enum LocomotionState {
    NONE(null, 4),
    IDLE("idle_stance", 6),
    WALK("walk_natural", 5),
    SPRINT("sprint_anime", 4),
    JUMP("jump_tuck", 3),
    FALL("fall_aerial", 4),
    LAND("land_roll", 2);

    private final String animationName;
    private final int fadeTicks;

    LocomotionState(String animationName, int fadeTicks) {
        this.animationName = animationName;
        this.fadeTicks = fadeTicks;
    }

    public String getAnimationName() {
        return animationName;
    }

    public int getFadeTicks() {
        return fadeTicks;
    }

    public static final double WALK_SPEED_THRESHOLD = 0.03;
    public static final double SPRINT_SPEED_THRESHOLD = 0.16;
    public static final int LAND_RECOVERY_TICKS = 9;

    public static final class Tracker {
        private LocomotionState current = NONE;
        private boolean wasOnGround = true;
        private double peakFallSpeed = 0.0;
        private int landRecoveryTicks = 0;

        public LocomotionState getCurrent() {
            return current;
        }

        public int getLandRecoveryTicks() {
            return landRecoveryTicks;
        }

        /**
         * Updates the locomotion state machine from sampled player kinematics.
         *
         * @return the next locomotion state
         */
        public LocomotionState update(boolean onGround, boolean sprinting, double horizSpeed,
                                      double verticalVel, boolean inWater, boolean flying,
                                      boolean riding, boolean sleeping, boolean cutsceneActive) {
            if (sleeping || riding || flying || inWater || cutsceneActive) {
                landRecoveryTicks = 0;
                wasOnGround = onGround;
                peakFallSpeed = 0.0;
                current = NONE;
                return current;
            }

            if (!onGround) {
                landRecoveryTicks = 0;
                if (verticalVel < peakFallSpeed) {
                    peakFallSpeed = verticalVel;
                }
                wasOnGround = false;
                current = verticalVel > 0.05 ? JUMP : FALL;
                return current;
            }

            // Just landed from a meaningful fall -> play cushioned crouch-roll recovery
            if (!wasOnGround && peakFallSpeed < -0.28) {
                landRecoveryTicks = LAND_RECOVERY_TICKS;
            }
            wasOnGround = true;
            peakFallSpeed = 0.0;

            if (landRecoveryTicks > 0) {
                landRecoveryTicks--;
                // Cancel landing hold early if actively sprinting away
                if (sprinting && horizSpeed > SPRINT_SPEED_THRESHOLD && landRecoveryTicks < LAND_RECOVERY_TICKS - 4) {
                    landRecoveryTicks = 0;
                } else {
                    current = LAND;
                    return current;
                }
            }

            if (sprinting || horizSpeed > SPRINT_SPEED_THRESHOLD) {
                current = SPRINT;
            } else if (horizSpeed > WALK_SPEED_THRESHOLD) {
                current = WALK;
            } else {
                current = IDLE;
            }
            return current;
        }

        public void reset() {
            current = NONE;
            wasOnGround = true;
            peakFallSpeed = 0.0;
            landRecoveryTicks = 0;
        }
    }
}
