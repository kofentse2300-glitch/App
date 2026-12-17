package com.toonphysics.core;

import com.toonphysics.entity.PaintedPortalEntity;
import com.toonphysics.network.ToonNetwork;
import com.toonphysics.network.TunnelTraverseS2CPacket;
import com.toonphysics.registry.ModParticles;
import com.toonphysics.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handles seamless, zero-loading, zero-portal-effect traversal through Painted Tunnels
 * and Painted Doors, including dynamic backing-block collision carving and suffocation suppression.
 */
public final class PaintedPortalPhysics {
    private static final Map<Level, Set<PaintedPortalEntity>> PORTALS =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Integer, Long> COOLDOWNS = new ConcurrentHashMap<>();

    private PaintedPortalPhysics() {}

    public static void register(PaintedPortalEntity portal) {
        if (portal == null || portal.level() == null) return;
        PORTALS.computeIfAbsent(portal.level(), k -> ConcurrentHashMap.newKeySet()).add(portal);
    }

    public static void unregister(PaintedPortalEntity portal) {
        if (portal == null || portal.level() == null) return;
        Set<PaintedPortalEntity> set = PORTALS.get(portal.level());
        if (set != null) set.remove(portal);
    }

    public static void clearAll() {
        PORTALS.clear();
        COOLDOWNS.clear();
    }

    public static boolean hasPortals(Level level) {
        Set<PaintedPortalEntity> set = PORTALS.get(level);
        return set != null && !set.isEmpty();
    }

    /**
     * Returns true when a solid backing block right behind a walkable painted portal
     * should yield empty collision for this entity so it steps cleanly inside.
     */
    public static boolean shouldCarveBlock(Level level, Entity entity, BlockPos pos) {
        if (entity == null || entity instanceof PaintedPortalEntity) return false;
        Set<PaintedPortalEntity> set = PORTALS.get(level);
        if (set == null || set.isEmpty()) return false;
        AABB entityBox = entity.getBoundingBox().inflate(0.35);
        for (PaintedPortalEntity p : set) {
            if (p.isRemoved() || !p.hasLinkedExit()) continue;
            if (p.isCoyoteTrap() && !(entity instanceof Player)) continue;
            if (p.getDoorwayCarveBox().intersects(entityBox) && p.isBackingBlock(pos)) {
                return true;
            }
        }
        return false;
    }

    /** Prevents suffocation damage & block screen overlay while crossing a painted doorway. */
    public static boolean isInsideDoorway(Entity entity) {
        if (entity == null || entity instanceof PaintedPortalEntity) return false;
        Set<PaintedPortalEntity> set = PORTALS.get(entity.level());
        if (set == null || set.isEmpty()) return false;
        AABB box = entity.getBoundingBox().inflate(0.2);
        for (PaintedPortalEntity p : set) {
            if (!p.isRemoved() && p.hasLinkedExit() && p.getDoorwayCarveBox().intersects(box)) {
                if (!p.isCoyoteTrap() || entity instanceof Player) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean isOnCooldown(Entity entity) {
        Long until = COOLDOWNS.get(entity.getId());
        return until != null && entity.level().getGameTime() < until;
    }

    public static void setCooldown(Entity entity, int ticks) {
        COOLDOWNS.put(entity.getId(), entity.level().getGameTime() + ticks);
    }

    /**
     * Rotates a horizontal velocity/look vector from entering along (-inNormal) to exiting (+outNormal).
     */
    public static float yawDeltaDegrees(Direction inNormal, Direction outNormal) {
        if (!inNormal.getAxis().isHorizontal() || !outNormal.getAxis().isHorizontal()) return 0.0F;
        float enterDirYaw = inNormal.getOpposite().toYRot();
        float exitDirYaw = outNormal.toYRot();
        return exitDirYaw - enterDirYaw;
    }

    public static Vec3 rotateHorizontal(Vec3 v, float deltaDeg) {
        double rad = Math.toRadians(deltaDeg);
        double cos = Math.cos(rad);
        double sin = Math.sin(rad);
        // Minecraft yaw: +Z is 0, -X is +90 (clockwise around +Y looking down)
        double nx = v.x * cos - v.z * sin;
        double nz = v.x * sin + v.z * cos;
        return new Vec3(nx, v.y, nz);
    }

    /**
     * Server-side traversal check executed each tick by PaintedPortalEntity.
     */
    public static void tickPortalTraversal(ServerLevel level, PaintedPortalEntity portal) {
        if (!portal.hasLinkedExit()) return;
        Direction inNorm = portal.getFacing();
        AABB trigger = portal.getTriggerBox();
        List<Entity> candidates = level.getEntitiesOfClass(Entity.class, trigger,
                e -> e.isAlive() && !(e instanceof PaintedPortalEntity) && !isOnCooldown(e));
        for (Entity e : candidates) {
            if (portal.isCoyoteTrap() && !(e instanceof Player)) {
                bonkOffPaintedWall(level, portal, e);
                continue;
            }
            // Check entity center has stepped close to or past the painted surface plane
            Vec3 rel = e.position().subtract(portal.position());
            double signedDist = rel.dot(Vec3.atLowerCornerOf(inNorm.getNormal()));
            Vec3 vel = e.getDeltaMovement();
            double approach = vel.dot(Vec3.atLowerCornerOf(inNorm.getOpposite().getNormal()));
            if (signedDist <= 0.32 || (signedDist <= 0.52 && approach > 0.04)) {
                executeTraverse(level, portal, e);
            }
        }
    }

    private static void bonkOffPaintedWall(ServerLevel level, PaintedPortalEntity portal, Entity e) {
        setCooldown(e, 30);
        Vec3 push = Vec3.atLowerCornerOf(portal.getFacing().getNormal()).scale(0.95).add(0, 0.32, 0);
        e.setDeltaMovement(push);
        e.hurtMarked = true;
        if (e instanceof LivingEntity living) {
            living.hurt(level.damageSources().flyIntoWall(), 3.0F);
            Direction f = portal.getFacing();
            CartoonPhysicsManager.splatAgainstWall(level, living, f.getStepX(), f.getStepZ());
        }
        level.playSound(null, portal.getX(), portal.getY() + 1.0, portal.getZ(),
                ModSounds.MALLET_BONK.get(), SoundSource.BLOCKS, 1.0F, 1.18F);
        level.sendParticles(ModParticles.TOON_STAR.get(),
                e.getX(), e.getY() + e.getBbHeight() * 0.7, e.getZ(), 7, 0.35, 0.3, 0.35, 0.14);
    }

    public static boolean executeTraverse(ServerLevel level, PaintedPortalEntity portal, Entity entity) {
        if (!portal.hasLinkedExit() || entity.isRemoved()) return false;
        Vec3 exitPos = portal.getExitPos();
        Direction inNorm = portal.getFacing();
        Direction outNorm = portal.getExitFacing();
        float dYaw = yawDeltaDegrees(inNorm, outNorm);

        // Place entity cleanly 0.65 blocks in front of the exit plane at the exit floor height
        Vec3 nOut = Vec3.atLowerCornerOf(outNorm.getNormal());
        double destX = exitPos.x + nOut.x * 0.72;
        double destY = exitPos.y + 0.05;
        double destZ = exitPos.z + nOut.z * 0.72;

        Vec3 oldVel = entity.getDeltaMovement();
        Vec3 newVel = rotateHorizontal(oldVel, dYaw);
        double minOutSpeed = 0.18;
        if (newVel.dot(nOut) < minOutSpeed) {
            newVel = newVel.add(nOut.scale(minOutSpeed - newVel.dot(nOut)));
        }

        float newYaw = entity.getYRot() + dYaw;
        float newPitch = entity.getXRot();

        setCooldown(entity, 18);
        entity.fallDistance = 0.0F;

        if (entity instanceof ServerPlayer sp) {
            sp.connection.teleport(destX, destY, destZ, newYaw, newPitch);
            sp.setDeltaMovement(newVel);
            sp.hurtMarked = true;
            sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
            PocketPhysicsMode mode = ToonStudioSavedData.get(level.getServer())
                    .physicsModeAt(level.dimension().location().toString(), destX, destY + 0.5, destZ);
            EntityCartoonState st = CartoonPhysicsManager.getState(sp);
            st.activePocketMode = mode;
            st.impulseScale(2.8F, 1.18F);
            ToonNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                    new TunnelTraverseS2CPacket(destX, destY, destZ, newVel.x, newVel.y, newVel.z,
                            newYaw, newPitch, mode.ordinal()));
        } else {
            entity.moveTo(destX, destY, destZ, newYaw, newPitch);
            entity.setDeltaMovement(newVel);
            entity.hurtMarked = true;
        }

        // Crisp subtle ink-whoosh & tiny dust puff — ZERO nether portal swirl or nausea!
        level.playSound(null, portal.getX(), portal.getY() + 1.0, portal.getZ(),
                ModSounds.TUNNEL_WHOOSH.get(), SoundSource.PLAYERS, 0.75F, 1.05F);
        level.playSound(null, destX, destY + 1.0, destZ,
                ModSounds.TUNNEL_WHOOSH.get(), SoundSource.PLAYERS, 0.75F, 1.18F);
        level.sendParticles(ModParticles.TOON_INK.get(), destX, destY + 1.0, destZ, 8, 0.35, 0.5, 0.35, 0.06);
        return true;
    }
}
