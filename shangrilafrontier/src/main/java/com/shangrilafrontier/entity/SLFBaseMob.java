package com.shangrilafrontier.entity;

import com.shangrilafrontier.network.SLFNetwork;
import com.shangrilafrontier.world.SLFPlayerData;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public abstract class SLFBaseMob extends Monster {
    private static final EntityDataAccessor<Integer> DATA_PHASE =
        SynchedEntityData.defineId(SLFBaseMob.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ANIM_STATE =
        SynchedEntityData.defineId(SLFBaseMob.class, EntityDataSerializers.INT);

    public int actionTicks = 0;

    protected SLFBaseMob(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_PHASE, 1);
        entityData.define(DATA_ANIM_STATE, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.85));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0f));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public int getBossPhase() { return entityData.get(DATA_PHASE); }
    public void setBossPhase(int p) { entityData.set(DATA_PHASE, p); }
    public int getAnimState() { return entityData.get(DATA_ANIM_STATE); }
    public void setAnimState(int s) { entityData.set(DATA_ANIM_STATE, s); }

    public boolean isBoss() { return false; }
    public int getSlayXp() { return 25; }
    public int getSlaySkillPoints() { return 0; }
    public String getMobTitle() { return "Monster"; }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && source.getEntity() instanceof ServerPlayer sp) {
            SLFPlayerData.addXp(sp, getSlayXp());
            if (getSlaySkillPoints() > 0) {
                SLFPlayerData.addSkillPoints(sp, getSlaySkillPoints());
            }
            SLFPlayerData.onMobKilled(sp, this);
            SLFNetwork.syncPlayer(sp);
        }
        super.die(source);
    }

    public static void addBasicPassiveGoals(Mob mob) {
        mob.goalSelector.addGoal(0, new FloatGoal(mob));
        mob.goalSelector.addGoal(5, new LookAtPlayerGoal(mob, Player.class, 10.0f));
        mob.goalSelector.addGoal(6, new RandomLookAroundGoal(mob));
    }
}
