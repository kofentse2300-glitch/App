package com.shangrilafrontier.entity;

import com.shangrilafrontier.core.SLFItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class CtarniddBossEntity extends SLFBaseMob {
    private final ServerBossEvent bossBar = new ServerBossEvent(
        Component.literal("\u00a7dColossus: Ctarnidd of the Abyss"), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
    private int castTimer = 65;

    public CtarniddBossEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 560.0)
            .add(Attributes.MOVEMENT_SPEED, 0.24)
            .add(Attributes.ATTACK_DAMAGE, 14.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.FOLLOW_RANGE, 50.0);
    }

    @Override public boolean isBoss() { return true; }
    @Override public int getSlayXp() { return 780; }
    @Override public int getSlaySkillPoints() { return 4; }
    @Override public String getMobTitle() { return "Ctarnidd of the Abyss"; }
    @Override public boolean removeWhenFarAway(double dist) { return false; }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && isAlive()) {
            bossBar.setProgress(getHealth() / getMaxHealth());
            int phase = getHealth() < getMaxHealth() * 0.5f ? 2 : 1;
            setBossPhase(phase);
            LivingEntity t = getTarget();
            if (t != null) {
                castTimer--;
                if (castTimer <= 0) {
                    castTimer = phase == 2 ? 52 : 76;
                    int shots = phase == 2 ? 5 : 3;
                    Vec3 dir = t.position().add(0, 1.0, 0).subtract(position().add(0, 2.5, 0)).normalize();
                    for (int i = 0; i < shots; i++) {
                        SLFProjectileEntities.AbyssalOrb orb = new SLFProjectileEntities.AbyssalOrb(level(), this);
                        orb.setPos(getX(), getY() + 2.6, getZ());
                        Vec3 d = dir.yRot((i - (shots - 1) * 0.5f) * 0.28f);
                        orb.shoot(d.x, d.y, d.z, 1.15f, 0.3f);
                        level().addFreshEntity(orb);
                    }
                    playSound(SoundEvents.ILLUSIONER_CAST_SPELL, 1.5f, 0.65f);
                }
            }
        }
    }

    @Override public void startSeenByPlayer(ServerPlayer sp) { super.startSeenByPlayer(sp); bossBar.addPlayer(sp); }
    @Override public void stopSeenByPlayer(ServerPlayer sp) { super.stopSeenByPlayer(sp); bossBar.removePlayer(sp); }

    @Override
    protected void dropCustomDeathLoot(DamageSource src, int looting, boolean recentlyHit) {
        spawnAtLocation(SLFItems.ABYSSAL_PEARL.get());
        spawnAtLocation(SLFItems.ABYSSAL_PEARL.get());
        spawnAtLocation(SLFItems.CTARNIDD_ABYSS_STAFF.get());
    }
}
