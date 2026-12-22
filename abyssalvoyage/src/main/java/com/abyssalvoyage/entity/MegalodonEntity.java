package com.abyssalvoyage.entity;

import com.abyssalvoyage.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;

/**
 * Colossal prehistoric shark. It stalks deep, then charges your ship (or you), ramming the hull
 * and biting swimmers. Tranquilize it to stop it.
 */
public class MegalodonEntity extends AbyssalSwimmer {
    private static final RawAnimation ANIM_SWIM = RawAnimation.begin().thenLoop("animation.megalodon.swim");
    private static final RawAnimation ANIM_BITE = RawAnimation.begin().thenLoop("animation.megalodon.bite");
    private static final RawAnimation ANIM_SEDATED = RawAnimation.begin().thenLoop("animation.megalodon.sedated");

    private int retreatTicks;
    private int stalkTicks;

    public MegalodonEntity(EntityType<? extends MegalodonEntity> type, Level level) {
        super(type, level);
        this.xpReward = 35;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 110.0)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.42);
    }

    @Override public float getMaxSedation() { return 120.0f; }
    @Override public String getSpeciesDisplayName() { return "Megalodon"; }
    @Override public String getSpeciesId() { return "megalodon"; }

    @Override
    protected void behave() {
        if (retreatTicks > 0) {
            retreatTicks--;
            setAttackingAnim(false);
            Vec3 away = new Vec3(getX() + getDeltaMovement().x * 30, surfaceY() - cruiseDepth - 4, getZ() + getDeltaMovement().z * 30);
            steerTo(away, 0.28 * speedScale, 0.06);
            return;
        }
        ServerPlayer player = nearestPlayer(80.0);
        if (player == null) {
            setAttackingAnim(false);
            roam(0.16 * speedScale);
            return;
        }
        CustomShipEntity ship = shipNear(player);
        Vec3 aim;
        int cell = -1;
        if (ship != null && !(player.isInWater() && player.distanceToSqr(this) < 144)) {
            cell = ship.nearestHullCell(position(), true);
            aim = cell >= 0 ? ship.cellWorldPos(cell) : ship.position().add(0, -2, 0);
        } else {
            aim = player.position().add(0, player.isInWater() ? 0.6 : -1.5, 0);
            if (!player.isInWater()) aim = new Vec3(aim.x, Math.min(aim.y, surfaceY() - 2.0), aim.z);
        }
        double dist = position().distanceTo(aim);
        stalkTicks++;
        if (dist > 34) {
            // approach at depth, then circle in
            Vec3 deep = new Vec3(aim.x, Math.min(aim.y, surfaceY() - 9.0), aim.z);
            steerTo(deep, 0.30 * speedScale, 0.05);
            setAttackingAnim(false);
        } else {
            setAttackingAnim(dist < 12);
            steerTo(aim, 0.52 * speedScale, 0.10);
        }
        if (dist < 4.0 && attackCooldown <= 0) {
            bite(player, ship, cell, aim);
        }
    }

    private void bite(ServerPlayer player, CustomShipEntity ship, int cell, Vec3 aim) {
        Vec3 dir = getDeltaMovement().lengthSqr() > 1e-4 ? getDeltaMovement().normalize() : aim.subtract(position()).normalize();
        if (ship != null && cell >= 0) {
            ship.damageCell(cell, 15.0f);
            ship.impulseAt(aim, dir.scale(ship.getBody().g.totalMass * 2.2));
            ship.applyKrakenSlam(random.nextBoolean() ? 1f : -1f, 7.0f);
        }
        if (player.isInWater() && player.distanceToSqr(this) < 30) {
            player.hurt(damageSources().mobAttack(this), 10.0f);
        }
        playSound(SoundEvents.EVOKER_FANGS_ATTACK, 1.5f, 0.6f);
        attackCooldown = 46;
        retreatTicks = 36;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        spawnAtLocation(ModItems.MEGALODON_TOOTH.get(), 1 + random.nextInt(3));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<GeoAnimatable>(this, "main", 4, state -> {
            if (isFullySedated()) return state.setAndContinue(ANIM_SEDATED);
            if (isAttackingAnim()) return state.setAndContinue(ANIM_BITE);
            return state.setAndContinue(ANIM_SWIM);
        }));
    }
}
