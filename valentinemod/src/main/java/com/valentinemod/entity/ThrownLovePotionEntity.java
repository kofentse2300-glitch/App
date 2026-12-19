package com.valentinemod.entity;

import com.valentinemod.registry.ModEffects;
import com.valentinemod.registry.ModEntities;
import com.valentinemod.registry.ModItems;
import com.valentinemod.registry.ModParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;

public class ThrownLovePotionEntity extends ThrowableItemProjectile {
    public ThrownLovePotionEntity(EntityType<? extends ThrownLovePotionEntity> type, Level level) {
        super(type, level);
    }

    public ThrownLovePotionEntity(Level level, LivingEntity shooter) {
        super(ModEntities.THROWN_LOVE_POTION.get(), shooter, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.LOVE_POTION.get();
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide && this.level() instanceof ServerLevel sl) {
            AABB box = this.getBoundingBox().inflate(4.5, 2.5, 4.5);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
                if (e instanceof Player) {
                    e.addEffect(new MobEffectInstance(ModEffects.LOVES_GRACE.get(), 400, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 1));
                } else if (e instanceof Animal animal && animal.canFallInLove()) {
                    Player owner = this.getOwner() instanceof Player p ? p : null;
                    animal.setInLove(owner);
                    e.addEffect(new MobEffectInstance(ModEffects.CHARMED.get(), 200, 0));
                } else {
                    e.addEffect(new MobEffectInstance(ModEffects.CHARMED.get(), 180, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 180, 0));
                }
            }
            sl.sendParticles(ModParticles.HEART_RING.get(), this.getX(), this.getY() + 0.5, this.getZ(), 1, 0, 0, 0, 0);
            sl.sendParticles(ModParticles.FLOATING_HEART.get(), this.getX(), this.getY() + 0.4, this.getZ(), 20, 1.4, 0.7, 1.4, 0.06);
            sl.sendParticles(ModParticles.ROSE_PETAL.get(), this.getX(), this.getY() + 0.4, this.getZ(), 18, 1.5, 0.6, 1.5, 0.08);
            this.playSound(SoundEvents.SPLASH_POTION_BREAK, 1.0f, 1.2f);
            this.discard();
        }
    }
}
