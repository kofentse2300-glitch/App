package com.shangrilafrontier.entity;

import com.shangrilafrontier.core.SLFEffects;
import com.shangrilafrontier.core.SLFItems;
import com.shangrilafrontier.network.SLFNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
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

public class LycagonBossEntity extends SLFBaseMob {
    private final ServerBossEvent bossBar = new ServerBossEvent(
        Component.literal("\u00a7bColossus: Lycagon the Nightslayer"), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
    private int skillTimer = 60;

    public LycagonBossEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 480.0)
            .add(Attributes.MOVEMENT_SPEED, 0.39)
            .add(Attributes.ATTACK_DAMAGE, 14.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.85)
            .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override public boolean isBoss() { return true; }
    @Override public int getSlayXp() { return 650; }
    @Override public int getSlaySkillPoints() { return 3; }
    @Override public String getMobTitle() { return "Lycagon the Nightslayer"; }
    @Override public boolean removeWhenFarAway(double dist) { return false; }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && isAlive()) {
            bossBar.setProgress(getHealth() / getMaxHealth());
            int phase = getHealth() < getMaxHealth() * 0.5f ? 2 : 1;
            if (phase != getBossPhase()) {
                setBossPhase(phase);
                playSound(SoundEvents.WOLF_HOWL, 2.0f, 0.55f);
            }
            LivingEntity t = getTarget();
            if (t != null) {
                skillTimer--;
                if (skillTimer <= 0) {
                    skillTimer = phase == 2 ? 55 : 85;
                    Vec3 dir = t.position().subtract(position()).normalize();
                    setDeltaMovement(dir.x * (phase == 2 ? 1.85 : 1.45), 0.38, dir.z * (phase == 2 ? 1.85 : 1.45));
                    setAnimState(1);
                    playSound(SoundEvents.WOLF_GROWL, 1.8f, 0.65f);
                    if (t instanceof ServerPlayer sp) {
                        SLFNetwork.sendSlashVfx(sp, t.position().add(0, 1.0, 0), 0xFF4BE4FF, 2.2f);
                    }
                }
            }
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity le) {
            le.addEffect(new MobEffectInstance(SLFEffects.LYCAGON_MARK.get(), 600, 0));
        }
        return hit;
    }

    @Override public void startSeenByPlayer(ServerPlayer sp) { super.startSeenByPlayer(sp); bossBar.addPlayer(sp); }
    @Override public void stopSeenByPlayer(ServerPlayer sp) { super.stopSeenByPlayer(sp); bossBar.removePlayer(sp); }

    @Override
    protected void dropCustomDeathLoot(DamageSource src, int looting, boolean recentlyHit) {
        spawnAtLocation(SLFItems.NIGHTSLAYER_FANG.get());
        spawnAtLocation(SLFItems.NIGHTSLAYER_FANG.get());
        spawnAtLocation(SLFItems.LYCAGON_FANG_BLADE.get());
    }
}
