package com.valentinemod.entity;

import com.valentinemod.core.ValentineLogic;
import com.valentinemod.registry.ModEffects;
import com.valentinemod.registry.ModEntities;
import com.valentinemod.registry.ModParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;

public class HeartArrowEntity extends AbstractArrow {
    private float arrowPower = 1.0f;

    public HeartArrowEntity(EntityType<? extends HeartArrowEntity> type, Level level) {
        super(type, level);
    }

    public HeartArrowEntity(Level level, LivingEntity shooter) {
        super(ModEntities.HEART_ARROW.get(), shooter, level);
        this.pickup = Pickup.DISALLOWED;
    }

    public void setArrowPower(float power) {
        this.arrowPower = power;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide && !this.inGround) {
            this.level().addParticle(ModParticles.FLOATING_HEART.get(),
                    this.getX(), this.getY(), this.getZ(), 0.0, 0.02, 0.0);
            if (this.tickCount % 2 == 0) {
                this.level().addParticle(ModParticles.GOLDEN_SPARKLE.get(),
                        this.getX(), this.getY(), this.getZ(), 0.0, 0.0, 0.0);
            }
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity hit = result.getEntity();
        Entity owner = this.getOwner();
        if (!this.level().isClientSide && hit instanceof LivingEntity living) {
            boolean friendly = (living instanceof Player)
                    || (living instanceof TamableAnimal pet && pet.isTame() && pet.getOwner() == owner);
            if (friendly && owner != living) {
                float heal = ValentineLogic.cupidArrowHeal(this.arrowPower);
                living.heal(heal);
                living.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 0));
                living.addEffect(new MobEffectInstance(ModEffects.LOVES_GRACE.get(), 160, 0));
                this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 1.5f);
                if (this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ModParticles.FLOATING_HEART.get(),
                            living.getX(), living.getY() + 1.2, living.getZ(), 8, 0.35, 0.3, 0.35, 0.04);
                }
                this.discard();
                return;
            }
            double dist = owner != null ? owner.distanceTo(living) : 0.0;
            int charmTicks = ValentineLogic.charmDurationTicks(this.arrowPower, dist);
            living.addEffect(new MobEffectInstance(ModEffects.CHARMED.get(), charmTicks, 0));
            living.addEffect(new MobEffectInstance(MobEffects.GLOWING, charmTicks, 0));
            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ModParticles.HEART_RING.get(),
                        living.getX(), living.getY() + 1.0, living.getZ(), 1, 0, 0, 0, 0);
                sl.sendParticles(ModParticles.FLOATING_HEART.get(),
                        living.getX(), living.getY() + 1.2, living.getZ(), 10, 0.4, 0.35, 0.4, 0.05);
            }
        }
        super.onHitEntity(result);
    }

    @Override
    protected ItemStack getPickupItem() {
        return new ItemStack(Items.ARROW);
    }

}
