package com.toonphysics.core;

/**
 * Runtime cartoon physics & deformation state for any living entity (player or mob).
 */
public class EntityCartoonState {
    public float scaleY = 1.0F;
    public float scaleYVel = 0.0F;
    public float targetScaleY = 1.0F;

    public int coyoteTicksLeft = 0;
    public int coyoteGulpTicks = 0;
    public boolean coyoteTriggered = false;
    public boolean wasOnGround = true;
    public double lastVy = 0.0;

    public int squashedTicks = 0;       // flattened pancake by mallet/anvil/bomb
    public int selfSquashTicks = 0;     // voluntary sneak+Z dodge pancake
    public int wheelSpinTicks = 0;      // active spinning wheel-of-feet timer
    public float wheelAlpha = 0.0F;     // smoothed 0..1 visibility of wheel blur
    public int peelOutTicks = 0;        // initial sprint wind-up burst
    public boolean wasSprinting = false;

    public int malletPopTicks = 0;      // pop-out bounce animation timer (12 -> 0)
    public int malletSlamTicks = 0;     // wind-up + slam animation (14 -> 0, impact at 6)
    public int rugPullTicks = 0;        // grab & heave pose timer (12 -> 0)
    public int portalCooldown = 0;      // brief debounce ticks after crossing a painted tunnel

    public int boingCooldown = 0;
    public int rugPullCooldown = 0;
    public int slamCooldown = 0;

    public PocketPhysicsMode activePocketMode = PocketPhysicsMode.NORMAL;

    public boolean isPancaked() {
        return squashedTicks > 0 || selfSquashTicks > 0;
    }

    public boolean isSuspended() {
        return coyoteTicksLeft > 0 || coyoteGulpTicks > 0;
    }

    public void impulseScale(float deltaVel, float snapTarget) {
        this.scaleYVel += deltaVel;
        if (snapTarget > 0.0F) {
            this.scaleY = CartoonMath.lerp(this.scaleY, snapTarget, 0.55F);
        }
    }

    public void stepSpring(float stiffness, float damping, float dt) {
        float tgt = isPancaked() ? 0.14F : targetScaleY;
        float[] next = CartoonMath.stepSpring(scaleY, scaleYVel, tgt, stiffness, damping, dt);
        this.scaleY = next[0];
        this.scaleYVel = next[1];
    }

    public float lateralScale() {
        float preserve = isPancaked() ? 1.05F : 0.92F;
        return CartoonMath.lateralScaleForVolume(scaleY, preserve);
    }
}
