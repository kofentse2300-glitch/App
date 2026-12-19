package com.tacticalarmory.injury;

import com.tacticalarmory.network.ModNetwork;
import com.tacticalarmory.network.SyncMobInjuryPacket;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.UUID;

public final class MobInjuryManager {
    private static final String NBT_KEY = "TacticalArmoryInjury";
    private static final UUID INJURY_SPEED_UUID = UUID.fromString("8a91e3b4-7c25-4e9f-a1b2-3c4d5e6f7081");

    public static MobInjuryState getState(LivingEntity entity) {
        CompoundTag data = entity.getPersistentData();
        MobInjuryState state = new MobInjuryState();
        if (data.contains(NBT_KEY)) {
            state.load(data.getCompound(NBT_KEY));
        }
        return state;
    }

    public static void saveState(LivingEntity entity, MobInjuryState state) {
        entity.getPersistentData().put(NBT_KEY, state.save());
        applySpeedModifier(entity, state);
        if (!entity.level().isClientSide) {
            ModNetwork.CHANNEL.send(
                    PacketDistributor.TRACKING_ENTITY.with(() -> entity),
                    new SyncMobInjuryPacket(entity.getId(), state.save())
            );
        }
    }

    public static MobInjuryState registerHit(LivingEntity target, HitZone zone, Vec3 hitPos) {
        MobInjuryState state = getState(target);
        ItemStack mainHand = target.getMainHandItem();
        ItemStack offHand = target.getOffhandItem();
        boolean holdsRanged = isRangedWeapon(mainHand) || isRangedWeapon(offHand);

        boolean dropWeapon = state.applyHit(zone, holdsRanged);

        // Drop bow/crossbow when arm is shot
        if (dropWeapon && !target.level().isClientSide) {
            if (isRangedWeapon(mainHand)) {
                dropItemFromEntity(target, mainHand.copy());
                target.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                if (target instanceof Mob mob) {
                    mob.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
                }
            } else if (isRangedWeapon(offHand)) {
                dropItemFromEntity(target, offHand.copy());
                target.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            }
            target.level().playSound(null, target.blockPosition(), SoundEvents.ITEM_BREAK, SoundSource.HOSTILE, 0.9F, 1.25F);
        }

        // Chest shot collapses the mob immediately & locks movement
        if (zone == HitZone.CHEST) {
            target.setDeltaMovement(Vec3.ZERO);
            if (target instanceof Mob mob) {
                mob.getNavigation().stop();
                mob.setTarget(null);
            }
        }

        // Head shot snaps head back & applies knockback impulse
        if (zone == HitZone.HEAD) {
            target.setXRot(-65.0F);
            target.xRotO = -65.0F;
        }

        if (target.level() instanceof ServerLevel sl) {
            spawnBloodBurst(sl, hitPos.x, hitPos.y, hitPos.z, zone == HitZone.HEAD ? 18 : 10);
        }

        saveState(target, state);
        return state;
    }

    public static void tickEntity(LivingEntity entity) {
        if (entity.level().isClientSide || !entity.isAlive()) return;
        if (!entity.getPersistentData().contains(NBT_KEY)) return;

        MobInjuryState state = getState(entity);
        if (!state.hasAnyInjury()) return;

        boolean bleedDmg = state.tick();
        if (state.chestWounded) {
            entity.setDeltaMovement(entity.getDeltaMovement().multiply(0.05, 1.0, 0.05));
            if (entity instanceof Mob mob) {
                mob.getNavigation().stop();
            }
            if (entity.level() instanceof ServerLevel sl && entity.tickCount % 5 == 0) {
                spawnBloodBurst(sl, entity.getX(), entity.getY() + 0.35, entity.getZ(), 4);
            }
            if (bleedDmg) {
                entity.hurt(entity.damageSources().magic(), 2.5F);
            }
        }

        entity.getPersistentData().put(NBT_KEY, state.save());
        applySpeedModifier(entity, state);
        if (entity.tickCount % 10 == 0) {
            ModNetwork.CHANNEL.send(
                    PacketDistributor.TRACKING_ENTITY.with(() -> entity),
                    new SyncMobInjuryPacket(entity.getId(), state.save())
            );
        }
    }

    private static void applySpeedModifier(LivingEntity entity, MobInjuryState state) {
        AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        speed.removeModifier(INJURY_SPEED_UUID);
        float mult = state.movementSpeedMultiplier();
        if (mult < 0.999F) {
            speed.addTransientModifier(new AttributeModifier(
                    INJURY_SPEED_UUID,
                    "Tactical Armory Limb Injury",
                    mult - 1.0F,
                    AttributeModifier.Operation.MULTIPLY_TOTAL
            ));
        }
    }

    private static boolean isRangedWeapon(ItemStack stack) {
        return stack.getItem() instanceof BowItem || stack.getItem() instanceof CrossbowItem;
    }

    private static void dropItemFromEntity(LivingEntity entity, ItemStack stack) {
        ItemEntity drop = new ItemEntity(entity.level(), entity.getX(), entity.getY() + entity.getBbHeight() * 0.6, entity.getZ(), stack);
        drop.setDeltaMovement((entity.getRandom().nextDouble() - 0.5) * 0.25, 0.22, (entity.getRandom().nextDouble() - 0.5) * 0.25);
        drop.setPickUpDelay(10);
        entity.level().addFreshEntity(drop);
    }

    public static void spawnBloodBurst(ServerLevel level, double x, double y, double z, int count) {
        BlockParticleOption blood = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState());
        level.sendParticles(blood, x, y, z, count, 0.14, 0.14, 0.14, 0.12);
    }

    private MobInjuryManager() {}
}
