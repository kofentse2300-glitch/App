package com.abyssalvoyage.entity;

import com.abyssalvoyage.registry.ModEffects;
import com.abyssalvoyage.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.List;

public class TranqDartProjectile extends ThrowableProjectile {
    private float sedationPower = 30.0f;
    private float directDamage = 2.5f;

    public TranqDartProjectile(EntityType<? extends TranqDartProjectile> type, Level level) {
        super(type, level);
    }

    public TranqDartProjectile(Level level, LivingEntity shooter, float sedationPower, float directDamage) {
        super(ModEntities.TRANQ_DART.get(), shooter, level);
        this.sedationPower = sedationPower;
        this.directDamage = directDamage;
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    protected float getGravity() {
        return isInWater() ? 0.004f : 0.009f;
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount > 120) {
            discard();
            return;
        }
        if (level() instanceof ServerLevel sl) {
            if (tickCount % 2 == 0) {
                sl.sendParticles(ParticleTypes.GLOW, getX(), getY(), getZ(), 1, 0.03, 0.03, 0.03, 0.0);
            }
            // Generous proximity hit detection so underwater grazing shots reliably connect
            if (tickCount >= 2) {
                Entity owner = getOwner();
                List<LivingEntity> near = level().getEntitiesOfClass(LivingEntity.class,
                        getBoundingBox().inflate(0.65),
                        e -> e != owner && e.isAlive() && !e.isSpectator());
                if (!near.isEmpty()) {
                    applySedationHit(near.get(0));
                }
            }
        }
    }

    private void applySedationHit(LivingEntity living) {
        if (level().isClientSide || isRemoved()) return;
        Entity owner = getOwner();
        if (directDamage > 0f) {
            living.hurt(damageSources().thrown(this, owner), directDamage);
        }
        if (living instanceof SedatableCreature sc) {
            sc.addSedation(sedationPower);
            boolean ko = sc.isFullySedated();
            int duration = ko ? 400 : (sc.getSedation() >= sc.getMaxSedation() * 0.45f ? 260 : 200);
            int amp = ko ? 2 : 1;
            living.addEffect(new MobEffectInstance(ModEffects.SEDATED.get(), duration, amp));
            living.setDeltaMovement(Vec3.ZERO);
            if (living instanceof Mob mob) {
                mob.setTarget(null);
                mob.getNavigation().stop();
            }
            if (owner instanceof Player p) {
                String status = ko ? " §a§l[IMMOBILIZED — HARPOON TO CAPTURE!]" : " §e[STUNNED]";
                p.displayClientMessage(Component.literal("§b" + sc.getSpeciesDisplayName()
                        + " Sedation: §f" + (int) sc.getSedation() + "/" + (int) sc.getMaxSedation() + status), true);
            }
            if (ko && owner != null) {
                level().playSound(null, living.blockPosition(), SoundEvents.BEACON_DEACTIVATE,
                        net.minecraft.sounds.SoundSource.HOSTILE, 0.9f, 1.3f);
            }
        } else {
            // Works on vanilla & modded mobs too — full immobilization at amplifier 1!
            living.addEffect(new MobEffectInstance(ModEffects.SEDATED.get(), 240, 1));
            living.setDeltaMovement(Vec3.ZERO);
            if (living instanceof Mob mob) {
                mob.setTarget(null);
                mob.getNavigation().stop();
            }
            if (owner instanceof Player p) {
                p.displayClientMessage(Component.literal("§b" + living.getName().getString() + " §a§l[IMMOBILIZED 12s!]"), true);
            }
        }
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.GLOW, living.getX(), living.getY() + living.getBbHeight() * 0.6, living.getZ(), 10, 0.45, 0.45, 0.45, 0.06);
            sl.sendParticles(ParticleTypes.BUBBLE_POP, living.getX(), living.getY() + living.getBbHeight() * 0.5, living.getZ(), 8, 0.5, 0.4, 0.5, 0.04);
        }
        discard();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!level().isClientSide && result.getEntity() instanceof LivingEntity living && living != getOwner()) {
            applySedationHit(living);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide && result.getType() == HitResult.Type.BLOCK) {
            discard();
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
