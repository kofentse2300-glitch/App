package com.inkwellforge.entity.projectile;

import com.inkwellforge.core.ParryEvaluator;
import com.inkwellforge.entity.boss.AbstractCupBossEntity;
import com.inkwellforge.registry.InkwellEntities;
import com.inkwellforge.world.ArenaManager;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class BossAttackProjectile extends Projectile {
    private static final EntityDataAccessor<Boolean> DATA_PINK =
            SynchedEntityData.defineId(BossAttackProjectile.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_COLOR =
            SynchedEntityData.defineId(BossAttackProjectile.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_STYLE =
            SynchedEntityData.defineId(BossAttackProjectile.class, EntityDataSerializers.INT);

    private boolean parried = false;
    private boolean bouncing = false;
    private boolean gravity = false;
    private float damage = 3.0f;
    private int ageTicks = 0;

    public BossAttackProjectile(EntityType<? extends BossAttackProjectile> type, Level level) {
        super(type, level);
    }

    public BossAttackProjectile(Level level, Entity owner, boolean pinkParryable, int colorHex, int style, float damage) {
        this(InkwellEntities.BOSS_PROJECTILE.get(), level);
        this.setOwner(owner);
        this.entityData.set(DATA_PINK, pinkParryable);
        this.entityData.set(DATA_COLOR, pinkParryable ? 0xFF5CE1 : colorHex);
        this.entityData.set(DATA_STYLE, style);
        this.damage = damage;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_PINK, false);
        this.entityData.define(DATA_COLOR, 0xFF7B2F);
        this.entityData.define(DATA_STYLE, 0);
    }

    public boolean isPinkParryable() { return this.entityData.get(DATA_PINK); }
    public int getColorHex() { return this.entityData.get(DATA_COLOR); }
    public int getStyle() { return this.entityData.get(DATA_STYLE); }
    public boolean isParried() { return parried; }
    public void setBouncing(boolean bouncing) { this.bouncing = bouncing; }
    public void setHasGravity(boolean gravity) { this.gravity = gravity; }

    public boolean tryParry(ServerPlayer player) {
        if (!ParryEvaluator.canParry(isPinkParryable(), parried, player.distanceToSqr(this))) {
            return false;
        }
        this.parried = true;
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(new DustParticleOptions(new Vector3f(1.0f, 0.42f, 0.88f), 2.0f),
                    this.getX(), this.getY(), this.getZ(), 18, 0.4, 0.4, 0.4, 0.12);
        }
        this.discard();
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        ageTicks++;
        if (ageTicks > 120) {
            this.discard();
            return;
        }
        if (gravity) {
            this.setDeltaMovement(this.getDeltaMovement().add(0, -0.045, 0));
        }
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hit.getType() != HitResult.Type.MISS) {
            this.onHit(hit);
        }
        Vec3 pos = this.position().add(this.getDeltaMovement());
        this.setPos(pos.x, pos.y, pos.z);

        if (this.level().isClientSide()) {
            int hex = getColorHex();
            float r = ((hex >> 16) & 0xFF) / 255.0f;
            float g = ((hex >> 8) & 0xFF) / 255.0f;
            float b = (hex & 0xFF) / 255.0f;
            this.level().addParticle(new DustParticleOptions(new Vector3f(r, g, b), isPinkParryable() ? 1.55f : 1.15f),
                    this.getX(), this.getY(), this.getZ(), 0, 0, 0);
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        if (!super.canHitEntity(target)) return false;
        return !(target instanceof AbstractCupBossEntity) && !(target instanceof BossAttackProjectile);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (this.level().isClientSide() || parried) return;
        if (result.getEntity() instanceof ServerPlayer player) {
            if (ArenaManager.isPlayerInvulnerable(player)) {
                this.discard();
                return;
            }
            player.hurt(this.damageSources().mobProjectile(this, null), damage);
            ArenaManager.sendPopup(player, "OUCH!", 0xFF5555, 16);
            this.discard();
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        if (hit.getType() == HitResult.Type.BLOCK) {
            if (bouncing) {
                Vec3 v = this.getDeltaMovement();
                this.setDeltaMovement(v.x, Math.max(0.45, Math.abs(v.y) * 0.9), v.z);
                return;
            }
            if (!this.level().isClientSide()) {
                this.discard();
            }
            return;
        }
        super.onHit(hit);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(DATA_PINK, tag.getBoolean("Pink"));
        this.entityData.set(DATA_COLOR, tag.getInt("Color"));
        this.entityData.set(DATA_STYLE, tag.getInt("Style"));
        this.damage = tag.getFloat("Dmg");
        this.parried = tag.getBoolean("Parried");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("Pink", isPinkParryable());
        tag.putInt("Color", getColorHex());
        tag.putInt("Style", getStyle());
        tag.putFloat("Dmg", this.damage);
        tag.putBoolean("Parried", parried);
    }
}
