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

    // Updated overload supporting W/S throttle & brake for crisp controllable pacing!
    public static void step(HasteRunState state, double dt, float steerInput, float throttleInput,
                            boolean jumpPressed, boolean jumpHeld, boolean diveHeld, FeedbackListener feedback) {
        if (!state.active) return;

        if (state.hitstopTicks > 0) {
            state.hitstopTicks--;
            state.animTime += (float) (dt * 0.25);
            return;
        }

        double timeScale = state.hourglassTicks > 0 ? 0.55 : 1.0;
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
        if (state.perfectFlash > 0f) state.perfectFlash = Math.max(0f, state.perfectFlash - (float) (dt * 3.5));
        if (state.cameraShake > 0f) state.cameraShake = Math.max(0f, state.cameraShake - (float) (dt * 5.0));

        if (jumpPressed) {
            state.jumpBufferTicks = 7;
        } else if (state.jumpBufferTicks > 0) {
            state.jumpBufferTicks--;
        }

        if (state.grounded) {
            state.coyoteTicks = 6;
        } else if (state.coyoteTicks > 0) {
            state.coyoteTicks--;
        }

        // Energy drain / regeneration
        if (state.boardActive) {
            state.energy -= 12.0 * dt;
            if (state.energy <= 1.0) {
                state.energy = 0.0;
                state.boardActive = false;
            }
        } else {
            state.energy = Math.min(state.maxEnergy, state.energy + (state.grounded ? 20.0 : 10.0) * dt);
        }

        // Sample smooth terrain directly underneath player
        ShardGenerator.SurfaceSample surf = ShardGenerator.sampleSurface(state, state.posX, state.posZ);
        state.surfaceY = surf.height;
        state.surfaceNormalX = surf.normalX;
        state.surfaceNormalY = surf.normalY;
        state.surfaceNormalZ = surf.normalZ;
        state.onRoad = surf.onRoad;
        state.roadOffset = state.posX - surf.roadCenterX;

        // Smooth, crisp, controllable steering (never twitchy!)
        double steerAccel = (state.grounded ? 30.0 : 20.0) + (state.boardActive ? 8.0 : 0.0);
        state.velX += steerInput * steerAccel * effDt;
        state.velX *= Math.pow(0.035, effDt);
        double maxSideVel = state.boardActive ? 19.0 : 15.0;
        if (state.velX > maxSideVel) state.velX = maxSideVel;
        if (state.velX < -maxSideVel) state.velX = -maxSideVel;

        // Comfortable, exhilarating Haste pacing (blocks/sec * 3.0 = displayed m/s!)
        double baseCruise = state.biome.hasHighway ? 18.5 : 16.0;
        if (throttleInput > 0.1f) baseCruise += 8.0;
        if (throttleInput < -0.1f) baseCruise -= 7.5;
        if (state.overdriveTicks > 0) baseCruise += 14.0;
        if (state.boardActive) baseCruise += 5.5;

        double slopeForward = surf.normalZ * 34.0;
        if (state.grounded) {
            state.velZ += (baseCruise - state.velZ) * 1.8 * effDt;
            if (slopeForward > 0) {
                state.velZ += slopeForward * 1.35 * effDt;
            } else {
                state.velZ += slopeForward * 0.45 * effDt;
            }
            if (!state.onRoad && !state.boardActive) {
                state.velZ *= Math.pow(0.90, effDt);
            }
            state.velZ = Math.max(7.5, Math.min(48.0, state.velZ));
        } else {
            state.velZ = Math.max(8.5, Math.min(54.0, state.velZ + (state.overdriveTicks > 0 ? 10.0 * effDt : 0.0)));
        }

        // Optional crisp hop on ground (Haste uses slopes + dives primarily, hop is a friendly bonus!)
        if (state.jumpBufferTicks > 0 && state.coyoteTicks > 0) {
            state.grounded = false;
            state.coyoteTicks = 0;
            state.jumpBufferTicks = 0;
            double crestBoost = Math.max(0.0, -surf.normalZ * 10.0);
            state.velY = 12.0 + crestBoost + (state.boardActive ? 2.5 : 0.0);
        }

        // Grapple slingshot (G: Hier's Javelin)
        if (state.grappleActive && state.grappleAnchor != null) {
            Vec3 pos = new Vec3(state.posX, state.posY + 1.0, state.posZ);
            Vec3 toAnchor = state.grappleAnchor.subtract(pos);
            double dist = toAnchor.length();
            if (dist < 7.0 || toAnchor.z < -3.0) {
                state.grappleActive = false;
                state.grappleAnchor = null;
                state.velZ = Math.min(54.0, state.velZ + 12.0);
                state.velY = Math.max(state.velY, 7.5);
                state.boostFlashTicks = 12;
                if (feedback != null) feedback.onBoostRing(false);
            } else {
                Vec3 dir = toAnchor.normalize();
                double pull = 48.0 * effDt;
                state.velX += dir.x * pull * 0.55;
                state.velY += dir.y * pull * 0.95;
                state.velZ += dir.z * pull * 0.95;
                state.grounded = false;
            }
        }

        // Dive / Fast-Fall / Flatten (Hold Space or Shift mid-air to nail downslope PERFECT landings!)
        state.diving = !state.grounded && diveHeld;
        if (!state.grounded) {
            double gravity = state.boardActive ? 16.0 : 26.0;
            if (state.diving) {
                gravity = 58.0;
                state.velZ += 7.5 * effDt;
            }
            if (state.hourglassTicks > 0) {
                gravity *= 0.45;
            }
            if (state.boardActive && state.velY < -3.0 && !state.diving) {
                state.velY *= Math.pow(0.28, effDt);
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

        // Soft wide scenic corridor boundary so you can carve freely across hills & road
        ShardGenerator.SurfaceSample newSurf = ShardGenerator.sampleSurface(state, state.posX, state.posZ);
        double maxOffset = state.biome.hasHighway ? 28.0 : 38.0;
        if (state.posX - newSurf.roadCenterX > maxOffset) {
            state.posX = newSurf.roadCenterX + maxOffset;
            state.velX = Math.min(0, state.velX);
        } else if (state.posX - newSurf.roadCenterX < -maxOffset) {
            state.posX = newSurf.roadCenterX - maxOffset;
            state.velX = Math.max(0, state.velX);
        }

        double targetGroundY = newSurf.height;
        if (state.grounded) {
            double heightDrop = prevY - targetGroundY;
            if (heightDrop > 1.2 && state.velZ > 22.0) {
                state.grounded = false;
                state.velY = Math.max(2.5, (targetGroundY - prevY) / Math.max(0.016, effDt) * 0.35);
            } else {
                state.posY = targetGroundY;
            }
        } else if (state.posY <= targetGroundY + 0.12 && state.velY <= 4.0) {
            double impactVy = state.velY;
            state.posY = targetGroundY;
            state.grounded = true;
            state.velY = 0.0;
            state.grappleActive = false;
            state.grappleAnchor = null;

            double speedMag = Math.max(1.0, Math.sqrt(state.velX * state.velX + impactVy * impactVy + state.velZ * state.velZ));
            double dot = (state.velX * newSurf.normalX + impactVy * newSurf.normalY + state.velZ * newSurf.normalZ) / speedMag;
            boolean downslope = newSurf.normalZ > 0.05;

            if (Math.abs(impactVy) > 5.0) {
                if ((downslope && (state.diving || Math.abs(dot) < 0.38)) || Math.abs(dot) < 0.22) {
                    state.combo++;
                    double bonus = 6.0 + Math.min(10.0, state.combo * 1.2);
                    state.velZ = Math.min(52.0, state.velZ + bonus);
                    state.energy = Math.min(state.maxEnergy, state.energy + 22.0);
                    int sparkAdd = 5 + Math.min(15, state.combo);
                    state.sparks += sparkAdd;
                    state.lastSparkBonus = sparkAdd;
                    state.sparkPopupTimer = 40;
                    state.perfectFlash = 0.55f;
                    state.cameraShake = 0.2f;
                    state.hitstopTicks = 1;
                    state.boostFlashTicks = 12;
                    state.showRating("PERFECT!", 0xFFFFDF38, 34, 1.25f);
                    if (feedback != null) feedback.onPerfectLanding(state.combo);
                } else if (Math.abs(dot) < 0.58 || state.boardActive) {
                    state.combo++;
                    state.velZ = Math.min(48.0, state.velZ + 3.0);
                    state.energy = Math.min(state.maxEnergy, state.energy + 10.0);
                    state.showRating("GREAT!", 0xFF47F3FF, 24, 1.08f);
                    if (feedback != null) feedback.onGoodLanding();
                } else {
                    state.combo = 0;
                    state.velZ = Math.max(9.0, state.velZ * 0.78);
                    state.cameraShake = 0.4f;
                    state.showRating("OK", 0xFFFFA84D, 22, 0.95f);
                    if (feedback != null) feedback.onBadLanding();
                }
            }
        }

        // Convert MC blocks/sec to exciting readable Haste m/s display!
        state.speed = Math.sqrt(state.velX * state.velX + state.velZ * state.velZ) * 3.1;
        state.progressZ = state.posZ - state.shardStartZ;

        // Boost rings & Emerald Loops
        List<ShardGenerator.BoostRing> nearbyRings = ShardGenerator.getBoostRings(state, state.progressZ - 8.0, state.progressZ + 12.0);
        for (ShardGenerator.BoostRing ring : nearbyRings) {
            if (state.hitRings.contains(ring.id)) continue;
            double dx = state.posX - ring.x;
            double dy = (state.posY + 1.1) - ring.y;
            double dz = state.posZ - ring.z;
            if (Math.abs(dz) < 3.6 && (dx * dx + dy * dy) <= (ring.radius + 2.4) * (ring.radius + 2.4)) {
                state.hitRings.add(ring.id);
                state.velZ = Math.min(54.0, state.velZ + (ring.isLoop ? 11.0 : 8.5));
                state.energy = Math.min(state.maxEnergy, state.energy + 30.0);
                int gain = ring.isLoop ? 15 : 10;
                state.sparks += gain;
                state.lastSparkBonus = gain;
                state.sparkPopupTimer = 40;
                state.boostFlashTicks = 14;
                state.perfectFlash = 0.45f;
                state.showRating(ring.isLoop ? "LOOP BOOST!" : "BOOST!", ring.isLoop ? 0xFF4BE6C8 : 0xFFFFE138, 28, 1.18f);
                if (feedback != null) feedback.onBoostRing(ring.isLoop);
            }
        }

        // Magnetic Spark pickup
        double pickupRad = state.overdriveTicks > 0 ? 11.0 : 6.0;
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
            state.sparkPopupTimer = 26;
            state.energy = Math.min(state.maxEnergy, state.energy + picked * 2.0);
            if (feedback != null) feedback.onSparkPickup(picked);
        }

        // Forgiving Universal Collapse wall chasing behind player
        state.collapseZ += state.collapseSpeed * effDt;
        double gap = state.progressZ - state.collapseZ;
        if (gap < 34.0) {
            state.collapseWarning = (float) Math.max(0.0, Math.min(1.0, (34.0 - gap) / 34.0));
        } else {
            state.collapseWarning = 0.0f;
        }
        if (gap < 2.0 && state.invulnTicks <= 0) {
            state.hearts = Math.max(0, state.hearts - 1);
            state.invulnTicks = 60;
            state.velZ = Math.max(state.velZ, 24.0);
            state.collapseZ = state.progressZ - 48.0;
            state.cameraShake = 0.55f;
            state.showRating("COLLAPSE HIT!", 0xFFFF3650, 34, 1.15f);
            if (feedback != null) feedback.onDamage();
            if (state.hearts <= 0) {
                state.hearts = state.maxHearts;
                state.resetRun(state.seed + 17L, state.biome, state.shardStartX, state.shardStartY, state.shardStartZ);
                state.showRating("SHARD RESET", 0xFFFF5E5E, 40, 1.15f);
            }
        }

        // Finish Shard Gate!
        if (state.progressZ >= state.shardLength) {
            state.advanceShard();
            if (feedback != null) feedback.onShardClear(state.shardNumber);
        }

        // Gentle, readable camera & player animations
        float targetRoll = steerInput * Math.min(5.0f, 2.2f + (float) (state.speed * 0.015));
        state.cameraRoll += (targetRoll - state.cameraRoll) * (float) Math.min(1.0, dt * 8.0);
        float targetLean = (float) Math.min(30.0, 8.0 + state.speed * 0.14) + (state.diving ? 16.0f : 0.0f);
        state.leanAngle += (targetLean - state.leanAngle) * (float) Math.min(1.0, dt * 10.0);
        float targetBank = steerInput * (state.boardActive ? 22.0f : 14.0f);
        state.bankAngle += (targetBank - state.bankAngle) * (float) Math.min(1.0, dt * 10.0);
        float targetTuck = state.diving ? 1.0f : 0.0f;
        state.tuckAmount += (targetTuck - state.tuckAmount) * (float) Math.min(1.0, dt * 12.0);
        float targetBoard = state.boardActive ? 1.0f : 0.0f;
        state.boardDeploy += (targetBoard - state.boardDeploy) * (float) Math.min(1.0, dt * 14.0);
        state.speedLinesIntensity = (float) Math.max(0.0, Math.min(0.65, (state.speed - 65.0) / 110.0));

        state.updateScarfTrail();
    }

    public static boolean triggerBoard(HasteRunState state, FeedbackListener feedback) {
        if (!state.active) return false;
        if (!state.boardActive && state.energy < 10.0) return false;
        state.boardActive = !state.boardActive;
        if (state.boardActive) {
            state.velZ = Math.min(50.0, state.velZ + 4.5);
            if (!state.grounded && state.velY < 0) state.velY = 2.0;
            state.showRating("COURIER'S BOARD", 0xFF56EEFF, 22, 1.0f);
        }
        if (feedback != null) feedback.onAbilityTrigger("R");
        return true;
    }

    public static boolean triggerGrapple(HasteRunState state, FeedbackListener feedback) {
        if (!state.active || state.grappleCooldown > 0) return false;
        if (state.grappleActive) {
            state.grappleActive = false;
            state.grappleAnchor = null;
            state.velZ = Math.min(54.0, state.velZ + 7.5);
            return true;
        }
        Vec3 anchor = ShardGenerator.findBestGrappleAnchor(state);
        state.grappleAnchor = anchor;
        state.grappleActive = true;
        state.grappleCooldown = state.grappleMaxCooldown;
        state.grounded = false;
        state.velY = Math.max(state.velY, 6.5);
        state.showRating("SLINGSHOT!", 0xFFFFCA3A, 22, 1.05f);
        if (feedback != null) feedback.onAbilityTrigger("G");
        return true;
    }

    public static boolean triggerHourglass(HasteRunState state, FeedbackListener feedback) {
        if (!state.active || state.hourglassCooldown > 0 || state.energy < 20.0) return false;
        state.energy -= 20.0;
        state.hourglassTicks = 64;
        state.hourglassCooldown = state.hourglassMaxCooldown;
        state.velZ = Math.min(50.0, state.velZ + 5.0);
        state.invulnTicks = Math.max(state.invulnTicks, 45);
        state.boostFlashTicks = 12;
        state.showRating("TIME SLOW", 0xFFB066FF, 24, 1.08f);
        if (feedback != null) feedback.onAbilityTrigger("Z");
        return true;
    }

    public static boolean triggerOverdrive(HasteRunState state, FeedbackListener feedback) {
        if (!state.active || state.overdriveCooldown > 0 || state.energy < 24.0) return false;
        state.energy -= 24.0;
        state.overdriveTicks = 56;
        state.overdriveCooldown = state.overdriveMaxCooldown;
        state.velZ = Math.min(56.0, state.velZ + 12.0);
        state.velY = Math.max(state.velY, 9.5);
        state.grounded = false;
        state.cameraShake = 0.28f;
        state.perfectFlash = 0.35f;
        state.boostFlashTicks = 16;
        state.showRating("OVERDRIVE!", 0xFFFF962B, 26, 1.15f);
        if (feedback != null) feedback.onAbilityTrigger("C");
        return true;
    }
}
