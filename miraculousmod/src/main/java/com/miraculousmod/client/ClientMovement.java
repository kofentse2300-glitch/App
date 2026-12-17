package com.miraculousmod.client;

import com.miraculousmod.core.MiraculousType;
import com.miraculousmod.core.PlayerMiraculousState;
import com.miraculousmod.network.C2SAbilityPacket;
import com.miraculousmod.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Smooth client-authoritative traversal for all 8 Miraculouses (zero server velocity rubber-banding!).
 * Includes:
 *  - Ladybug true Spider-Man pendulum sky-swinging (hold R — works with NO buildings via virtual sky anchor!)
 *  - Queen Bee crisp Spinning Top tether zip-swing (hold R — works with NO buildings!)
 *  - Universal 360-degree air-jump flips (tap Space midair)
 *  - Cat Noir & Ladybug rooftop wall-climb & wall-kick backflips
 *  - Queen Bee / Hawk Moth / Mayura smooth hold-Space hover & flight
 *  - Rena Rouge agile glide
 *  - Cat Noir baton-copter slow descent during Z
 *  - Carapace fast smooth Shield-Surf while crouching
 *  - Ryuko free 3D Wind Dragon flight & surging Water Dragon wave-rush
 */
public final class ClientMovement {
    private static boolean wasJumpDown = false;
    private static boolean wasRDown = false;
    private static int swingTicks = 0;
    private static int wallKickCd = 0;
    private static int aloftHeartbeat = 0;

    public static void reset() {
        wasJumpDown = false;
        wasRDown = false;
        swingTicks = 0;
        wallKickCd = 0;
        aloftHeartbeat = 0;
        ClientState.swingActive = false;
        ClientState.localAirJumps = 0;
    }

    public static void tick(Minecraft mc, LocalPlayer player) {
        MiraculousType type = ClientState.activeType;
        if (type == null || ClientState.isFullTransformCutscene() || player.isPassenger()) {
            if (ClientState.swingActive) cancelSwingSilent();
            wasJumpDown = mc.options.keyJump.isDown();
            wasRDown = ModKeyMappings.ABILITY_R.isDown();
            ClientState.smoothSpeedFov = Mth.lerp(0.15f, ClientState.smoothSpeedFov, 0f);
            return;
        }

        if (wallKickCd > 0) wallKickCd--;
        if (player.onGround()) {
            ClientState.localAirJumps = 0;
            ClientState.hoverTicks = Math.min(120, ClientState.hoverTicks + 6);
        }

        boolean screenOpen = mc.screen != null;
        boolean jumpDown = !screenOpen && mc.options.keyJump.isDown();
        boolean jumpPressed = jumpDown && !wasJumpDown;
        boolean rDown = !screenOpen && ModKeyMappings.ABILITY_R.isDown();
        boolean rPressed = rDown && !wasRDown;

        Vec3 look = player.getLookAngle().normalize();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        if (flat.lengthSqr() < 1e-4) flat = new Vec3(0, 0, 1);
        else flat = flat.normalize();
        Vec3 right = new Vec3(-flat.z, 0, flat.x);

        // --- 1. Handle R key: hold-R Spider-Man sky-swing for Ladybug & Queen Bee ---
        if (type == MiraculousType.LADYBUG || type == MiraculousType.BEE) {
            // Drain click queue so stale taps don't double-fire
            while (!screenOpen && ModKeyMappings.ABILITY_R.consumeClick()) {}
            if (rPressed && !ClientState.swingActive && ClientState.swingCooldownLocal <= 0 && ClientState.cdR <= 0) {
                if (hasEnemyInCrosshair(player, 24.0, 0.94)) {
                    // Direct enemy yank / zip-strike when aiming straight at a mob
                    ModNetwork.sendToServer(new C2SAbilityPacket(C2SAbilityPacket.SLOT_R));
                } else {
                    startSkySwing(player, type, look, flat);
                }
            }
            if (ClientState.swingActive) {
                if (!rDown || jumpPressed || screenOpen) {
                    releaseSkySwing(player, type, flat, jumpPressed);
                    jumpPressed = false; // Consumed by web-zip launch flip!
                } else {
                    tickSkySwing(player, type, flat, right);
                }
            }
        } else {
            if (ClientState.swingActive) cancelSwingSilent();
            while (!screenOpen && ModKeyMappings.ABILITY_R.consumeClick()) {
                ModNetwork.sendToServer(new C2SAbilityPacket(C2SAbilityPacket.SLOT_R));
            }
        }

        // --- 2. Ryuko Elemental Body Forms (Wind = free 3D flight, Water = tidal-wave surge) ---
        if (type == MiraculousType.DRAGON) {
            if (ClientState.hasFlag(PlayerMiraculousState.FLAG_WIND_FORM)) {
                double speed = 1.18;
                Vec3 desired = look.scale(player.input.forwardImpulse >= 0 ? speed : -speed * 0.5)
                    .add(right.scale(-player.input.leftImpulse * 0.72));
                if (jumpDown) desired = desired.add(0, 0.52, 0);
                else if (player.isCrouching()) desired = desired.add(0, -0.48, 0);
                else desired = desired.add(0, 0.04, 0); // subtle buoyancy
                if (player.input.forwardImpulse == 0 && player.input.leftImpulse == 0 && !jumpDown && !player.isCrouching()) {
                    desired = new Vec3(0, 0.05, 0);
                }
                player.setDeltaMovement(lerpVec(player.getDeltaMovement(), desired, 0.36));
                player.fallDistance = 0f;
                sendAloftHeartbeat();
            } else if (ClientState.hasFlag(PlayerMiraculousState.FLAG_WATER_FORM)) {
                double fwd = player.input.forwardImpulse != 0 ? Math.signum(player.input.forwardImpulse) : 1.0;
                Vec3 desiredHoriz = flat.scale(fwd * 1.12).add(right.scale(-player.input.leftImpulse * 0.6));
                Vec3 cur = player.getDeltaMovement();
                double vy = player.isInWater() ? 0.24 : (player.onGround() ? 0.02 : Math.max(cur.y - 0.04, -0.18));
                player.setDeltaMovement(Mth.lerp(0.38, cur.x, desiredHoriz.x), vy, Mth.lerp(0.38, cur.z, desiredHoriz.z));
                player.fallDistance = 0f;
            }
        }

        // --- 3. Wall-run / wall-climb (Cat Noir & Ladybug) ---
        if (!ClientState.swingActive && !player.onGround() && player.horizontalCollision
            && (type == MiraculousType.CAT || type == MiraculousType.LADYBUG)
            && player.input.forwardImpulse > 0) {
            double climbVy = type == MiraculousType.CAT ? 0.32 : 0.25;
            Vec3 cur = player.getDeltaMovement();
            player.setDeltaMovement(cur.x, Math.max(cur.y, climbVy), cur.z);
            player.fallDistance = 0f;
            sendAloftHeartbeat();
        }

        // --- 4. Wall-kick backflip & Universal 360-degree air-jump flip ---
        if (jumpPressed && !player.onGround() && !player.isInWater() && !ClientState.swingActive
            && !ClientState.hasFlag(PlayerMiraculousState.FLAG_WIND_FORM)) {
            if (player.horizontalCollision && wallKickCd <= 0
                && (type == MiraculousType.CAT || type == MiraculousType.LADYBUG)) {
                wallKickCd = 8;
                ClientState.localAirJumps = Math.max(0, ClientState.localAirJumps - 1);
                player.setDeltaMovement(flat.scale(-0.82).add(0, 0.80, 0));
                player.fallDistance = 0f;
                MiraculousPlayerAnimator.playAction(player, type.getFlipAnim(), 1);
                ModNetwork.sendToServer(new C2SAbilityPacket(C2SAbilityPacket.ACTION_WALL_KICK));
            } else if (ClientState.localAirJumps < type.getMaxAirJumps()) {
                ClientState.localAirJumps++;
                Vec3 cur = player.getDeltaMovement();
                Vec3 boost = Vec3.ZERO;
                if (player.input.forwardImpulse != 0 || player.input.leftImpulse != 0) {
                    boost = flat.scale(player.input.forwardImpulse * 0.28)
                        .add(right.scale(-player.input.leftImpulse * 0.22));
                }
                double vy = type.getBonusJumpVelocity();
                player.setDeltaMovement(cur.x * 0.85 + boost.x, vy, cur.z * 0.85 + boost.z);
                player.fallDistance = 0f;
                MiraculousPlayerAnimator.playAction(player, type.getFlipAnim(), 1);
                ModNetwork.sendToServer(new C2SAbilityPacket(C2SAbilityPacket.ACTION_AIR_JUMP));
            }
        }

        // --- 5. Smooth midair hover / glide (Bee, Butterfly, Peacock, Fox, Cat baton-copter) ---
        if (jumpDown && !jumpPressed && !player.onGround() && !player.isInWater() && !ClientState.swingActive
            && !ClientState.hasFlag(PlayerMiraculousState.FLAG_WIND_FORM)) {
            Vec3 cur = player.getDeltaMovement();
            if (type == MiraculousType.BEE || type == MiraculousType.BUTTERFLY || type == MiraculousType.PEACOCK) {
                if (ClientState.hoverTicks > 0 && cur.y < 0.20) {
                    ClientState.hoverTicks--;
                    double targetVy = type == MiraculousType.BUTTERFLY ? 0.14 : (type == MiraculousType.PEACOCK ? 0.10 : 0.08);
                    double airSpeed = type == MiraculousType.BEE ? 0.68 : 0.60;
                    Vec3 wish = flat.scale(player.input.forwardImpulse * airSpeed)
                        .add(right.scale(-player.input.leftImpulse * airSpeed * 0.85));
                    player.setDeltaMovement(
                        Mth.lerp(0.22, cur.x, wish.x),
                        Mth.lerp(0.28, cur.y, targetVy),
                        Mth.lerp(0.22, cur.z, wish.z)
                    );
                    player.fallDistance = 0f;
                    sendAloftHeartbeat();
                } else if (type == MiraculousType.PEACOCK && cur.y < -0.09) {
                    player.setDeltaMovement(cur.x, -0.09, cur.z);
                    player.fallDistance = 0f;
                    sendAloftHeartbeat();
                }
            } else if (type == MiraculousType.FOX && cur.y < -0.10) {
                Vec3 glide = flat.scale(Math.max(0f, player.input.forwardImpulse) * 0.032);
                player.setDeltaMovement(cur.x + glide.x, -0.10, cur.z + glide.z);
                player.fallDistance = 0f;
                sendAloftHeartbeat();
            } else if (type == MiraculousType.CAT && ClientState.hasFlag(PlayerMiraculousState.FLAG_BATON_SPIN) && cur.y < -0.09) {
                player.setDeltaMovement(cur.x, -0.09, cur.z);
                player.fallDistance = 0f;
                sendAloftHeartbeat();
            }
        }

        // --- 6. Carapace smooth high-speed Shield-Surf ---
        if (type == MiraculousType.TURTLE && player.onGround()
            && (player.isCrouching() || ClientState.hasFlag(PlayerMiraculousState.FLAG_SHIELD_SURF))
            && player.input.forwardImpulse > 0) {
            Vec3 cur = player.getDeltaMovement();
            Vec3 target = flat.scale(0.82).add(right.scale(-player.input.leftImpulse * 0.35));
            player.setDeltaMovement(Mth.lerp(0.28, cur.x, target.x), cur.y, Mth.lerp(0.28, cur.z, target.z));
        }

        // --- 7. Smooth dynamic speed FOV for thrilling swing/flight feel ---
        double spd = player.getDeltaMovement().length();
        float targetFov = 0f;
        if (ClientState.swingActive) {
            targetFov = (float) Mth.clamp(spd * 10.5, 4.0, 16.0);
        } else if (spd > 0.65) {
            targetFov = (float) Mth.clamp((spd - 0.65) * 14.0, 0.0, 14.0);
        }
        ClientState.smoothSpeedFov = Mth.lerp(0.14f, ClientState.smoothSpeedFov, targetFov);

        wasJumpDown = jumpDown;
        wasRDown = rDown;
    }

    private static void startSkySwing(LocalPlayer player, MiraculousType type, Vec3 look, Vec3 flat) {
        boolean isBee = (type == MiraculousType.BEE);
        Vec3 pos = player.position().add(0, 1.0, 0);
        Vec3 eye = player.getEyePosition();

        // Try latching a real building/block ahead & above first
        Vec3 probeDir = look.y > 0.15 ? look : flat.scale(0.76).add(0, 0.65, 0).normalize();
        BlockHitResult hit = player.level().clip(new ClipContext(
            eye, eye.add(probeDir.scale(isBee ? 28.0 : 36.0)),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));

        Vec3 anchor;
        if (hit.getType() == HitResult.Type.BLOCK
            && hit.getLocation().y >= eye.y + 3.0
            && hit.getLocation().subtract(pos).horizontalDistance() >= 5.0) {
            anchor = hit.getLocation();
        } else {
            // Virtual sky anchor — Spider-Man swing anywhere with ZERO buildings!
            double ahead = isBee ? 12.5 : 16.0;
            double up = isBee ? 11.0 : 17.5;
            anchor = pos.add(flat.scale(ahead)).add(0, up, 0);
        }

        double dist = anchor.distanceTo(pos);
        ClientState.swingActive = true;
        ClientState.swingIsBee = isBee;
        ClientState.swingAnchor = anchor;
        ClientState.swingRopeLen = Mth.clamp(dist * (isBee ? 0.80 : 0.90), 8.5, 22.0);
        ClientState.localAirJumps = 0;
        swingTicks = 0;

        // Immediate crisp hop & forward whip so you lift cleanly off the ground
        Vec3 cur = player.getDeltaMovement();
        double minVy = player.onGround() ? 0.62 : Math.max(cur.y * 0.65, 0.24);
        double kick = isBee ? 0.72 : 0.58;
        player.setDeltaMovement(cur.x * 0.7 + flat.x * kick, minVy, cur.z * 0.7 + flat.z * kick);
        player.fallDistance = 0f;

        MiraculousPlayerAnimator.playAction(player, type.getAbilityAnim('r'), 1);
        ModNetwork.sendToServer(new C2SAbilityPacket(C2SAbilityPacket.ACTION_SWING_START));
    }

    private static void tickSkySwing(LocalPlayer player, MiraculousType type, Vec3 flat, Vec3 right) {
        swingTicks++;
        boolean isBee = ClientState.swingIsBee;
        Vec3 pos = player.position().add(0, 1.0, 0);
        Vec3 anchor = ClientState.swingAnchor;
        Vec3 vel = player.getDeltaMovement();

        // Gentle swing gravity
        vel = vel.add(0, isBee ? -0.042 : -0.056, 0);

        // Subtle reel-in so swings curve smoothly upward instead of scraping terrain
        if (ClientState.swingRopeLen > (isBee ? 7.0 : 9.5)) {
            ClientState.swingRopeLen -= isBee ? 0.22 : 0.14;
        }
        if (player.onGround()) {
            vel = new Vec3(vel.x, Math.max(vel.y, 0.36), vel.z);
        }

        Vec3 toAnchor = anchor.subtract(pos);
        double dist = toAnchor.length();
        if (dist < 1.8) {
            releaseSkySwing(player, type, flat, false);
            return;
        }
        Vec3 radial = toAnchor.scale(1.0 / dist);

        // Forward tangential pendulum pump + lateral steering
        if (player.input.forwardImpulse > 0) {
            // Project flatLook tangent to the rope for authentic accelerating pendulum swing
            Vec3 tangent = flat.subtract(radial.scale(flat.dot(radial)));
            if (tangent.lengthSqr() > 1e-4) {
                vel = vel.add(tangent.normalize().scale(isBee ? 0.082 : 0.072));
            }
        }
        if (isBee) {
            // Queen Bee's top tether also reels her briskly toward the anchor like a hornet zip
            vel = vel.add(radial.scale(0.085));
        }
        if (player.input.leftImpulse != 0) {
            vel = vel.add(right.scale(-player.input.leftImpulse * 0.048));
        }

        // Enforce taut pendulum arc
        if (dist > ClientState.swingRopeLen) {
            double outward = vel.dot(radial);
            if (outward < 0) {
                vel = vel.subtract(radial.scale(outward));
            }
            double stretch = dist - ClientState.swingRopeLen;
            vel = vel.add(radial.scale(Math.min(0.45, stretch * 0.25)));
        }

        // Light drag + velocity cap
        vel = vel.scale(0.992);
        double maxSpd = isBee ? 2.25 : 2.15;
        if (vel.length() > maxSpd) {
            vel = vel.normalize().scale(maxSpd);
        }

        player.setDeltaMovement(vel);
        player.fallDistance = 0f;
        sendAloftHeartbeat();

        // Auto-vault smoothly if player swung far past the apex (or held > 3s)
        double pastAhead = pos.subtract(anchor).dot(flat);
        if ((pastAhead > 10.5 && vel.y > 0.16 && swingTicks > 12) || swingTicks > 62) {
            releaseSkySwing(player, type, flat, false);
        }
    }

    private static void releaseSkySwing(LocalPlayer player, MiraculousType type, Vec3 flat, boolean spaceBoost) {
        ClientState.swingActive = false;
        ClientState.swingCooldownLocal = type.getCooldownRTicks();
        ClientState.localAirJumps = 0;

        Vec3 vel = player.getDeltaMovement();
        if (swingTicks >= 4) {
            double mult = spaceBoost ? 1.24 : 1.15;
            double fwd = spaceBoost ? 0.44 : 0.34;
            double up = spaceBoost ? 0.62 : 0.48;
            vel = vel.scale(mult).add(flat.scale(fwd)).add(0, up, 0);
            if (vel.length() > 2.35) vel = vel.normalize().scale(2.35);
            player.setDeltaMovement(vel);
        }
        player.fallDistance = 0f;
        MiraculousPlayerAnimator.playAction(player, type.getFlipAnim(), 1);
        ModNetwork.sendToServer(new C2SAbilityPacket(C2SAbilityPacket.ACTION_SWING_RELEASE));
    }

    private static void cancelSwingSilent() {
        ClientState.swingActive = false;
        swingTicks = 0;
    }

    private static boolean hasEnemyInCrosshair(LocalPlayer player, double range, double minDot) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        List<LivingEntity> list = player.level().getEntitiesOfClass(LivingEntity.class,
            player.getBoundingBox().inflate(range), e -> e.isAlive() && e != player);
        for (LivingEntity e : list) {
            Vec3 to = e.getEyePosition().subtract(eye);
            double d = to.length();
            if (d > 1.0 && d <= range && to.normalize().dot(look) >= minDot) {
                return true;
            }
        }
        return false;
    }

    private static void sendAloftHeartbeat() {
        aloftHeartbeat++;
        if (aloftHeartbeat % 8 == 0) {
            ModNetwork.sendToServer(new C2SAbilityPacket(C2SAbilityPacket.ACTION_KEEP_ALOFT));
        }
    }

    private static Vec3 lerpVec(Vec3 a, Vec3 b, double t) {
        return new Vec3(Mth.lerp(t, a.x, b.x), Mth.lerp(t, a.y, b.y), Mth.lerp(t, a.z, b.z));
    }
}
