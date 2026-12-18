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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class WezaemonBossEntity extends SLFBaseMob {
    private final ServerBossEvent bossBar = new ServerBossEvent(
        Component.literal("\u00a7eColossus: Wezaemon the Tombguard"), BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.NOTCHED_12);
    private int skillTimer = 70;

    public WezaemonBossEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 620.0)
            .add(Attributes.MOVEMENT_SPEED, 0.34)
            .add(Attributes.ATTACK_DAMAGE, 16.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.95)
            .add(Attributes.FOLLOW_RANGE, 50.0);
    }

    @Override public boolean isBoss() { return true; }
    @Override public int getSlayXp() { return 850; }
    @Override public int getSlaySkillPoints() { return 4; }
    @Override public String getMobTitle() { return "Wezaemon the Tombguard"; }
    @Override public boolean removeWhenFarAway(double dist) { return false; }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && isAlive()) {
            float hpPct = getHealth() / getMaxHealth();
            bossBar.setProgress(hpPct);
            int phase = hpPct < 0.33f ? 3 : (hpPct < 0.66f ? 2 : 1);
            if (phase != getBossPhase()) {
                setBossPhase(phase);
                playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 1.8f, 1.0f);
                for (ServerPlayer sp : bossBar.getPlayers()) {
                    sp.sendSystemMessage(Component.literal(phase == 2
                        ? "\u00a7e[Wezaemon] Phase II — Kirin Assault Engaged!"
                        : "\u00a7b[Wezaemon] Phase III — Clear Sky (Seiten Taisei)!"));
                }
            }
            LivingEntity t = getTarget();
            if (t != null) {
                skillTimer--;
                if (skillTimer <= 0) {
                    skillTimer = phase == 3 ? 48 : (phase == 2 ? 68 : 88);
                    setAnimState(phase);
                    if (phase >= 2) {
                        int count = phase == 3 ? 3 : 1;
                        Vec3 baseDir = t.position().add(0, 1.1, 0).subtract(position().add(0, 1.8, 0)).normalize();
                        for (int i = 0; i < count; i++) {
                            SLFProjectileEntities.ClearSkyBolt bolt = new SLFProjectileEntities.ClearSkyBolt(level(), this);
                            bolt.setPos(getX(), getY() + 2.0, getZ());
                            Vec3 d = baseDir.yRot((i - (count - 1) * 0.5f) * 0.25f);
                            bolt.shoot(d.x, d.y, d.z, 1.65f, 0.2f);
                            level().addFreshEntity(bolt);
                        }
                        playSound(SoundEvents.TRIDENT_THUNDER, 1.1f, 1.25f);
                        if (phase == 3 && t instanceof ServerPlayer sp) {
                            sp.addEffect(new MobEffectInstance(SLFEffects.CLEAR_SKY_SHOCK.get(), 80, 0));
                            SLFNetwork.sendSlashVfx(sp, t.position().add(0, 1.2, 0), 0xFF88D4FF, 2.8f);
                        }
                    } else {
                        Vec3 dir = t.position().subtract(position()).normalize();
                        setDeltaMovement(dir.x * 1.2, 0.2, dir.z * 1.2);
                        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, 0.7f);
                    }
                }
            }
        }
    }

    @Override public void startSeenByPlayer(ServerPlayer sp) { super.startSeenByPlayer(sp); bossBar.addPlayer(sp); }
    @Override public void stopSeenByPlayer(ServerPlayer sp) { super.stopSeenByPlayer(sp); bossBar.removePlayer(sp); }

    @Override
    protected void dropCustomDeathLoot(DamageSource src, int looting, boolean recentlyHit) {
        spawnAtLocation(SLFItems.CLEARSKY_CORE.get());
        spawnAtLocation(SLFItems.CLEARSKY_CORE.get());
        spawnAtLocation(SLFItems.WEZAEMON_ODACHI.get());
    }
}
