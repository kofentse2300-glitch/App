package dev.saint.entity;

import dev.saint.combat.Combat;
import dev.saint.Reg;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.NetworkHooks;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** A diamond spire: a real cone that bursts out of the ground and impales what stands over it. */
public class SpireEntity extends Entity {
    private static final EntityDataAccessor<Float> HEIGHT = SynchedEntityData.defineId(SpireEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(SpireEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(SpireEntity.class, EntityDataSerializers.INT);

    public int age;
    public float damage = 20;
    public UUID owner;
    /** boss spires: they hurt players instead of monsters, and do not lift them */
    public boolean vsPlayers;
    private final List<LivingEntity> held = new ArrayList<>();

    public SpireEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static SpireEntity make(Level l, double x, double y, double z, float h, float r, int life, float dmg, ServerPlayer owner) {
        SpireEntity s = new SpireEntity(Ents.SPIRE.get(), l);
        s.setPos(x, y, z);
        s.entityData.set(HEIGHT, h);
        s.entityData.set(RADIUS, r);
        s.entityData.set(LIFE, life);
        s.damage = dmg;
        s.owner = owner == null ? null : owner.getUUID();
        l.addFreshEntity(s);
        return s;
    }

    public float height() {
        return entityData.get(HEIGHT);
    }

    public float radius() {
        return entityData.get(RADIUS);
    }

    public int life() {
        return entityData.get(LIFE);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(HEIGHT, 4.5f);
        entityData.define(RADIUS, 1.1f);
        entityData.define(LIFE, 70);
    }

    @Override
    public void tick() {
        super.tick();
        age++;
        if (level().isClientSide) return;
        int life = life();
        ServerPlayer p = owner == null ? null : level().getServer().getPlayerList().getPlayer(owner);
        if (age >= 3 && age < life - 6) {
            AABB box = new AABB(getX() - radius() * 1.3, getY() - 0.3, getZ() - radius() * 1.3, getX() + radius() * 1.3, getY() + height() * 0.8, getZ() + radius() * 1.3);
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, box, x -> vsPlayers ? x instanceof ServerPlayer sp && !sp.isCreative() && !sp.isSpectator() : Combat.foeOf(x, p))) {
                if (held.contains(e)) continue;
                if (vsPlayers) {
                    held.add(e);
                    e.invulnerableTime = 0;
                    e.hurt(damageSources().generic(), damage);
                    e.addEffect(new MobEffectInstance(Reg.BLEED.get(), 100, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 2));
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 0.55, 0));
                    e.hurtMarked = true;
                    continue;
                }
                held.add(e);
                e.invulnerableTime = 0;
                e.hurt(p != null ? p.damageSources().playerAttack(p) : damageSources().generic(), damage);
                e.addEffect(new MobEffectInstance(Reg.BLEED.get(), 200, 1));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 4));
                ((net.minecraft.server.level.ServerLevel) level()).sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, e.getX(), e.getY() + 1, e.getZ(), 18, 0.4, 0.5, 0.4, 0.3);
            }
        }
        for (var it = held.iterator(); it.hasNext(); ) {
            LivingEntity e = it.next();
            if (!e.isAlive() || age >= life - 6) {
                it.remove();
                continue;
            }
            if (vsPlayers) continue;
            double ty = getY() + Math.min(height() * 0.38, 1.9);
            e.setDeltaMovement(0, 0, 0);
            e.fallDistance = 0;
            e.teleportTo(getX() + (e.getX() - getX()) * 0.2, Math.max(e.getY(), ty), getZ() + (e.getZ() - getZ()) * 0.2);
            if (age % 12 == 0) {
                e.invulnerableTime = 0;
                e.hurt(p != null ? p.damageSources().playerAttack(p) : damageSources().generic(), damage * 0.1f);
            }
        }
        if (age >= life) discard();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag t) {
        discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag t) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
