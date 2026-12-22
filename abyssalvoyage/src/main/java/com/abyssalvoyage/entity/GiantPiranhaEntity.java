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

/** Shark-sized piranha that hunts ship hulls: it chews the planks off your boat block by block. */
public class GiantPiranhaEntity extends AbyssalSwimmer {
    private static final RawAnimation ANIM_SWIM = RawAnimation.begin().thenLoop("animation.giant_piranha.swim");
    private static final RawAnimation ANIM_CHOMP = RawAnimation.begin().thenLoop("animation.giant_piranha.chomp");
    private static final RawAnimation ANIM_SEDATED = RawAnimation.begin().thenLoop("animation.giant_piranha.sedated");

    public GiantPiranhaEntity(EntityType<? extends GiantPiranhaEntity> type, Level level) {
        super(type, level);
        this.xpReward = 12;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 36.0)
                .add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.MOVEMENT_SPEED, 0.34);
    }

    @Override public float getMaxSedation() { return 60.0f; }
    @Override public String getSpeciesDisplayName() { return "Giant Piranha"; }
    @Override public String getSpeciesId() { return "giant_piranha"; }

    @Override
    protected void behave() {
        CustomShipEntity ship = nearestShip(70.0);
        ServerPlayer player = nearestPlayer(60.0);
        if (ship != null && !ship.isRemoved()) {
            int cell = ship.nearestHullCell(position(), true);
            if (cell >= 0) {
                Vec3 target = ship.cellWorldPos(cell);
                double dist = position().distanceTo(target);
                setAttackingAnim(dist < 6);
                steerTo(target, 0.46 * speedScale, 0.12);
                if (dist < 2.6 && attackCooldown <= 0) {
                    ship.damageCell(cell, 4.5f);
                    ship.impulseAt(target, getDeltaMovement().scale(ship.getBody().g.totalMass * 0.15));
                    playSound(SoundEvents.PLAYER_ATTACK_STRONG, 1.0f, 0.55f);
                    attackCooldown = 12;
                }
                biteSwimmers(player);
                return;
            }
        }
        if (player != null && player.isInWater()) {
            Vec3 target = player.position().add(0, 0.6, 0);
            double dist = position().distanceTo(target);
            setAttackingAnim(dist < 6);
            steerTo(target, 0.44 * speedScale, 0.12);
            biteSwimmers(player);
            return;
        }
        setAttackingAnim(false);
        roam(0.2 * speedScale);
    }

    private void biteSwimmers(ServerPlayer player) {
        if (player != null && player.isInWater() && player.distanceToSqr(this) < 9.0 && attackCooldown <= 0) {
            player.hurt(damageSources().mobAttack(this), 6.0f);
            playSound(SoundEvents.PLAYER_ATTACK_CRIT, 1.0f, 0.5f);
            attackCooldown = 16;
        }
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        spawnAtLocation(ModItems.PIRANHA_FANG.get(), 2 + random.nextInt(3));
        spawnAtLocation(ModItems.PIRANHA_VENOM_GLAND.get(), 1 + random.nextInt(2));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<GeoAnimatable>(this, "main", 3, state -> {
            if (isFullySedated()) return state.setAndContinue(ANIM_SEDATED);
            if (isAttackingAnim()) return state.setAndContinue(ANIM_CHOMP);
            return state.setAndContinue(ANIM_SWIM);
        }));
    }
}
