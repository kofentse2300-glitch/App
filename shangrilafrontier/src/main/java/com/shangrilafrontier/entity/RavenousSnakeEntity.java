package com.shangrilafrontier.entity;

import com.shangrilafrontier.core.SLFItems;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class RavenousSnakeEntity extends SLFBaseMob {
    private int lungeCooldown = 60;

    public RavenousSnakeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 140.0)
            .add(Attributes.MOVEMENT_SPEED, 0.31)
            .add(Attributes.ATTACK_DAMAGE, 10.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
            .add(Attributes.FOLLOW_RANGE, 30.0);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && isAlive() && getTarget() != null) {
            lungeCooldown--;
            LivingEntity target = getTarget();
            if (lungeCooldown <= 0 && distanceTo(target) < 12.0 && distanceTo(target) > 3.0) {
                lungeCooldown = 90;
                Vec3 dir = target.position().subtract(position()).normalize();
                setDeltaMovement(dir.x * 1.15, 0.35, dir.z * 1.15);
                setAnimState(1);
            }
        }
    }

    @Override public int getSlayXp() { return 120; }
    @Override public int getSlaySkillPoints() { return 1; }
    @Override public String getMobTitle() { return "Ravenous Python"; }

    @Override
    protected void dropCustomDeathLoot(DamageSource src, int looting, boolean recentlyHit) {
        spawnAtLocation(SLFItems.VORPAL_SHARD.get());
        spawnAtLocation(SLFItems.VORPAL_SHARD.get());
        spawnAtLocation(SLFItems.VORPAL_SHARD.get());
    }
}
