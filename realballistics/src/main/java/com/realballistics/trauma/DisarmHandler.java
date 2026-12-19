package com.realballistics.trauma;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.ai.goal.RangedCrossbowAttackGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Handles dropping weapons/bows when a mob's arm is shot and suppressing ranged/melee attacks.
 */
public final class DisarmHandler {
    private DisarmHandler() {}

    public static void handleArmShot(ServerLevel level, LivingEntity target, MobTraumaData trauma, boolean rightArm, Vec3 bulletDir) {
        if (rightArm) {
            trauma.rightArmCrippled = true;
        } else {
            trauma.leftArmCrippled = true;
        }

        ItemStack mainHand = target.getMainHandItem();
        ItemStack offHand = target.getOffhandItem();

        boolean isSkeleton = target instanceof AbstractSkeleton;
        boolean isPillager = target instanceof Pillager;

        // Drop bow/crossbow/weapon when the weapon arm is hit (or either arm for skeletons/pillagers)
        if (!mainHand.isEmpty() && (rightArm || isSkeleton || isPillager
                || mainHand.getItem() instanceof BowItem || mainHand.getItem() instanceof CrossbowItem)) {
            dropWeapon(level, target, mainHand, EquipmentSlot.MAINHAND, bulletDir);
            trauma.disarmed = true;
            if (target instanceof Mob mob) {
                mob.goalSelector.removeAllGoals(g -> g instanceof RangedBowAttackGoal<?> || g instanceof RangedCrossbowAttackGoal<?>);
                mob.stopUsingItem();
            }
        } else if (!offHand.isEmpty() && !rightArm) {
            dropWeapon(level, target, offHand, EquipmentSlot.OFFHAND, bulletDir);
            trauma.disarmed = true;
        } else if (trauma.leftArmCrippled && trauma.rightArmCrippled) {
            trauma.disarmed = true;
        }

        level.playSound(null, target.getX(), target.getY() + 1.0, target.getZ(),
                SoundEvents.BONE_BLOCK_BREAK, SoundSource.HOSTILE, 0.9f, 1.15f);
    }

    private static void dropWeapon(ServerLevel level, LivingEntity target, ItemStack stack, EquipmentSlot slot, Vec3 bulletDir) {
        ItemStack copy = stack.copy();
        target.setItemSlot(slot, ItemStack.EMPTY);
        Vec3 spawnPos = target.position().add(0, target.getBbHeight() * 0.65, 0);
        ItemEntity drop = new ItemEntity(level, spawnPos.x, spawnPos.y, spawnPos.z, copy);
        drop.setDeltaMovement(
                bulletDir.x * 0.25 + (level.random.nextDouble() - 0.5) * 0.14,
                0.26 + level.random.nextDouble() * 0.12,
                bulletDir.z * 0.25 + (level.random.nextDouble() - 0.5) * 0.14
        );
        drop.setPickUpDelay(15);
        level.addFreshEntity(drop);
    }

    public static boolean cannotAttack(LivingEntity entity, MobTraumaData trauma) {
        if (trauma == null) return false;
        if (trauma.clutchingChest) return true;
        if (trauma.leftArmCrippled && trauma.rightArmCrippled) return true;
        if (trauma.disarmed && (entity instanceof AbstractSkeleton || entity instanceof Pillager)) return true;
        // Single crippled dominant arm blocks melee hits too for realism
        return trauma.rightArmCrippled;
    }
}
