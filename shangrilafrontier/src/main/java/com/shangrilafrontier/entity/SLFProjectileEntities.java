package com.shangrilafrontier.entity;

import com.shangrilafrontier.core.SLFEffects;
import com.shangrilafrontier.core.SLFEntities;
import com.shangrilafrontier.core.SLFItems;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public final class SLFProjectileEntities {
    public static class MudGlob extends ThrowableItemProjectile {
        public MudGlob(EntityType<? extends MudGlob> type, Level level) { super(type, level); }
        public MudGlob(Level level, LivingEntity shooter) { super(SLFEntities.MUD_GLOB.get(), shooter, level); }
        @Override protected Item getDefaultItem() { return SLFItems.VORPAL_SHARD.get(); }
        @Override
        protected void onHitEntity(EntityHitResult hit) {
            super.onHitEntity(hit);
            Entity e = hit.getEntity();
            if (!level().isClientSide && e instanceof LivingEntity le && e != getOwner()) {
                le.hurt(damageSources().thrown(this, getOwner()), 4.5f);
                le.addEffect(new MobEffectInstance(SLFEffects.MUD_SLOW.get(), 100, 0));
            }
        }
        @Override protected void onHit(HitResult res) { super.onHit(res); if (!level().isClientSide) discard(); }
    }

    public static class AbyssalOrb extends ThrowableItemProjectile {
        public AbyssalOrb(EntityType<? extends AbyssalOrb> type, Level level) { super(type, level); }
        public AbyssalOrb(Level level, LivingEntity shooter) { super(SLFEntities.ABYSSAL_ORB.get(), shooter, level); }
        @Override protected Item getDefaultItem() { return SLFItems.ABYSSAL_PEARL.get(); }
        @Override protected float getGravity() { return 0.0f; }
        @Override
        protected void onHitEntity(EntityHitResult hit) {
            super.onHitEntity(hit);
            Entity e = hit.getEntity();
            if (!level().isClientSide && e instanceof LivingEntity le && e != getOwner()) {
                le.hurt(damageSources().indirectMagic(this, getOwner()), 9.5f);
            }
        }
        @Override
        public void tick() {
            super.tick();
            if (tickCount > 90) discard();
        }
        @Override protected void onHit(HitResult res) { super.onHit(res); if (!level().isClientSide) discard(); }
    }

    public static class ClearSkyBolt extends ThrowableItemProjectile {
        public ClearSkyBolt(EntityType<? extends ClearSkyBolt> type, Level level) { super(type, level); }
        public ClearSkyBolt(Level level, LivingEntity shooter) { super(SLFEntities.CLEAR_SKY_BOLT.get(), shooter, level); }
        @Override protected Item getDefaultItem() { return SLFItems.CLEARSKY_CORE.get(); }
        @Override protected float getGravity() { return 0.0f; }
        @Override
        protected void onHitEntity(EntityHitResult hit) {
            super.onHitEntity(hit);
            Entity e = hit.getEntity();
            if (!level().isClientSide && e instanceof LivingEntity le && e != getOwner()) {
                le.hurt(damageSources().indirectMagic(this, getOwner()), 12.0f);
                le.addEffect(new MobEffectInstance(SLFEffects.CLEAR_SKY_SHOCK.get(), 60, 0));
            }
        }
        @Override
        public void tick() {
            super.tick();
            if (tickCount > 75) discard();
        }
        @Override protected void onHit(HitResult res) { super.onHit(res); if (!level().isClientSide) discard(); }
    }

    private SLFProjectileEntities() {}
}
