package com.toonphysics.core;

/** Runtime cartoon physics & deformation state for any living entity (player or mob). */
public class EntityCartoonState {
    public float scaleY = 1.0F;
    public float scaleYVel = 0.0F;
    public float targetScaleY = 1.0F;

    public int coyoteTicksLeft = 0;
    public int coyoteGulpTicks = 0;
    public boolean coyoteTriggered = false;
    public boolean wasOnGround = true;
    public double lastVy = 0.0;
    public double lastVx = 0.0;
    public double lastVz = 0.0;
    public double prevX = 0.0;
    public double prevY = 0.0;
    public double prevZ = 0.0;
    public boolean hasPrevPos = false;

    public int squashedTicks = 0;       // flattened pancake by mallet/anvil/stomp
    public int selfSquashTicks = 0;     // voluntary Shift+Z pancake dodge
    public int wheelSpinTicks = 0;      // active spinning wheel-of-feet timer
    public float wheelAlpha = 0.0F;     // smoothed 0..1 visibility of wheel blur
    public int peelOutTicks = 0;        // initial sprint peel-out wind-up
    public int skidTicks = 0;           // dramatic skid-stop timer
    public boolean wasSprinting = false;

    // v2.0 break-the-limits cartoon physics!
    public int pinwheelTicks = 0;       // flying end-over-end after mallet home-run / bomb
    public int bounceCharges = 0;       // remaining rubber-ball terrain bounces
    public float spinX = 0.0F;
    public float spinZ = 0.0F;
    public float spinVelX = 0.0F;
    public float spinVelZ = 0.0F;

    public int wallSplatTicks = 0;      // stuck flat against a vertical wall like a sticker!
    public float wallNormalX = 0.0F;
    public float wallNormalZ = 1.0F;

    public int airStompTicks = 0;       // <0 = midair anticipation freeze-tuck, >0 = plummeting missile!
    public int boingChain = 0;          // 1..3 rising chain counter
    public int boingChainWindow = 0;    // ticks after landing to chain the next super-boing
    public int groundCoyoteGrace = 0;   // brief ticks after leaving ground where Z still boings
    public int stompImmunityTicks = 0;  // prevents instant re-bounce weirdness

    public int malletPopTicks = 0;      // pop-out elastic spin timer (12 -> 0)
    public int malletSlamTicks = 0;     // overhead slam timer (12 -> 0, impact at 6)
    public float malletSlamPower = 1.0F;// 1.0 tap .. 2.25 full charge
    public int malletWhackTicks = 0;    // horizontal home-run swing visual (8 -> 0)
    public int rugPullTicks = 0;        // grab & heave pose timer (12 -> 0)
    public int portalCooldown = 0;

    public int boingCooldown = 0;
    public int rugPullCooldown = 0;
    public int slamCooldown = 0;

    public PocketPhysicsMode activePocketMode = PocketPhysicsMode.NORMAL;

    public boolean isPancaked() {
        return squashedTicks > 0 || selfSquashTicks > 0;
    }

    public boolean isSuspended() {
        return coyoteTicksLeft > 0 || coyoteGulpTicks > 0 || airStompTicks < 0;
    }

    public void impulseScale(float deltaVel, float snapTarget) {
        this.scaleYVel += deltaVel;
        if (snapTarget > 0.0F) {
            this.scaleY = CartoonMath.lerp(this.scaleY, snapTarget, 0.62F);
        }
    }

    public void stepSpring(float stiffness, float damping, float dt) {
        float tgt = isPancaked() ? 0.08F : targetScaleY;
        float[] next = CartoonMath.stepSpring(scaleY, scaleYVel, tgt, stiffness, damping, dt);
        this.scaleY = next[0];
        this.scaleYVel = next[1];
    }

    public float lateralScale() {
        float preserve = isPancaked() ? 1.18F : 1.02F;
        return CartoonMath.lateralScaleForVolume(scaleY, preserve);
    }
}
