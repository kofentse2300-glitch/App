package com.grandlinefruits.entity;

import com.grandlinefruits.ability.AttackStyle;
import com.grandlinefruits.ability.ComboDefinition;
import com.grandlinefruits.ability.DevilFruitAbility;
import com.grandlinefruits.registry.ModEntities;
import com.grandlinefruits.registry.ModSounds;
import com.grandlinefruits.world.TerrainDestruction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class RubberAttackEntity extends Entity implements GeoEntity {
    private static final RawAnimation STRIKE_ANIM = RawAnimation.begin().thenLoop("animation.rubber_attack.strike");

    private static final EntityDataAccessor<Integer> OWNER_ENTITY_ID = SynchedEntityData.defineId(RubberAttackEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STYLE_ORD = SynchedEntityData.defineId(RubberAttackEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MAX_TICKS = SynchedEntityData.defineId(RubberAttackEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(RubberAttackEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> RANGE = SynchedEntityData.defineId(RubberAttackEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_X = SynchedEntityData.defineId(RubberAttackEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Y = SynchedEntityData.defineId(RubberAttackEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Z = SynchedEntityData.defineId(RubberAttackEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SIDE_OFFSET = SynchedEntityData.defineId(RubberAttackEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> FLAG_HAKI = SynchedEntityData.defineId(RubberAttackEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> FLAG_FLAME = SynchedEntityData.defineId(RubberAttackEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> FLAG_NIKA = SynchedEntityData.defineId(RubberAttackEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> FLAG_LIGHTNING = SynchedEntityData.defineId(RubberAttackEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DETACHED = SynchedEntityData.defineId(RubberAttackEntity.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Set<UUID> hitEntities = new HashSet<>();

    private float damage = 6.0f;
    private float hitRadius = 1.8f;
    private float craterRadius = 0.0f;
    private float knockback = 1.2f;
    private boolean impactedTerrain = false;
    private boolean canCarveCrater = true;
    private Vec3 startAnchor = null;

    public RubberAttackEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static RubberAttackEntity fromAbility(Level level, Player owner, DevilFruitAbility ability, Vec3 dir, float sideOffset, int maxTicks) {
        return fromAbility(level, owner, ability, dir, sideOffset, maxTicks, true);
    }

    public static RubberAttackEntity fromAbility(Level level, Player owner, DevilFruitAbility ability, Vec3 dir,
                                                 float sideOffset, int maxTicks, boolean canCarveCrater) {
        RubberAttackEntity e = new RubberAttackEntity(ModEntities.RUBBER_ATTACK.get(), level);
        e.canCarveCrater = canCarveCrater;
        e.configureCommon(owner, ability.getStyle(), dir, sideOffset, maxTicks,
                ability.getRange(), ability.getDamage(), ability.getHitRadius(),
                ability.getCraterRadius(), ability.getKnockback(),
                ability.hasHaki(), ability.hasFlame(), ability.isNika(), ability.hasLightning());
        return e;
    }

    public static RubberAttackEntity fromCombo(Level level, Player owner, ComboDefinition combo, Vec3 dir, float sideOffset) {
        RubberAttackEntity e = new RubberAttackEntity(ModEntities.RUBBER_ATTACK.get(), level);
        e.canCarveCrater = false;
        float range = switch (combo.getForm()) {
            case NO_GEAR -> 4.8f;
            case GEAR_2 -> 6.0f;
            case GEAR_3 -> 6.6f;
            case GEAR_4_BOUNCE, GEAR_4_SNAKE -> 7.2f;
            case GEAR_5 -> 8.2f;
        };
        float radius = combo.getForm().ordinal() >= 2 ? 2.2f : 1.6f;
        e.configureCommon(owner, combo.getStyle(), dir, sideOffset, 7,
                range, combo.getDamage(), radius, 0.0f, combo.getKnockback(),
                combo.hasHaki(), combo.hasFlame(), combo.isNika(), false);
        return e;
    }

    private void configureCommon(Player owner, AttackStyle style, Vec3 dir, float sideOffset, int maxTicks,
                                 float range, float damage, float hitRadius, float craterRadius, float knockback,
                                 boolean haki, boolean flame, boolean nika, boolean lightning) {
        Vec3 norm = dir.lengthSqr() > 1.0E-5 ? dir.normalize() : new Vec3(0, 0, 1);
        this.entityData.set(OWNER_ENTITY_ID, owner.getId());
        this.entityData.set(STYLE_ORD, style.ordinal());
        this.entityData.set(MAX_TICKS, maxTicks);
        this.entityData.set(RANGE, range);
        this.entityData.set(DIR_X, (float) norm.x);
        this.entityData.set(DIR_Y, (float) norm.y);
        this.entityData.set(DIR_Z, (float) norm.z);
        this.entityData.set(SIDE_OFFSET, sideOffset);
        this.entityData.set(FLAG_HAKI, haki);
        this.entityData.set(FLAG_FLAME, flame);
        this.entityData.set(FLAG_NIKA, nika);
        this.entityData.set(FLAG_LIGHTNING, lightning);
        this.entityData.set(DETACHED, style == AttackStyle.LIGHTNING_SPEAR || style == AttackStyle.BAJRANG);

        float scale = switch (style) {
            case BAJRANG -> 4.6f;
            case GIGANT -> 3.4f;
            case OVERHEAD_SLAM, BAZOOKA -> 1.85f;
            case STAR_GUN -> 1.95f;
            case LIGHTNING_SPEAR -> 1.5f;
            case PISTOL, RIFLE, CULVERIN -> hitRadius > 2.8f ? 1.85f : 1.0f;
            default -> 1.15f;
        };
        this.entityData.set(SCALE, scale);
        this.damage = damage;
        this.hitRadius = hitRadius;
        this.craterRadius = craterRadius;
        this.knockback = knockback;
        this.startAnchor = computeAnchor(owner, sideOffset, style);
        this.setPos(startAnchor.x, startAnchor.y, startAnchor.z);
    }

    private static Vec3 computeAnchor(Entity owner, float sideOffset, AttackStyle style) {
        Vec3 look = owner.getLookAngle();
        Vec3 forward = look.lengthSqr() > 1.0E-5 ? look.normalize() : new Vec3(0, 0, 1);
        Vec3 right = forward.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 1.0E-4) right = new Vec3(1, 0, 0);
        else right = right.normalize();
        double yOff = (style == AttackStyle.WHIP) ? owner.getEyeHeight() * 0.52 : owner.getEyeHeight() - 0.25;
        return owner.position().add(0, yOff, 0).add(right.scale(sideOffset * 0.42));
    }

    public Vec3 getLiveOwnerAnchor(float partialTick) {
        Entity owner = level().getEntity(entityData.get(OWNER_ENTITY_ID));
        if (owner != null) {
            AttackStyle style = getStyle();
            double yOff = (style == AttackStyle.WHIP) ? owner.getEyeHeight() * 0.52 : owner.getEyeHeight() - 0.28;
            Vec3 base = owner.getPosition(partialTick).add(0, yOff, 0);
            Vec3 look = owner.getLookAngle();
            Vec3 forward = look.lengthSqr() > 1.0E-5 ? look.normalize() : new Vec3(0, 0, 1);
            Vec3 right = forward.cross(new Vec3(0, 1, 0));
            if (right.lengthSqr() < 1.0E-4) right = new Vec3(1, 0, 0);
            else right = right.normalize();
            return base.add(right.scale(entityData.get(SIDE_OFFSET) * 0.42));
        }
        return startAnchor != null ? startAnchor : this.position();
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(OWNER_ENTITY_ID, -1);
        this.entityData.define(STYLE_ORD, 0);
        this.entityData.define(MAX_TICKS, 12);
        this.entityData.define(SCALE, 1.0f);
        this.entityData.define(RANGE, 14.0f);
        this.entityData.define(DIR_X, 0.0f);
        this.entityData.define(DIR_Y, 0.0f);
        this.entityData.define(DIR_Z, 1.0f);
        this.entityData.define(SIDE_OFFSET, 0.0f);
        this.entityData.define(FLAG_HAKI, false);
        this.entityData.define(FLAG_FLAME, false);
        this.entityData.define(FLAG_NIKA, false);
        this.entityData.define(FLAG_LIGHTNING, false);
        this.entityData.define(DETACHED, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.startAnchor == null) {
            this.startAnchor = this.position();
        }
        int maxTicks = Math.max(2, entityData.get(MAX_TICKS));
        if (this.tickCount > maxTicks) {
            if (!level().isClientSide) discard();
            return;
        }

        Vec3 anchor = getLiveOwnerAnchor(1.0f);
        Vec3 dir = getDir();
        float range = entityData.get(RANGE);
        AttackStyle style = getStyle();
        float progress = Mth.clamp((float) this.tickCount / (float) maxTicks, 0.0f, 1.0f);

        Vec3 nextPos;
        if (style == AttackStyle.BAJRANG) {
            Vec3 targetCenter = anchor.add(dir.scale(Math.min(range * 0.55, 14.0)));
            double height = Mth.lerp(Math.min(1.0, progress * 1.45), 18.0, -0.5);
            nextPos = new Vec3(targetCenter.x, targetCenter.y + height, targetCenter.z);
        } else if (style == AttackStyle.OVERHEAD_SLAM || style == AttackStyle.GIGANT) {
            Vec3 targetCenter = anchor.add(dir.scale(Math.min(range * 0.5, 7.5)));
            float arc = (float) Math.sin(Math.min(1.0f, progress * 1.25f) * Math.PI);
            double yOff = progress < 0.45f ? Mth.lerp(progress / 0.45f, 1.0, 6.0) : Mth.lerp((progress - 0.45f) / 0.55f, 6.0, -1.0);
            nextPos = targetCenter.add(0, yOff + arc * 0.5, 0);
        } else if (style == AttackStyle.WHIP) {
            double angle = Mth.lerp(progress, -Math.PI * 0.6, Math.PI * 0.6);
            Vec3 right = dir.cross(new Vec3(0, 1, 0));
            if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
            else right = right.normalize();
            Vec3 sweep = dir.scale(Math.cos(angle)).add(right.scale(Math.sin(angle)));
            sweep = sweep.lengthSqr() > 1e-5 ? sweep.normalize() : dir;
            nextPos = anchor.add(sweep.scale(range * 0.68));
        } else if (style == AttackStyle.CULVERIN) {
            double ext = Math.sin(Math.min(1.0, progress * 1.15) * Math.PI);
            Vec3 right = dir.cross(new Vec3(0, 1, 0));
            if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
            else right = right.normalize();
            double zig = Math.sin(progress * Math.PI * 3.5) * 2.2;
            nextPos = anchor.add(dir.scale(range * ext)).add(right.scale(zig)).add(0, Math.cos(progress * Math.PI * 2.5) * 1.1, 0);
        } else if (style == AttackStyle.LIGHTNING_SPEAR) {
            nextPos = anchor.add(dir.scale(range * progress));
        } else {
            float ext = progress < 0.45f ? (progress / 0.45f) : (1.0f - (progress - 0.45f) / 0.55f);
            ext = (float) Math.pow(Mth.clamp(ext, 0.0f, 1.0f), 0.72);
            nextPos = anchor.add(dir.scale(range * ext));
        }

        Vec3 prevPos = position();
        this.setPos(nextPos.x, nextPos.y, nextPos.z);

        if (level().isClientSide) {
            spawnClientTrailParticles(nextPos, dir, progress);
        } else if (level() instanceof ServerLevel sl) {
            performHitCheck(sl, prevPos, nextPos, progress);
        }
    }

    private void spawnClientTrailParticles(Vec3 pos, Vec3 dir, float progress) {
        if (this.tickCount % 2 != 0 && progress < 0.42f) return;
        float sc = Math.min(2.2f, getScale());
        if (hasFlame()) {
            for (int i = 0; i < 2; i++) {
                double ox = (random.nextDouble() - 0.5) * 0.7 * sc;
                double oy = (random.nextDouble() - 0.5) * 0.7 * sc;
                double oz = (random.nextDouble() - 0.5) * 0.7 * sc;
                level().addParticle(ParticleTypes.FLAME, pos.x + ox, pos.y + oy, pos.z + oz,
                        -dir.x * 0.08, 0.04, -dir.z * 0.08);
            }
        }
        if (hasLightning()) {
            level().addParticle(ParticleTypes.ELECTRIC_SPARK,
                    pos.x + (random.nextDouble() - 0.5) * 1.1 * sc,
                    pos.y + (random.nextDouble() - 0.5) * 1.1 * sc,
                    pos.z + (random.nextDouble() - 0.5) * 1.1 * sc,
                    0, 0.03, 0);
        }
        if (isNika() || getScale() >= 1.8f) {
            level().addParticle(ParticleTypes.CLOUD,
                    pos.x + (random.nextDouble() - 0.5) * 0.8 * sc,
                    pos.y + (random.nextDouble() - 0.5) * 0.6 * sc,
                    pos.z + (random.nextDouble() - 0.5) * 0.8 * sc,
                    0, 0.02, 0);
        }
    }

    private void performHitCheck(ServerLevel level, Vec3 from, Vec3 to, float progress) {
        Entity owner = level.getEntity(entityData.get(OWNER_ENTITY_ID));
        AttackStyle style = getStyle();
        AABB box = new AABB(from, to).inflate(hitRadius);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && e != owner && !hitEntities.contains(e.getUUID()));

        for (LivingEntity target : targets) {
            hitEntities.add(target.getUUID());
            var src = owner instanceof Player p
                    ? level.damageSources().playerAttack(p)
                    : level.damageSources().generic();
            target.hurt(src, damage);

            Vec3 kbDir = to.subtract(from);
            if (kbDir.lengthSqr() < 1e-4) kbDir = getDir();
            kbDir = kbDir.lengthSqr() > 1e-5 ? kbDir.normalize() : new Vec3(0, 0, 1);
            target.push(kbDir.x * knockback, Math.max(0.28, kbDir.y * knockback + 0.35), kbDir.z * knockback);
            target.hurtMarked = true;

            if (entityData.get(FLAG_FLAME)) {
                target.setSecondsOnFire(5);
            }
            if (entityData.get(FLAG_LIGHTNING)) {
                target.hurt(level.damageSources().lightningBolt(), damage * 0.25f);
            }
        }

        if (canCarveCrater && !impactedTerrain && craterRadius > 0.4f) {
            boolean impactMoment = switch (style) {
                case BAJRANG, OVERHEAD_SLAM, GIGANT -> progress >= 0.62f;
                case LIGHTNING_SPEAR -> {
                    BlockHitResult bhr = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
                    yield bhr.getType() == HitResult.Type.BLOCK || progress >= 0.85f;
                }
                default -> {
                    BlockHitResult bhr = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
                    yield bhr.getType() == HitResult.Type.BLOCK || (progress >= 0.42f && !hitEntities.isEmpty());
                }
            };
            if (impactMoment) {
                impactedTerrain = true;
                Vec3 impactPos = to;
                if (style == AttackStyle.BAJRANG || style == AttackStyle.OVERHEAD_SLAM || style == AttackStyle.GIGANT) {
                    BlockHitResult ground = level.clip(new ClipContext(to.add(0, 2, 0), to.add(0, -10, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
                    if (ground.getType() == HitResult.Type.BLOCK) {
                        impactPos = ground.getLocation();
                    }
                }
                int broken = TerrainDestruction.carveOrganicCrater(level, impactPos, craterRadius,
                        entityData.get(FLAG_FLAME) || entityData.get(FLAG_LIGHTNING));
                if (broken > 0) {
                    level.playSound(null, impactPos.x, impactPos.y, impactPos.z,
                            ModSounds.HEAVY_IMPACT.get(), SoundSource.PLAYERS, 1.4f, 0.85f);
                }
            }
        }
    }

    public int getOwnerEntityId() { return entityData.get(OWNER_ENTITY_ID); }
    public AttackStyle getStyle() {
        AttackStyle[] vals = AttackStyle.values();
        return vals[Mth.clamp(entityData.get(STYLE_ORD), 0, vals.length - 1)];
    }
    public int getMaxTicks() { return entityData.get(MAX_TICKS); }
    public float getScale() { return entityData.get(SCALE); }
    public float getSideOffset() { return entityData.get(SIDE_OFFSET); }
    public Vec3 getDir() {
        Vec3 raw = new Vec3(entityData.get(DIR_X), entityData.get(DIR_Y), entityData.get(DIR_Z));
        return raw.lengthSqr() > 1.0E-5 ? raw.normalize() : new Vec3(0, 0, 1);
    }
    public boolean hasHaki() { return entityData.get(FLAG_HAKI); }
    public boolean hasFlame() { return entityData.get(FLAG_FLAME); }
    public boolean isNika() { return entityData.get(FLAG_NIKA); }
    public boolean hasLightning() { return entityData.get(FLAG_LIGHTNING); }
    public boolean isDetached() { return entityData.get(DETACHED); }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.damage = tag.getFloat("damage");
        this.hitRadius = tag.getFloat("hitRadius");
        this.craterRadius = tag.getFloat("craterRadius");
        this.knockback = tag.getFloat("knockback");
        this.canCarveCrater = !tag.contains("canCarveCrater") || tag.getBoolean("canCarveCrater");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("damage", damage);
        tag.putFloat("hitRadius", hitRadius);
        tag.putFloat("craterRadius", craterRadius);
        tag.putFloat("knockback", knockback);
        tag.putBoolean("canCarveCrater", canCarveCrater);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "strike", 0, state -> state.setAndContinue(STRIKE_ANIM)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
