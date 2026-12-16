package com.manhuntmod.entity;

import com.manhuntmod.ModEntities;
import com.manhuntmod.ModParticles;
import com.manhuntmod.ModSounds;
import com.manhuntmod.carving.CarvingEngine;
import com.manhuntmod.network.FxPacket;
import com.manhuntmod.network.ModNetwork;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.List;

public class BulletEntity extends Projectile {
    private int life = 0;

    public BulletEntity(EntityType<? extends BulletEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(false);
    }

    public BulletEntity(Level level, LivingEntity shooter) {
        this(ModEntities.BULLET.get(), level);
        this.setOwner(shooter);
        this.setPos(shooter.getX(), shooter.getEyeY() - 0.12, shooter.getZ());
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void tick() {
        super.tick();
        life++;
        if (life > 80) {
            discard();
            return;
        }

        Vec3 pos = this.position();
        Vec3 vel = this.getDeltaMovement();
        Vec3 next = pos.add(vel);

        // Swept block & entity raycast so high-velocity rounds never tunnel
        BlockHitResult blockHit = this.level().clip(new ClipContext(
                pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 entityCheckEnd = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : next;

        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                this.level(), this, pos, entityCheckEnd,
                this.getBoundingBox().expandTowards(vel).inflate(0.35),
                e -> e instanceof LivingEntity && e.isPickable() && e != this.getOwner());

        if (entityHit != null) {
            onHitEntity(entityHit);
            if (!this.level().isClientSide) discard();
            return;
        }

        if (blockHit.getType() != HitResult.Type.MISS) {
            onHitBlock(blockHit);
            if (!this.level().isClientSide) discard();
            return;
        }

        this.setPos(next.x, next.y, next.z);

        // Ballistic falling physics (gravity drop + air drag)
        Vec3 nextVel = vel.scale(0.992).add(0, -0.026, 0);
        this.setDeltaMovement(nextVel);

        if (this.level().isClientSide) {
            this.level().addParticle(ModParticles.BULLET_SPARK.get(), pos.x, pos.y, pos.z, 0, 0, 0);
            if (life % 2 == 0) {
                this.level().addParticle(ParticleTypes.SMOKE, pos.x, pos.y, pos.z, 0, 0.01, 0);
            }
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (this.level().isClientSide) return;
        ServerLevel sl = (ServerLevel) this.level();
        Entity target = hit.getEntity();
        Entity owner = this.getOwner();
        Vec3 loc = hit.getLocation();

        target.hurt(this.damageSources().thrown(this, owner), 8.0F);
        target.invulnerableTime = 0;

        Vec3 kb = this.getDeltaMovement().normalize();
        target.push(kb.x * 0.45, 0.18, kb.z * 0.45);

        triggerExplosiveImpact(sl, loc, target);
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        if (this.level().isClientSide) return;
        ServerLevel sl = (ServerLevel) this.level();
        Vec3 loc = hit.getLocation();

        // Carve thin line & check structural / cave roof collapse
        CarvingEngine.onBulletImpact(sl, loc, this.getDeltaMovement(), true);
        triggerExplosiveImpact(sl, loc, null);
    }

    private void triggerExplosiveImpact(ServerLevel sl, Vec3 loc, Entity directHit) {
        double radius = 2.2;
        List<LivingEntity> nearby = sl.getEntitiesOfClass(LivingEntity.class,
                new net.minecraft.world.phys.AABB(loc.x - radius, loc.y - radius, loc.z - radius,
                        loc.x + radius, loc.y + radius, loc.z + radius));
        Entity owner = this.getOwner();
        for (LivingEntity le : nearby) {
            if (le == owner || le == directHit) continue;
            double d = le.position().distanceTo(loc);
            if (d <= radius) {
                float dmg = (float) (4.0 * (1.0 - d / (radius + 0.5)));
                le.hurt(this.damageSources().explosion(this, owner), dmg);
                Vec3 push = le.position().subtract(loc).normalize();
                le.push(push.x * 0.4, 0.2, push.z * 0.4);
            }
        }
        sl.playSound(null, loc.x, loc.y, loc.z, ModSounds.BULLET_EXPLOSION.get(), SoundSource.NEUTRAL, 0.55F, 1.15F + sl.random.nextFloat() * 0.2F);
        ModNetwork.sendNear(sl, new FxPacket(FxPacket.BULLET_BLAST, 0, loc.x, loc.y, loc.z, 0, 0, 0), loc.x, loc.y, loc.z, 64);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Life", life);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        life = tag.getInt("Life");
    }
}
