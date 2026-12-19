package com.inkwellforge.entity.boss;

import com.inkwellforge.core.BossPhaseEngine;
import com.inkwellforge.core.BossType;
import com.inkwellforge.entity.projectile.BossAttackProjectile;
import com.inkwellforge.world.ArenaManager;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public abstract class AbstractCupBossEntity extends Monster implements GeoEntity {
    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(AbstractCupBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ACTION =
            SynchedEntityData.defineId(AbstractCupBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ACTION_TIMER =
            SynchedEntityData.defineId(AbstractCupBossEntity.class, EntityDataSerializers.INT);

    private static final RawAnimation ANIM_IDLE_1 = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ANIM_IDLE_2 = RawAnimation.begin().thenLoop("phase2_idle");
    private static final RawAnimation ANIM_IDLE_3 = RawAnimation.begin().thenLoop("phase3_idle");
    private static final RawAnimation ANIM_ATK_1 = RawAnimation.begin().thenPlay("phase1_attack");
    private static final RawAnimation ANIM_ATK_2 = RawAnimation.begin().thenPlay("phase2_attack");
    private static final RawAnimation ANIM_ATK_3 = RawAnimation.begin().thenPlay("phase3_barrage");
    private static final RawAnimation ANIM_TRANSITION = RawAnimation.begin().thenPlay("phase_transition");
    private static final RawAnimation ANIM_KO = RawAnimation.begin().thenPlayAndHold("knockout");

    private final BossType bossType;
    protected final BossPhaseEngine phaseEngine;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private double stageAnchorX;
    private double stageAnchorY;
    private double stageAnchorZ;
    private boolean anchored = false;
    private int animPhaseTicks = 0;

    protected AbstractCupBossEntity(EntityType<? extends Monster> type, Level level, BossType bossType) {
        super(type, level);
        this.bossType = bossType;
        this.phaseEngine = new BossPhaseEngine(bossType);
        this.setPersistenceRequired();
        this.noCulling = true;
    }

    public static AttributeSupplier.Builder createBaseAttributes(float maxHealth) {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, maxHealth)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_PHASE, 1);
        this.entityData.define(DATA_ACTION, 0);
        this.entityData.define(DATA_ACTION_TIMER, 0);
    }

    public BossType getBossType() { return bossType; }
    public int getPhase() { return this.entityData.get(DATA_PHASE); }
    public BossPhaseEngine getPhaseEngine() { return phaseEngine; }

    public void anchorToStage(double x, double y, double z) {
        this.stageAnchorX = x;
        this.stageAnchorY = y;
        this.stageAnchorZ = z;
        this.anchored = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) return;

        if (!anchored) {
            anchorToStage(this.getX(), this.getY(), this.getZ());
        }

        // Smooth rubber-hose stage float/bob
        double speed = phaseEngine.getSpeedMultiplier();
        double bobY = Math.sin(this.tickCount * 0.08 * speed) * (getPhase() >= 3 ? 0.55 : 0.28);
        double swayX = Math.cos(this.tickCount * 0.045 * speed) * (getPhase() >= 2 ? 2.4 : 1.0);
        this.setPos(stageAnchorX + swayX, stageAnchorY + bobY, stageAnchorZ);
        this.setDeltaMovement(Vec3.ZERO);
        this.setYRot(90.0f);
        this.yHeadRot = 90.0f;
        this.yBodyRot = 90.0f;

        if (animPhaseTicks > 0) {
            animPhaseTicks--;
            this.entityData.set(DATA_ACTION_TIMER, animPhaseTicks);
        } else if (this.entityData.get(DATA_ACTION) != 0) {
            this.entityData.set(DATA_ACTION, 0);
        }

        boolean enteredNewPhase = phaseEngine.updateHealth(this.getHealth(), this.getMaxHealth());
        if (enteredNewPhase) {
            this.entityData.set(DATA_PHASE, phaseEngine.getPhase());
            this.entityData.set(DATA_ACTION, 99);
            this.animPhaseTicks = BossPhaseEngine.TRANSITION_TICKS;
            this.entityData.set(DATA_ACTION_TIMER, animPhaseTicks);
            onEnterPhase(phaseEngine.getPhase());
        }

        phaseEngine.tick();

        Player target = this.level().getNearestPlayer(this, 42.0);
        if (target != null && phaseEngine.isReadyToAttack()) {
            int atk = phaseEngine.consumeNextAttack();
            this.entityData.set(DATA_ACTION, phaseEngine.getPhase());
            this.animPhaseTicks = 24;
            this.entityData.set(DATA_ACTION_TIMER, 24);
            performPhaseAttack(target, phaseEngine.getPhase(), atk);
        }
    }

    protected void onEnterPhase(int newPhase) {
        if (this.level() instanceof ServerLevel sl) {
            sl.playSound(null, this.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.8f, 1.2f + newPhase * 0.12f);
            sl.sendParticles(new DustParticleOptions(new Vector3f(1.0f, 0.82f, 0.28f), 2.2f),
                    this.getX(), this.getY() + 2.0, this.getZ(), 32, 1.4, 1.4, 0.6, 0.15);
            for (ServerPlayer sp : sl.players()) {
                if (sp.distanceToSqr(this) < 1800) {
                    ArenaManager.sendPopup(sp, newPhase == 2 ? "PHASE II!" : "FINAL PHASE!", bossType.getAccentColor(), 38);
                }
            }
        }
    }

    protected abstract void performPhaseAttack(Player target, int phase, int attackIndex);

    protected void fireProjectile(double dx, double dy, double speed, boolean pink, int color, int style, float damage, boolean bounce, boolean grav) {
        BossAttackProjectile proj = new BossAttackProjectile(this.level(), this, pink, color, style, damage);
        proj.setPos(this.getX() - 1.2, this.getY() + 1.8, this.stageAnchorZ);
        Vec3 dir = new Vec3(dx, dy, 0.0).normalize().scale(speed);
        proj.setDeltaMovement(dir);
        proj.setBouncing(bounce);
        proj.setHasGravity(grav);
        this.level().addFreshEntity(proj);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (phaseEngine.isTransitioning()) {
            amount *= 0.25f;
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distSq) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Phase", phaseEngine.getPhase());
        tag.putBoolean("Anchored", anchored);
        tag.putDouble("AncX", stageAnchorX);
        tag.putDouble("AncY", stageAnchorY);
        tag.putDouble("AncZ", stageAnchorZ);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Phase")) {
            int p = tag.getInt("Phase");
            this.phaseEngine.forcePhase(p);
            this.entityData.set(DATA_PHASE, p);
        }
        if (tag.getBoolean("Anchored")) {
            anchorToStage(tag.getDouble("AncX"), tag.getDouble("AncY"), tag.getDouble("AncZ"));
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "boss_ctrl", 5, state -> {
            if (this.isDeadOrDying()) {
                return state.setAndContinue(ANIM_KO);
            }
            int action = this.entityData.get(DATA_ACTION);
            int timer = this.entityData.get(DATA_ACTION_TIMER);
            if (action == 99 && timer > 0) {
                return state.setAndContinue(ANIM_TRANSITION);
            }
            if (timer > 0) {
                return state.setAndContinue(switch (action) {
                    case 2 -> ANIM_ATK_2;
                    case 3 -> ANIM_ATK_3;
                    default -> ANIM_ATK_1;
                });
            }
            return state.setAndContinue(switch (getPhase()) {
                case 2 -> ANIM_IDLE_2;
                case 3 -> ANIM_IDLE_3;
                default -> ANIM_IDLE_1;
            });
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
