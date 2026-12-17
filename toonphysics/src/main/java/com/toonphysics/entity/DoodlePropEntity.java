package com.toonphysics.entity;

import com.toonphysics.core.CartoonPhysicsManager;
import com.toonphysics.core.ComicWord;
import com.toonphysics.core.DoodleKind;
import com.toonphysics.registry.ModParticles;
import com.toonphysics.registry.ModSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Living cartoon props spawned from drawings: ACME Anvil, Bouncy Spring, and Scuttling Bomb. */
public class DoodlePropEntity extends Entity {
    private static final EntityDataAccessor<Integer> DATA_KIND =
            SynchedEntityData.defineId(DoodlePropEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_AGE =
            SynchedEntityData.defineId(DoodlePropEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BOUNCE_ANIM =
            SynchedEntityData.defineId(DoodlePropEntity.class, EntityDataSerializers.INT);

    private boolean persistentProp = false;
    private int anvilHoverTicks = 12;
    private final Map<Integer, Long> springCooldowns = new ConcurrentHashMap<>();

    public DoodlePropEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_KIND, DoodleKind.SPRING.ordinal());
        this.entityData.define(DATA_AGE, 0);
        this.entityData.define(DATA_BOUNCE_ANIM, 0);
    }

    public void setPropKind(DoodleKind kind) {
        this.entityData.set(DATA_KIND, kind.ordinal());
    }

    public DoodleKind getPropKind() {
        return DoodleKind.byOrdinal(this.entityData.get(DATA_KIND));
    }

    public void setPersistentProp(boolean p) {
        this.persistentProp = p;
    }

    public int getPropAge() {
        return this.entityData.get(DATA_AGE);
    }

    public int getBounceAnim() {
        return this.entityData.get(DATA_BOUNCE_ANIM);
    }

    @Override
    public void tick() {
        super.tick();
        int age = getPropAge() + 1;
        if (!this.level().isClientSide) {
            this.entityData.set(DATA_AGE, age);
            int ba = getBounceAnim();
            if (ba > 0) this.entityData.set(DATA_BOUNCE_ANIM, ba - 1);
            ServerLevel sl = (ServerLevel) this.level();
            switch (getPropKind()) {
                case ANVIL -> tickAnvil(sl, age);
                case BOMB -> tickBomb(sl, age);
                default -> tickSpring(sl, age);
            }
        }
    }

    private void tickAnvil(ServerLevel sl, int age) {
        if (age == 1) {
            // Snap high above nearest hostile mob (within 10 blocks) or hover above spawn
            LivingEntity target = nearestTarget(sl, 14.0);
            if (target != null) {
                this.setPos(target.getX(), target.getY() + 4.8, target.getZ());
                CartoonPhysicsManager.sendWord(sl, target.getX(), target.getY() + target.getBbHeight() + 0.7, target.getZ(), ComicWord.YIKES, 1.0F);
            } else {
                this.setPos(getX(), getY() + 3.2, getZ());
            }
            sl.sendParticles(ModParticles.TOON_STAR.get(), getX(), getY() + 0.8, getZ(), 4, 0.3, 0.2, 0.3, 0.04);
        }
        if (anvilHoverTicks > 0) {
            anvilHoverTicks--;
            this.setDeltaMovement(0, Math.sin(age * 0.8) * 0.02, 0);
            if (anvilHoverTicks == 0) {
                sl.playSound(null, getX(), getY(), getZ(), ModSounds.SLIDE_WHISTLE_DOWN.get(), SoundSource.BLOCKS, 0.9F, 1.25F);
            }
            return;
        }
        this.setDeltaMovement(0, Math.max(-1.6, getDeltaMovement().y - 0.22), 0);
        this.move(MoverType.SELF, getDeltaMovement());
        if (this.onGround() || age > 80) {
            AABB box = this.getBoundingBox().inflate(3.4, 1.6, 3.4);
            for (LivingEntity le : sl.getEntitiesOfClass(LivingEntity.class, box, Entity::isAlive)) {
                le.hurt(sl.damageSources().anvil(this), 11.0F);
                CartoonPhysicsManager.squashEntity(sl, le, 110, true);
            }
            sl.playSound(null, getX(), getY(), getZ(), ModSounds.ANVIL_CLANG.get(), SoundSource.BLOCKS, 1.45F, 0.95F);
            CartoonPhysicsManager.sendWord(sl, getX(), getY() + 1.5, getZ(), ComicWord.CLANG, 1.55F);
            CartoonPhysicsManager.sendRing(sl, getX(), getY() + 0.12, getZ(), 0, 1, 0, 3.6F, 0xFFFFD84D, 14);
            sl.sendParticles(ModParticles.TOON_POW.get(), getX(), getY() + 0.5, getZ(), 5, 0.4, 0.2, 0.4, 0.1);
            sl.sendParticles(ModParticles.TOON_DUST.get(), getX(), getY() + 0.2, getZ(), 14, 0.8, 0.2, 0.8, 0.12);
            this.discard();
        }
    }

    private void tickSpring(ServerLevel sl, int age) {
        if (!this.onGround()) {
            this.setDeltaMovement(getDeltaMovement().x * 0.8, getDeltaMovement().y - 0.08, getDeltaMovement().z * 0.8);
            this.move(MoverType.SELF, getDeltaMovement());
        }
        long now = sl.getGameTime();
        AABB pad = this.getBoundingBox().inflate(0.35, 0.25, 0.35);
        for (LivingEntity le : sl.getEntitiesOfClass(LivingEntity.class, pad, Entity::isAlive)) {
            Long next = springCooldowns.get(le.getId());
            if (next != null && now < next) continue;
            springCooldowns.put(le.getId(), now + 10);
            Vec3 v = le.getDeltaMovement();
            le.setDeltaMovement(v.x * 1.25, 1.48, v.z * 1.25);
            le.fallDistance = 0.0F;
            le.hurtMarked = true;
            CartoonPhysicsManager.getState(le).impulseScale(7.8F, 1.72F);
            CartoonPhysicsManager.syncState(le, CartoonPhysicsManager.getState(le));
            this.entityData.set(DATA_BOUNCE_ANIM, 12);
            CartoonPhysicsManager.sendWord(sl, getX(), getY() + 1.1, getZ(), ComicWord.BOING, 1.2F);
            CartoonPhysicsManager.sendRing(sl, getX(), getY() + 0.25, getZ(), 0, 1, 0, 2.4F, 0xFF38BDF8, 12);
            sl.playSound(null, getX(), getY() + 0.4, getZ(), ModSounds.BOING.get(), SoundSource.BLOCKS, 1.1F, 1.0F);
            sl.sendParticles(ModParticles.TOON_RING.get(), getX(), getY() + 0.3, getZ(), 2, 0.1, 0.02, 0.1, 0.01);
        }
        if (!persistentProp && age > 600) {
            sl.sendParticles(ModParticles.TOON_INK.get(), getX(), getY() + 0.4, getZ(), 6, 0.3, 0.2, 0.3, 0.05);
            this.discard();
        }
    }

    private void tickBomb(ServerLevel sl, int age) {
        LivingEntity target = nearestTarget(sl, 16.0);
        Vec3 v = getDeltaMovement();
        double vx = v.x * 0.85, vz = v.z * 0.85;
        if (target != null) {
            Vec3 dir = target.position().subtract(position()).multiply(1, 0, 1);
            if (dir.lengthSqr() > 0.25) {
                dir = dir.normalize().scale(0.24);
                vx = dir.x; vz = dir.z;
                this.setYRot((float) (Math.toDegrees(Math.atan2(-dir.x, dir.z))));
            }
        }
        this.setDeltaMovement(vx, onGround() ? (age % 8 == 0 ? 0.22 : 0.0) : v.y - 0.08, vz);
        this.move(MoverType.SELF, getDeltaMovement());

        if (age % 2 == 0) {
            sl.sendParticles(ModParticles.TOON_STAR.get(), getX(), getY() + 1.05, getZ(), 1, 0.08, 0.08, 0.08, 0.04);
        }
        if (age >= 38 || (target != null && this.distanceToSqr(target) < 2.0 && age > 10)) {
            // Block-safe comic POW explosion!
            AABB blast = this.getBoundingBox().inflate(5.2, 2.8, 5.2);
            for (LivingEntity le : sl.getEntitiesOfClass(LivingEntity.class, blast, Entity::isAlive)) {
                if (le instanceof Monster || !(le instanceof net.minecraft.world.entity.player.Player)) {
                    le.hurt(sl.damageSources().explosion(this, this), 10.0F);
                    Vec3 push = le.position().subtract(position()).multiply(1, 0, 1);
                    if (push.lengthSqr() < 1e-4) push = new Vec3(0, 0, 1);
                    CartoonPhysicsManager.launchPinwheel(sl, le, push.normalize().scale(1.65).add(0, 0.92, 0), 48, 3);
                } else {
                    Vec3 push = le.position().subtract(position()).multiply(1, 0, 1);
                    if (push.lengthSqr() > 1e-4) push = push.normalize().scale(0.65);
                    le.setDeltaMovement(push.x, 0.65, push.z);
                    le.hurtMarked = true;
                }
            }
            sl.playSound(null, getX(), getY() + 0.5, getZ(), ModSounds.BOMB_POW.get(), SoundSource.BLOCKS, 1.55F, 0.95F);
            CartoonPhysicsManager.sendWord(sl, getX(), getY() + 1.8, getZ(), ComicWord.BOOM, 2.1F);
            CartoonPhysicsManager.sendRing(sl, getX(), getY() + 0.18, getZ(), 0, 1, 0, 5.8F, 0xFFFF6B35, 16);
            CartoonPhysicsManager.sendRing(sl, getX(), getY() + 0.24, getZ(), 0, 1, 0, 3.6F, 0xFFFFD84D, 12);
            sl.sendParticles(ModParticles.TOON_POW.get(), getX(), getY() + 0.8, getZ(), 9, 0.7, 0.5, 0.7, 0.16);
            sl.sendParticles(ModParticles.TOON_DUST.get(), getX(), getY() + 0.5, getZ(), 22, 1.2, 0.7, 1.2, 0.15);
            sl.sendParticles(ModParticles.TOON_STAR.get(), getX(), getY() + 0.9, getZ(), 14, 1.0, 0.6, 1.0, 0.2);
            this.discard();
        }
    }

    private LivingEntity nearestTarget(ServerLevel sl, double range) {
        List<LivingEntity> list = sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(range),
                e -> e.isAlive() && !(e instanceof net.minecraft.world.entity.player.Player) && !(e instanceof DoodleCreatureEntity));
        LivingEntity bestMon = null, bestAny = null;
        double bestMD = range * range, bestAD = range * range;
        for (LivingEntity m : list) {
            double d = m.distanceToSqr(this);
            if (m instanceof Monster && d < bestMD) { bestMD = d; bestMon = m; }
            if (d < bestAD) { bestAD = d; bestAny = m; }
        }
        return bestMon != null ? bestMon : bestAny;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(DATA_KIND, tag.getInt("kind"));
        this.entityData.set(DATA_AGE, tag.getInt("age"));
        this.persistentProp = tag.getBoolean("persist");
        this.anvilHoverTicks = tag.contains("hover") ? tag.getInt("hover") : 12;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("kind", getPropKind().ordinal());
        tag.putInt("age", getPropAge());
        tag.putBoolean("persist", persistentProp);
        tag.putInt("hover", anvilHoverTicks);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
