package com.webslinger.entity;

import com.webslinger.registry.ModEntities;
import com.webslinger.registry.ModEffects;
import com.webslinger.registry.ModItems;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

/** Web grenade: on impact glues everything in a small radius (Webbed = slow + no jump). */
public class WebBallEntity extends ThrowableItemProjectile {
    public static final double RADIUS = 2.6;
    public static final int WEBBED_TICKS = 140;

    public WebBallEntity(EntityType<? extends WebBallEntity> type, Level level) {
        super(type, level);
    }

    public WebBallEntity(Level level, LivingEntity shooter) {
        super(ModEntities.WEB_BALL.get(), shooter, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.WEB_BALL.get();
    }

    @Override
    protected float getGravity() {
        return 0.012F; // flies almost straight
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level() instanceof ServerLevel sl) {
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class,
                    getBoundingBox().inflate(RADIUS), t -> t != getOwner() && t.isAlive())) {
                e.addEffect(new MobEffectInstance(ModEffects.WEBBED.get(), WEBBED_TICKS, 0));
            }
            sl.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.COBWEB)),
                    getX(), getY(), getZ(), 28, 0.7, 0.7, 0.7, 0.06);
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.COBWEB_PLACE,
                    SoundSource.PLAYERS, 1.0F, 1.2F);
            discard();
        }
    }
}
