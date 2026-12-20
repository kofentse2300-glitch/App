package com.jujutsukaisen.entity.vfx;

import com.jujutsukaisen.registry.ModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Server-side factory helpers for spawning GeckoLib 4 3D VFX entities and the Malevolent Shrine.
 */
public final class JujutsuVfxSpawner {

    public static CursedVfxEntity spawn(ServerLevel level, VfxModelType type, Vec3 pos,
                                        float yaw, float pitch, int color, float scale, int lifeTicks) {
        CursedVfxEntity entity = ModEntities.CURSED_VFX.get().create(level);
        if (entity == null) {
            return null;
        }
        entity.moveTo(pos.x, pos.y, pos.z, yaw, pitch);
        entity.configure(type, color, scale, lifeTicks);
        level.addFreshEntity(entity);
        return entity;
    }

    public static CursedVfxEntity spawnSlashArc(ServerLevel level, Vec3 pos, float yaw, float pitch, int color, float scale) {
        return spawn(level, VfxModelType.SLASH_ARC, pos, yaw, pitch, color, scale, VfxModelType.SLASH_ARC.getDefaultLifeTicks());
    }

    public static CursedVfxEntity spawnEnergySphere(ServerLevel level, Vec3 pos, int color, float scale, int lifeTicks) {
        return spawn(level, VfxModelType.ENERGY_SPHERE, pos, 0.0F, 0.0F, color, scale, lifeTicks);
    }

    public static CursedVfxEntity spawnShockwaveRing(ServerLevel level, Vec3 pos, int color, float scale) {
        return spawn(level, VfxModelType.SHOCKWAVE_RING, pos, 0.0F, 0.0F, color, scale, VfxModelType.SHOCKWAVE_RING.getDefaultLifeTicks());
    }

    public static CursedVfxEntity spawnVortex(ServerLevel level, Vec3 pos, int color, float scale, int lifeTicks) {
        return spawn(level, VfxModelType.ENERGY_VORTEX, pos, 0.0F, 0.0F, color, scale, lifeTicks);
    }

    public static CursedVfxEntity spawnSpatialCrack(ServerLevel level, Vec3 pos, float yaw, float pitch, int color, float scale) {
        return spawn(level, VfxModelType.SPATIAL_CRACK, pos, yaw, pitch, color, scale, VfxModelType.SPATIAL_CRACK.getDefaultLifeTicks());
    }

    public static CursedVfxEntity spawnDomainBarrier(ServerLevel level, Vec3 center, int color, float scale, int lifeTicks) {
        return spawn(level, VfxModelType.DOMAIN_BARRIER, center, 0.0F, 0.0F, color, scale, lifeTicks);
    }

    public static MalevolentShrineEntity spawnMalevolentShrine(ServerLevel level, Vec3 pos, float yaw, float scale, int lifeTicks) {
        MalevolentShrineEntity shrine = ModEntities.MALEVOLENT_SHRINE.get().create(level);
        if (shrine == null) {
            return null;
        }
        shrine.moveTo(pos.x, pos.y, pos.z, yaw, 0.0F);
        shrine.configure(scale, lifeTicks);
        level.addFreshEntity(shrine);
        return shrine;
    }

    private JujutsuVfxSpawner() {}
}
