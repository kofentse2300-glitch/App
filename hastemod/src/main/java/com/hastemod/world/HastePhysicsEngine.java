package com.hastemod.world;

import com.hastemod.core.HasteRunState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class HastePhysicsEngine {

    public interface FeedbackListener {
        void onPerfectLanding(int combo);
        void onGoodLanding();
        void onBadLanding();
        void onBoostRing(boolean isLoop);
        void onSparkPickup(int count);
        void onDamage();
        void onShardClear(int newShard);
        void onAbilityTrigger(String key);
    }

    public static void step(HasteRunState state, double dt, float steerInput, boolean jumpPressed,
                            boolean jumpHeld, boolean diveHeld, FeedbackListener feedback) {
        if (!state.active) return;

        // Hitstop micro-freeze for Perfect Landings
        if (state.hitstopTicks > 0) {
            state.hitstopTicks--;
            state.animTime += (float) (dt * 0.2);
            return;
        }

        // Wraith's Hourglass time dilation factor
        double timeScale = state.hourglassTicks > 0 ? 0.56 : 1.0;
        double effDt = dt * timeScale;
        state.animTime += (float) effDt;

        // Tick timers
        if (state.invulnTicks > 0) state.invulnTicks--;
        if (state.grappleCooldown > 0) state.grappleCooldown--;
        if (state.hourglassCooldown > 0) state.hourglassCooldown--;
        if (state.overdriveCooldown > 0) state.overdriveCooldown--;
        if (state.hourglassTicks > 0) state.hourglassTicks--;
        if (state.overdriveTicks > 0) state.overdriveTicks--;
        if (state.ratingTimer > 0) state.ratingTimer--;
        if (state.sparkPopupTimer > 0) state.sparkPopupTimer--;
        if (state.boostFlashTicks > 0) state.boostFlashTicks--;
        if (state.shardBannerTicks > 0) state.shardBannerTicks--;
        if (state.perfectFlash > 0f) state.perfectFlash = Math.max(0f, state.perfectFlash - (float) (dt * 3.0));
        if (state.cameraShake > 0f) state.cameraShake = Math.max(0f, state.cameraShake - (float) (dt * 4.5));

        if (jumpPressed) {
            state.jumpBufferTicks = 8;
        } else if (state.jumpBufferTicks > 0) {
            state.jumpBufferTicks--;
        }

        if (state.grounded) {
            state.coyoteTicks = 6;
        } else if (state.coyoteTicks > 0) {
            state.coyoteTicks--;
        }

        // Energy drain/regen
        if (state.boardActive) {
            state.energy -= 16.0 * dt;
            if (state.energy <= 1.0) {
                state.energy = 0.0;
                state.boardActive = false;
            }
        } else {
            state.energy = Math.min(state.maxEnergy, state.energy + (state.grounded ? 18.0 : 9.0) * dt);
        }

        // Surface sampling directly underneath current position
        ShardGenerator.SurfaceSample surf = ShardGenerator.sampleSurface(state, state.posX, state.posZ);
        state.surfaceY = surf.height;
        state.surfaceNormalX = surf.normalX;
        state.surfaceNormalY = surf.normalY;
        state.surfaceNormalZ = surf.normalZ;
        state.onRoad = surf.onRoad;
        state.roadOffset = state.posX - surf.roadCenterX;

        // Forward steering & soft road assist
        double steerAccel = (state.grounded ? 62.0 : 40.0) + (state.boardActive ? 18.0 : 0.0);
        state.velX += steerInput * steerAccel * effDt;
        state.velX *= Math.pow(0.08, effDt); // snappy lateral carving damping

        // Natural forward acceleration + slope gravity conversion
        double baseCruise = state.biome.hasHighway ? 46.0 : 40.0;
        if (state.overdriveTicks > 0) baseCruise += 44.0;
        if (state.boardActive) baseCruise += 12.0;

        // Downhill slope gives huge momentum bonus (nz > 0 means surface slopes downward ahead!)
        double slopeForward = surf.normalZ * 105.0;
        if (state.grounded) {
            if (state.velZ < baseCruise) {
                state.velZ += (baseCruise - state.velZ) * 2.2 * effDt + 12.0 * effDt;
            }
            if (slopeForward > 0) {
                state.velZ += slopeForward * 1.45 * effDt;
            } else {
                // Gentle uphill resistance
                state.velZ += slopeForward * 0.48 * effDt;
            }
            // Off-road slightly softer unless on Hoverboard
            if (!state.onRoad && !state.boardActive) {
                state.velZ *= Math.pow(0.88, effDt);
            }
            state.velZ = Math.max(22.0, Math.min(185.0, state.velZ));
        } else {
            // Air momentum preservation + dive speed build
            state.velZ = Math.max(22.0, Math.min(195.0, state.velZ + (state.overdriveTicks > 0 ? 28.0 * effDt : 0.0)));
        }

        // Jump launch
        if (state.jumpBufferTicks > 0 && state.coyoteTicks > 0) {
            state.grounded = false;
            state.coyoteTicks = 0;
            state.jumpBufferTicks = 0;
            double crestBoost = Math.max(0.0, -surf.normalZ * 26.0);
            state.velY = 17.5 + crestBoost + (state.boardActive ? 4.0 : 0.0);
            state.velZ += 4.5;
        }

        // Grapple slingshot (G: Hier's Javelin)
        if (state.grappleActive && state.grappleAnchor != null) {
            Vec3 pos = new Vec3(state.posX, state.posY + 1.0, state.posZ);
            Vec3 toAnchor = state.grappleAnchor.subtract(pos);
            double dist = toAnchor.length();
            if (dist < 6.0 || toAnchor.z < -4.0) {
                // Slingshot exit burst!
                state.grappleActive = false;
                state.grappleAnchor = null;
                state.velZ = Math.min(200.0, state.velZ + 38.0);
                state.velY = Math.max(state.velY, 10.5);
                state.boostFlashTicks = 14;
                if (feedback != null) feedback.onBoostRing(false);
            } else {
                Vec3 dir = toAnchor.normalize();
                double pull = 128.0 * effDt;
                state.velX += dir.x * pull * 0.7;
                state.velY += dir.y * pull * 1.15;
                state.velZ += dir.z * pull * 1.25;
                state.grounded = false;
            }
        }

        // Fast-fall / Dive / Flatten (Hold Space mid-air or Shift)
        state.diving = !state.grounded && diveHeld;
        if (!state.grounded) {
            double gravity = state.boardActive ? 22.0 : 38.0;
            if (state.diving) {
                gravity = 104.0;
                state.velZ += 16.0 * effDt; // convert dive tuck into forward speed
            }
            if (state.hourglassTicks > 0) {
                gravity *= 0.45;
            }
            if (state.boardActive && state.velY < -4.5 && !state.diving) {
                state.velY *= Math.pow(0.25, effDt);
            }
            state.velY -= gravity * effDt;
        } else {
            state.diving = false;
            state.velY = 0.0;
        }

        // Integrate position
        double prevY = state.posY;
        state.posX += state.velX * effDt;
        state.posY += state.velY * effDt;
        state.posZ += state.velZ * effDt;

        // Soft containment barrier so player stays on the gorgeous clay world instead of voiding infinitely
        ShardGenerator.SurfaceSample newSurf = ShardGenerator.sampleSurface(state, state.posX, state.posZ);
        double maxOffset = state.biome.hasHighway ? 22.0 : 28.0;
        if (state.posX - newSurf.roadCenterX > maxOffset) {
            state.posX = newSurf.roadCenterX + maxOffset;
            state.velX = Math.min(0, state.velX);
        } else if (state.posX - newSurf.roadCenterX < -maxOffset) {
            state.posX = newSurf.roadCenterX - maxOffset;
            state.velX = Math.max(0, state.velX);
        }

        // Smooth continuous terrain collision & Perfect Landing rating!
        double targetGroundY = newSurf.height;
        if (state.grounded) {
            double heightDrop = prevY - targetGroundY;
            if (heightDrop > 1.8 && state.velZ > 48.0) {
                // Naturally launch off steep crests for exhilarating air time!
                state.grounded = false;
                state.velY = Math.max(4.0, (targetGroundY - prevY) / Math.max(0.016, effDt) * 0.4);
            } else {
                state.posY = targetGroundY;
            }
        } else if (state.posY <= targetGroundY + 0.15 && state.velY <= 6.0) {
            // Evaluate landing angle relative to surface slope normal!
            double impactVy = state.velY;
            state.posY = targetGroundY;
            state.grounded = true;
            state.velY = 0.0;
            state.grappleActive = false;
            state.grappleAnchor = null;

            double speedMag = Math.max(1.0, Math.sqrt(state.velX * state.velX + impactVy * impactVy + state.velZ * state.velZ));
            double dot = (state.velX * newSurf.normalX + impactVy * newSurf.normalY + state.velZ * newSurf.normalZ) / speedMag;
            // Landing on a downslope (normalZ > 0) or diving onto a matched slope yields PERFECT!
            boolean downslope = newSurf.normalZ > 0.06;
            boolean flatEnough = Math.abs(dot) < 0.34;

            if (Math.abs(impactVy) > 7.0) {
                if ((downslope && (state.diving || flatEnough)) || Math.abs(dot) < 0.18) {
                    // PERFECT LANDING!
                    state.combo++;
                    double bonus = 14.0 + Math.min(20.0, state.combo * 2.5);
                    state.velZ = Math.min(205.0, state.velZ + bonus);
                    state.energy = Math.min(state.maxEnergy, state.energy + 22.0);
                    int sparkAdd = 5 + Math.min(15, state.combo);
                    state.sparks += sparkAdd;
                    state.lastSparkBonus = sparkAdd;
                    state.sparkPopupTimer = 40;
                    state.perfectFlash = 1.0f;
                    state.cameraShake = 0.35f;
                    state.hitstopTicks = 2;
                    state.boostFlashTicks = 12;
                    state.showRating("PERFECT!", 0xFFFFDF38, 38, 1.35f);
                    if (feedback != null) feedback.onPerfectLanding(state.combo);
                } else if (Math.abs(dot) < 0.56 || state.boardActive) {
                    state.combo++;
                    state.velZ = Math.min(190.0, state.velZ + 6.0);
                    state.energy = Math.min(state.maxEnergy, state.energy + 10.0);
                    state.showRating("GREAT!", 0xFF47F3FF, 28, 1.15f);
                    if (feedback != null) feedback.onGoodLanding();
                } else {
                    state.combo = 0;
                    state.velZ = Math.max(24.0, state.velZ * 0.72);
                    state.cameraShake = 0.7f;
                    state.showRating("SLOPPY", 0xFFFF5E5E, 26, 0.95f);
                    if (feedback != null) feedback.onBadLanding();
                }
            }
        }

        // Convert MC horizontal speed to exciting Haste m/s display readout
        state.speed = Math.sqrt(state.velX * state.velX + state.velZ * state.velZ) * 1.48;
        state.progressZ = state.posZ - state.shardStartZ;

        // Check Boost Rings & Emerald Loops
        List<ShardGenerator.BoostRing> nearbyRings = ShardGenerator.getBoostRings(state, state.progressZ - 8.0, state.progressZ + 12.0);
        for (ShardGenerator.BoostRing ring : nearbyRings) {
            if (state.hitRings.contains(ring.id)) continue;
            double dx = state.posX - ring.x;
            double dy = (state.posY + 1.0) - ring.y;
            double dz = state.posZ - ring.z;
            if (Math.abs(dz) < 3.6 && (dx * dx + dy * dy) <= (ring.radius + 2.2) * (ring.radius + 2.2)) {
                state.hitRings.add(ring.id);
                state.velZ = Math.min(215.0, state.velZ + (ring.isLoop ? 36.0 : 28.0));
                state.energy = Math.min(state.maxEnergy, state.energy + 30.0);
                int gain = ring.isLoop ? 15 : 10;
                state.sparks += gain;
                state.lastSparkBonus = gain;
                state.sparkPopupTimer = 42;
                state.boostFlashTicks = 18;
                state.perfectFlash = 0.85f;
                state.showRating(ring.isLoop ? "LOOP BOOST!" : "BOOST!", ring.isLoop ? 0xFF4BE6C8 : 0xFFFFE138, 32, 1.25f);
                if (feedback != null) feedback.onBoostRing(ring.isLoop);
            }
        }

        // Magnetic Spark pickup
        double pickupRad = state.overdriveTicks > 0 ? 11.0 : 6.2;
        List<ShardGenerator.SparkNode> nearbySparks = ShardGenerator.getSparks(state, state.progressZ - 6.0, state.progressZ + 10.0);
        int picked = 0;
        for (ShardGenerator.SparkNode s : nearbySparks) {
            if (state.collectedSparks.contains(s.id)) continue;
            double dx = state.posX - s.x;
            double dy = (state.posY + 1.1) - s.y;
            double dz = state.posZ - s.z;
            if (dx * dx + dy * dy + dz * dz <= pickupRad * pickupRad) {
                state.collectedSparks.add(s.id);
                picked++;
            }
        }
        if (picked > 0) {
            state.sparks += picked;
            state.lastSparkBonus = picked;
            state.sparkPopupTimer = 28;
            state.energy = Math.min(state.maxEnergy, state.energy + picked * 1.8);
            if (feedback != null) feedback.onSparkPickup(picked);
        }

        // Universal Collapse wall chasing behind player
        state.collapseZ += state.collapseSpeed * effDt;
        double gap = state.progressZ - state.collapseZ;
        if (gap < 36.0) {
            state.collapseWarning = (float) Math.max(0.0, Math.min(1.0, (36.0 - gap) / 36.0));
        } else {
            state.collapseWarning = 0.0f;
        }
        if (gap < 2.0 && state.invulnTicks <= 0) {
            state.hearts = Math.max(0, state.hearts - 1);
            state.invulnTicks = 60;
            state.velZ = Math.max(state.velZ, 68.0);
            state.collapseZ = state.progressZ - 42.0;
            state.cameraShake = 1.0f;
            state.showRating("COLLAPSE HIT!", 0xFFFF3650, 38, 1.2f);
            if (feedback != null) feedback.onDamage();
            if (state.hearts <= 0) {
                state.hearts = state.maxHearts;
                state.sparks = Math.max(0, state.sparks / 2);
                state.resetRun(state.seed + 17L, state.biome, state.shardStartX, state.shardStartY, state.shardStartZ);
                state.showRating("SHARD RESET", 0xFFFF5E5E, 44, 1.2f);
            }
        }

        // Finish Shard Gate!
        if (state.progressZ >= state.shardLength) {
            state.advanceShard();
            if (feedback != null) feedback.onShardClear(state.shardNumber);
        }

        // Smooth animation interpolation targets
        float targetRoll = steerInput * Math.min(14.0f, 5.0f + (float) (state.speed * 0.045));
        state.cameraRoll += (targetRoll - state.cameraRoll) * (float) Math.min(1.0, dt * 9.0);
        float targetLean = (float) Math.min(40.0, 10.0 + state.speed * 0.16) + (state.diving ? 20.0f : 0.0f);
        state.leanAngle += (targetLean - state.leanAngle) * (float) Math.min(1.0, dt * 10.0);
        float targetBank = steerInput * (state.boardActive ? 28.0f : 18.0f);
        state.bankAngle += (targetBank - state.bankAngle) * (float) Math.min(1.0, dt * 10.0);
        float targetTuck = state.diving ? 1.0f : 0.0f;
        state.tuckAmount += (targetTuck - state.tuckAmount) * (float) Math.min(1.0, dt * 12.0);
        float targetBoard = state.boardActive ? 1.0f : 0.0f;
        state.boardDeploy += (targetBoard - state.boardDeploy) * (float) Math.min(1.0, dt * 14.0);
        state.speedLinesIntensity = (float) Math.max(0.0, Math.min(1.0, (state.speed - 45.0) / 135.0));

        state.updateScarfTrail();
    }

    // Key R: Courier's Board (Hoverboard toggle)
    public static boolean triggerBoard(HasteRunState state, FeedbackListener feedback) {
        if (!state.active) return false;
        if (!state.boardActive && state.energy < 10.0) return false;
        state.boardActive = !state.boardActive;
        if (state.boardActive) {
            state.velZ = Math.min(195.0, state.velZ + 10.0);
            if (!state.grounded && state.velY < 0) state.velY = 2.5;
            state.showRating("COURIER'S BOARD", 0xFF56EEFF, 22, 1.05f);
        }
        if (feedback != null) feedback.onAbilityTrigger("R");
        return true;
    }

    // Key G: Hier's Javelin (Grapple Slingshot)
    public static boolean triggerGrapple(HasteRunState state, FeedbackListener feedback) {
        if (!state.active || state.grappleCooldown > 0) return false;
        if (state.grappleActive) {
            state.grappleActive = false;
            state.grappleAnchor = null;
            state.velZ = Math.min(210.0, state.velZ + 22.0);
            return true;
        }
        Vec3 anchor = ShardGenerator.findBestGrappleAnchor(state);
        state.grappleAnchor = anchor;
        state.grappleActive = true;
        state.grappleCooldown = state.grappleMaxCooldown;
        state.grounded = false;
        state.velY = Math.max(state.velY, 8.0);
        state.showRating("SLINGSHOT!", 0xFFFFCA3A, 22, 1.1f);
        if (feedback != null) feedback.onAbilityTrigger("G");
        return true;
    }

    // Key Z: Wraith's Hourglass (Time Slow + Blink Surge)
    public static boolean triggerHourglass(HasteRunState state, FeedbackListener feedback) {
        if (!state.active || state.hourglassCooldown > 0 || state.energy < 20.0) return false;
        state.energy -= 20.0;
        state.hourglassTicks = 64;
        state.hourglassCooldown = state.hourglassMaxCooldown;
        state.velZ = Math.min(200.0, state.velZ + 20.0);
        state.invulnTicks = Math.max(state.invulnTicks, 45);
        state.boostFlashTicks = 14;
        state.showRating("TIME SLOW", 0xFFB066FF, 26, 1.15f);
        if (feedback != null) feedback.onAbilityTrigger("Z");
        return true;
    }

    // Key C: Sage's Overdrive (Massive Boost Surge + Vertical Lift)
    public static boolean triggerOverdrive(HasteRunState state, FeedbackListener feedback) {
        if (!state.active || state.overdriveCooldown > 0 || state.energy < 24.0) return false;
        state.energy -= 24.0;
        state.overdriveTicks = 56;
        state.overdriveCooldown = state.overdriveMaxCooldown;
        state.velZ = Math.min(220.0, state.velZ + 38.0);
        state.velY = Math.max(state.velY, 14.0);
        state.grounded = false;
        state.cameraShake = 0.45f;
        state.perfectFlash = 0.65f;
        state.boostFlashTicks = 20;
        state.showRating("OVERDRIVE!", 0xFFFF962B, 28, 1.25f);
        if (feedback != null) feedback.onAbilityTrigger("C");
        return true;
    }
}
