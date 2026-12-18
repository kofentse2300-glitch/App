package com.shangrilafrontier.entity;

import com.shangrilafrontier.core.SLFEffects;
import com.shangrilafrontier.core.SLFItems;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class MudFrogEntity extends SLFBaseMob {
    private int spitCooldown = 50;

    public MudFrogEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 36.0)
            .add(Attributes.MOVEMENT_SPEED, 0.25)
            .add(Attributes.ATTACK_DAMAGE, 5.0)
            .add(Attributes.FOLLOW_RANGE, 26.0);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && isAlive() && getTarget() != null) {
            spitCooldown--;
            LivingEntity target = getTarget();
            double d = distanceTo(target);
            if (spitCooldown <= 0 && d > 3.5 && d < 18.0) {
                spitCooldown = 75;
                setAnimState(1);
                SLFProjectileEntities.MudGlob glob = new SLFProjectileEntities.MudGlob(level(), this);
                Vec3 dir = target.position().add(0, target.getBbHeight() * 0.5, 0).subtract(position().add(0, 0.6, 0)).normalize();
                glob.setPos(getX(), getY() + 0.6, getZ());
                glob.shoot(dir.x, dir.y + 0.14, dir.z, 1.05f, 0.6f);
                level().addFreshEntity(glob);
                playSound(SoundEvents.SLIME_SQUISH, 0.9f, 0.7f);
            }
            if (onGround() && spitCooldown % 30 == 0 && d > 2.5) {
                setDeltaMovement(getDeltaMovement().add(0, 0.36, 0));
            }
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity le) {
            le.addEffect(new MobEffectInstance(SLFEffects.MUD_SLOW.get(), 80, 0));
        }
        return hit;
    }

    @Override public int getSlayXp() { return 40; }
    @Override public String getMobTitle() { return "Secondil Mud Frog"; }

    @Override
    protected void dropCustomDeathLoot(DamageSource src, int looting, boolean recentlyHit) {
        if (random.nextFloat() < 0.55f) spawnAtLocation(SLFItems.VORPAL_SHARD.get());
    }
}
