package com.portalgun.core;

import com.portalgun.PortalGunMod;
import com.portalgun.entity.PortalBoltEntity;
import com.portalgun.network.ModNetwork;
import com.portalgun.network.S2CPortalTeleportPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Seamless, momentum-preserving, door-like portal traversal physics.
 * - Zero portal swirl, zero nausea, zero screen fade.
 * - Works for players, mobs, dropped items, arrows, projectiles, TNT, minecarts, etc.
 * - Full 3D momentum transfer ("speedy thing goes in, speedy thing comes out").
 * - High-speed swept segment crossing prevents tunneling during fast falls.
 * - Anti-ping-pong cooldown clears only after clearing the exit portal plane.
 */
@Mod.EventBusSubscriber(modid = PortalGunMod.MOD_ID)
public final class PortalPhysics {
    public static final double MIN_FLOOR_EXIT_SPEED = 0.50;
    public static final double MAX_EXIT_SPEED = 4.6;
    private static final long COOLDOWN_TICKS = 7L;
    private static final long RECENT_EXIT_GRACE_TICKS = 80L;

    public record CooldownEntry(UUID exitPortalId, long expireTick) {}
    public record ExitPose(double feetX, double feetY, double feetZ,
                           float yaw, float pitch, Vec3 velocity) {}

    private static final Map<UUID, CooldownEntry> SERVER_COOLDOWNS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> SERVER_RECENT_EXIT = new ConcurrentHashMap<>();
    private static final Map<UUID, Vec3> SERVER_PREV_CENTER = new ConcurrentHashMap<>();

    private static volatile CooldownEntry clientCooldown = null;
    private static volatile long clientRecentExitTick = -1000L;

    private PortalPhysics() {}

    public static void clearAllState() {
        SERVER_COOLDOWNS.clear();
        SERVER_RECENT_EXIT.clear();
        SERVER_PREV_CENTER.clear();
        clientCooldown = null;
        clientRecentExitTick = -1000L;
    }

    /**
     * Returns true when a block's solid collision shape should be bypassed for {@code entity}
     * so the entity can smoothly step into a linked portal's doorway without hitting the wall.
     */
    public static boolean shouldIgnoreBlockCollision(Level level, @Nullable Entity entity, BlockPos pos) {
        if (entity == null || entity instanceof PortalBoltEntity) return false;
        if (!PortalManager.hasAnyPortals(level)) return false;

        List<PortalData> portals = PortalManager.getPortals(level);
        double cx = entity.getX();
        double cy = entity.getY() + entity.getBbHeight() * 0.5;
        double cz = entity.getZ();

        for (PortalData portal : portals) {
            if (!portal.isBackingBlock(pos)) continue;
            if (PortalManager.findPartner(level, portal) == null) continue;

            PortalMath.Frame f = portal.getFrame();
            double dist = f.signedDistance(cx, cy, cz);
            if (portal.getFace() == Direction.UP) {
                // Floor portal: let entity fall in smoothly once aligned over the opening
                if (dist >= -1.1 && dist <= entity.getBbHeight() * 0.5 + 0.55
                    && f.isInsideRect(cx, cy, cz, -0.02, -0.02)) {
                    return true;
                }
            } else if (portal.getFace() == Direction.DOWN) {
                // Ceiling portal: let entity rise/jump straight up into it
                if (dist >= -1.1 && dist <= entity.getBbHeight() * 0.5 + 0.55
                    && f.isInsideRect(cx, cy, cz, 0.08, 0.08)) {
                    return true;
                }
            } else {
                // Vertical wall doorway: glide right through the 1x2 opening without snagging
                if (dist >= -0.95 && dist <= 1.20
                    && f.isInsideRect(cx, cy, cz, 0.10, 0.12)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Returns true if the entity's eyes/body are currently inside a linked portal doorway
     * (used to suppress suffocation damage and the dark "inside block" screen overlay).
     */
    public static boolean isInsidePortalDoorway(Entity entity) {
        Level level = entity.level();
        if (!PortalManager.hasAnyPortals(level)) return false;
        long now = level.getGameTime();
        if (level.isClientSide && (now - clientRecentExitTick) <= 5L) return true;
        if (!level.isClientSide) {
            Long recent = SERVER_RECENT_EXIT.get(entity.getUUID());
            if (recent != null && (now - recent) <= 5L) return true;
        }
        double ex = entity.getX();
        double ey = entity.getEyeY();
        double ez = entity.getZ();
        double cy = entity.getY() + entity.getBbHeight() * 0.5;
        for (PortalData portal : PortalManager.getPortals(level)) {
            if (PortalManager.findPartner(level, portal) == null) continue;
            PortalMath.Frame f = portal.getFrame();
            double dEye = f.signedDistance(ex, ey, ez);
            double dCen = f.signedDistance(ex, cy, ez);
            if ((dEye >= -1.0 && dEye <= 0.70 && f.isInsideRect(ex, ey, ez, 0.25, 0.25))
                || (dCen >= -1.0 && dCen <= 0.70 && f.isInsideRect(ex, cy, ez, 0.25, 0.25))) {
                return true;
            }
        }
        return false;
    }

    public static boolean isOnCooldown(Entity entity, UUID portalId) {
        long now = entity.level().getGameTime();
        CooldownEntry entry = entity.level().isClientSide
            ? clientCooldown
            : SERVER_COOLDOWNS.get(entity.getUUID());
        if (entry == null) return false;
        if (now >= entry.expireTick()) {
            if (entity.level().isClientSide) clientCooldown = null;
            else SERVER_COOLDOWNS.remove(entity.getUUID());
            return false;
        }
        return entry.exitPortalId().equals(portalId);
    }

    public static void recordClientExit(UUID exitPortalId, long gameTime) {
        clientCooldown = new CooldownEntry(exitPortalId, gameTime + COOLDOWN_TICKS);
        clientRecentExitTick = gameTime;
    }

    public static void recordServerExit(UUID entityId, UUID exitPortalId, long gameTime) {
        SERVER_COOLDOWNS.put(entityId, new CooldownEntry(exitPortalId, gameTime + COOLDOWN_TICKS));
        SERVER_RECENT_EXIT.put(entityId, gameTime);
    }

    /** Computes the seamless exit position, rotation, and momentum-preserving velocity. */
    public static ExitPose computeExitPose(Entity entity, PortalData from, PortalData to,
                                           Vec3 entryCenter, Vec3 inVelocity) {
        PortalMath.Frame fFrom = from.getFrame();
        PortalMath.Frame fTo = to.getFrame();
        double halfH = entity.getBbHeight() * 0.5;

        Vector3d mappedCenter = PortalMath.transformPoint(
            fFrom, fTo, new Vector3d(entryCenter.x, entryCenter.y, entryCenter.z)
        );
        Vector3d outVel = PortalMath.computeExitVelocity(
            fFrom, fTo, new Vector3d(inVelocity.x, inVelocity.y, inVelocity.z),
            MIN_FLOOR_EXIT_SPEED, MAX_EXIT_SPEED
        );

        // Push just past the exit plane so the entity clears immediately with zero ping-pong
        double currentOut = fTo.signedDistance(mappedCenter.x, mappedCenter.y, mappedCenter.z);
        double minClear = (entity instanceof Projectile) ? 0.24 : 0.22;
        if (to.getFace() == Direction.UP) {
            minClear = Math.max(halfH + 0.08, 0.28);
        } else if (to.getFace() == Direction.DOWN) {
            minClear = Math.max(halfH + 0.10, 0.30);
        }
        if (currentOut < minClear) {
            double push = minClear - currentOut;
            mappedCenter.add(fTo.normal().x * push, fTo.normal().y * push, fTo.normal().z * push);
        }

        double feetX = mappedCenter.x;
        double feetY = mappedCenter.y - halfH;
        double feetZ = mappedCenter.z;

        // Clamp comfortably inside vertical wall doorway so feet never dip below the exit floor
        if (fTo.isVerticalWall() && entity.getBbHeight() <= PortalData.HEIGHT - 0.02) {
            double minFeetY = fTo.center().y - fTo.halfHeight();
            double maxFeetY = fTo.center().y + fTo.halfHeight() - entity.getBbHeight();
            feetY = Math.max(minFeetY, Math.min(maxFeetY, feetY));
            // Keep lateral offset strictly within the 1-block doorway so shoulders don't clip
            double u = fTo.localU(feetX, mappedCenter.y, feetZ);
            double maxU = Math.max(0.05, fTo.halfWidth() - entity.getBbWidth() * 0.5 - 0.02);
            if (Math.abs(u) > maxU) {
                double corr = Math.copySign(maxU, u) - u;
                feetX += fTo.right().x * corr;
                feetZ += fTo.right().z * corr;
            }
        } else if (to.getFace() == Direction.UP) {
            feetY = Math.max(feetY, fTo.center().y + 0.08);
        } else if (to.getFace() == Direction.DOWN) {
            feetY = Math.min(feetY, fTo.center().y - entity.getBbHeight() - 0.08);
        }

        float[] yp = PortalMath.transformYawPitch(fFrom, fTo, entity.getYRot(), entity.getXRot());
        return new ExitPose(feetX, feetY, feetZ, yp[0], yp[1], new Vec3(outVel.x, outVel.y, outVel.z));
    }

    /** Server-side tick: scans only entities near active linked portals and transports crossings. */
    public static void tickServerLevel(ServerLevel level, List<PortalData> portals) {
        long now = level.getGameTime();
        for (PortalData portal : portals) {
            PortalData partner = PortalManager.findPartner(level, portal);
            if (partner == null) continue;

            List<Entity> nearby = level.getEntities((Entity) null, portal.getDetectionBox(),
                e -> e.isAlive() && !e.isSpectator() && !(e instanceof PortalBoltEntity) && !e.isPassenger());

            for (Entity entity : nearby) {
                if (isOnCooldown(entity, portal.getId())) continue;
                Vec3 currCenter = new Vec3(entity.getX(), entity.getY() + entity.getBbHeight() * 0.5, entity.getZ());
                Vec3 prevCenter = SERVER_PREV_CENTER.getOrDefault(
                    entity.getUUID(),
                    new Vec3(entity.xo, entity.yo + entity.getBbHeight() * 0.5, entity.zo)
                );
                // If falling fast or walking through floor/wall portal, choose a crisp trigger plane
                double trigger = getTriggerDistance(entity, portal);
                double t = PortalMath.segmentCrossesPortal(
                    portal.getFrame(),
                    new Vector3d(prevCenter.x, prevCenter.y, prevCenter.z),
                    new Vector3d(currCenter.x, currCenter.y, currCenter.z),
                    trigger,
                    portal.getFace() == Direction.UP ? 0.02 : 0.14
                );
                // Also support a player stepping directly into the doorway (deltaMovement on server may be 0)
                if (t >= 0.0) {
                    Vec3 hitCenter = prevCenter.lerp(currCenter, t);
                    Vec3 vel = entity.getDeltaMovement();
                    if (entity instanceof ServerPlayer && vel.lengthSqr() < 0.002) {
                        vel = currCenter.subtract(prevCenter);
                    }
                    teleportEntityServer(level, entity, portal, partner, hitCenter, vel);
                    SERVER_PREV_CENTER.put(entity.getUUID(),
                        new Vec3(entity.getX(), entity.getY() + entity.getBbHeight() * 0.5, entity.getZ()));
                } else {
                    SERVER_PREV_CENTER.put(entity.getUUID(), currCenter);
                }
            }
        }
        // Periodically prune stale previous-position entries
        if ((now & 63L) == 0L && SERVER_PREV_CENTER.size() > 128) {
            SERVER_PREV_CENTER.clear();
        }
    }

    public static double getTriggerDistance(Entity entity, PortalData portal) {
        if (portal.getFace() == Direction.UP) {
            // Trigger as soon as feet/lower body drop through the floor opening
            return entity.getBbHeight() * 0.5 - 0.12;
        }
        if (portal.getFace() == Direction.DOWN) {
            return entity.getBbHeight() * 0.5 - 0.12;
        }
        // Vertical wall doorway: cross right at the visual plane (collision is carved out!)
        return (entity instanceof Projectile) ? 0.12 : 0.08;
    }

    /** Authoritatively transports an entity from {@code from} to {@code to} with zero portal effect. */
    public static void teleportEntityServer(ServerLevel level, Entity entity,
                                            PortalData from, PortalData to,
                                            Vec3 entryCenter, Vec3 inVelocity) {
        long now = level.getGameTime();
        ExitPose pose = computeExitPose(entity, from, to, entryCenter, inVelocity);
        recordServerExit(entity.getUUID(), to.getId(), now);

        // Apply crisp position + rotation + velocity with zero Nether-portal nausea/overlay
        if (entity instanceof ServerPlayer sp) {
            sp.stopSleeping();
            sp.setPosRaw(pose.feetX, pose.feetY, pose.feetZ);
            sp.xo = pose.feetX;
            sp.yo = pose.feetY;
            sp.zo = pose.feetZ;
            sp.xOld = pose.feetX;
            sp.yOld = pose.feetY;
            sp.zOld = pose.feetZ;
            sp.setYRot(pose.yaw);
            sp.setXRot(pose.pitch);
            sp.yRotO = pose.yaw;
            sp.xRotO = pose.pitch;
            sp.yHeadRot = pose.yaw;
            sp.yHeadRotO = pose.yaw;
            sp.setBoundingBox(sp.getDimensions(sp.getPose()).makeBoundingBox(pose.feetX, pose.feetY, pose.feetZ));
            sp.setDeltaMovement(pose.velocity);
            sp.hasImpulse = true;
            sp.hurtMarked = false;
            if (pose.velocity.y >= -0.25) {
                sp.fallDistance = 0.0f;
            }
            // Keep Forge/vanilla anti-cheat synced without wiping client velocity
            if (sp.connection != null) {
                sp.connection.resetPosition();
                ModNetwork.CHANNEL.send(
                    PacketDistributor.PLAYER.with(() -> sp),
                    new S2CPortalTeleportPacket(
                        to.getId(), pose.feetX, pose.feetY, pose.feetZ,
                        pose.yaw, pose.pitch, pose.velocity.x, pose.velocity.y, pose.velocity.z
                    )
                );
            }
        } else {
            entity.setPosRaw(pose.feetX, pose.feetY, pose.feetZ);
            entity.xo = pose.feetX;
            entity.yo = pose.feetY;
            entity.zo = pose.feetZ;
            entity.setYRot(pose.yaw);
            entity.setXRot(pose.pitch);
            entity.yRotO = pose.yaw;
            entity.xRotO = pose.pitch;
            if (entity instanceof LivingEntity living) {
                living.yHeadRot = pose.yaw;
                living.yHeadRotO = pose.yaw;
                living.yBodyRot = pose.yaw;
                living.yBodyRotO = pose.yaw;
            }
            entity.setBoundingBox(entity.getDimensions(entity.getPose()).makeBoundingBox(pose.feetX, pose.feetY, pose.feetZ));
            entity.setDeltaMovement(pose.velocity);
            entity.hasImpulse = true;
            entity.hurtMarked = true;
            if (pose.velocity.y >= -0.25) {
                entity.fallDistance = 0.0f;
            }
        }

        // Subtle, clean air-whoosh sound at entry and exit (never the loud Nether portal whine)
        float speedFactor = (float) Math.min(1.0, 0.35 + pose.velocity.length() * 0.45);
        level.playSound(null, from.getCenter().x, from.getCenter().y, from.getCenter().z,
            SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.32f * speedFactor, 1.55f);
        level.playSound(null, to.getCenter().x, to.getCenter().y, to.getCenter().z,
            SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.38f * speedFactor, 1.32f);
        level.playSound(null, to.getCenter().x, to.getCenter().y, to.getCenter().z,
            SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.22f, to.getColor().firePitch);
    }

    /** Called when client reports a predicted seamless crossing for immediate 0-latency sync. */
    public static void handleClientCrossing(ServerPlayer player, UUID portalId, Vec3 clientVel) {
        ServerLevel level = player.serverLevel();
        PortalData from = PortalManager.findById(level, portalId);
        if (from == null) return;
        PortalData to = PortalManager.findPartner(level, from);
        if (to == null) return;
        if (isOnCooldown(player, from.getId())) return;
        // Validate player was legitimately right at the portal doorway (prevents teleport abuse)
        if (player.position().distanceToSqr(from.getCenter()) > 16.0) return;

        Vec3 entryCenter = new Vec3(player.getX(), player.getY() + player.getBbHeight() * 0.5, player.getZ());
        // Clamp client-reported velocity to realistic bounds
        Vec3 clampedVel = clientVel.length() > MAX_EXIT_SPEED
            ? clientVel.normalize().scale(MAX_EXIT_SPEED)
            : clientVel;
        teleportEntityServer(level, player, from, to, entryCenter, clampedVel);
    }

    /** Long-Fall damping right after flinging out of a portal so high-speed jumps feel great. */
    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;
        if (!(entity instanceof Player)) return;
        Long recent = SERVER_RECENT_EXIT.get(entity.getUUID());
        if (recent != null && (entity.level().getGameTime() - recent) <= RECENT_EXIT_GRACE_TICKS) {
            event.setDamageMultiplier(0.0f);
            event.setCanceled(true);
        }
    }
}
