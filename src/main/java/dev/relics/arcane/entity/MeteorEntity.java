package dev.relics.arcane.entity;

import dev.relics.arcane.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

import java.util.*;

/** A burning rock that leaves a crater. size = crater radius. */
public class MeteorEntity extends RelicEntity {
    public MeteorEntity(EntityType<?> t, Level l) { super(t, l); }

    public static void spawn(ServerLevel level, Player owner, Vec3 pos, Vec3 velocity, float radius) {
        MeteorEntity m = new MeteorEntity(ArcaneRelics.METEOR.get(), level);
        m.setSize(radius);
        m.setDeltaMovement(velocity);
        m.add(level, owner, pos);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 v = getDeltaMovement();
        Vec3 next = position().add(v);
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 10, 0.5, 0.5, 0.5, 0.03);
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 4, 0.4, 0.4, 0.4, 0.01);
            for (double f = 0; f <= 1; f += 0.25) {
                Vec3 p = position().add(v.scale(f));
                BlockPos bp = BlockPos.containing(p);
                if (!sl.getBlockState(bp).getCollisionShape(sl, bp).isEmpty()) {
                    impact(sl, p);
                    return;
                }
            }
            if (tickCount > 200) discard();
        }
        setPos(next);
    }

    private void impact(ServerLevel sl, Vec3 at) {
        float r = size();
        for (Entity e : near(at, r * 2)) {
            if (!isTarget(e)) continue;
            hurt(e, 6 + r * 4);
            e.setSecondsOnFire(5);
            push(e, e.position().subtract(at).normalize().scale(1.0).add(0, 0.6, 0));
        }
        Destruction.sphere(sl, at, r, 0.9);
        boom(at, r * 0.7f);
        sl.sendParticles(ParticleTypes.LAVA, at.x, at.y + 1, at.z, 30, r * 0.5, 0.5, r * 0.5, 0);
        ShockwaveEntity.spawn(sl, owner(), at, r + 3);
        discard();
    }

    @Override public void lerpTo(double x, double y, double z, float yr, float xr, int steps, boolean tp) {}
}
