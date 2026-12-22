package com.abyssalvoyage.entity;

import com.abyssalvoyage.registry.ModEntities;
import com.abyssalvoyage.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.core.animation.AnimatableManager;

import java.util.List;

/**
 * The hidden body of a kraken. It lurks far below and never shows itself; it only reaches up with
 * tentacles around your ship. Hurting its tentacles hurts it; kill or tranquilize it to be free.
 */
public class KrakenEntity extends AbyssalSwimmer {
    private int spawnTimer = 40;

    public KrakenEntity(EntityType<? extends KrakenEntity> type, Level level) {
        super(type, level);
        this.xpReward = 90;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 160.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override public float getMaxSedation() { return 200.0f; }
    @Override public String getSpeciesDisplayName() { return "Kraken"; }
    @Override public String getSpeciesId() { return "kraken"; }

    @Override
    protected void behave() {
        ServerPlayer player = nearestPlayer(90.0);
        if (player == null) {
            roam(0.12 * speedScale);
            return;
        }
        CustomShipEntity ship = shipNear(player);
        Vec3 focus = ship != null ? ship.position() : player.position();
        double surf = surfaceY();
        double floor = floorY(focus.x, focus.z);
        double depth = Math.max(floor + 5, surf - 34);
        Vec3 lurk = new Vec3(focus.x, Math.min(depth, surf - 14), focus.z);
        double horiz = Math.hypot(focus.x - getX(), focus.z - getZ());
        if (horiz > 10) steerTo(lurk, 0.32 * speedScale, 0.06);
        else setDeltaMovement(getDeltaMovement().scale(0.85));

        if (horiz < 60 && --spawnTimer <= 0) {
            spawnTimer = 34 + random.nextInt(30);
            raiseTentacle(focus, ship != null ? ship.getBoundingBox().getXsize() : 3.0);
        }
    }

    private void raiseTentacle(Vec3 focus, double shipSize) {
        if (!(level() instanceof ServerLevel sl)) return;
        List<KrakenTentacleEntity> mine = sl.getEntitiesOfClass(KrakenTentacleEntity.class, getBoundingBox().inflate(120.0),
                t -> getUUID().equals(t.getOwnerId()));
        int max = getHealth() < getMaxHealth() * 0.5f ? 5 : 3;
        if (mine.size() >= max) return;
        double ang = random.nextDouble() * Math.PI * 2;
        double r = Math.max(4.5, shipSize * 0.5 + 3.5) + random.nextDouble() * 2.0;
        double x = focus.x + Math.cos(ang) * r, z = focus.z + Math.sin(ang) * r;
        KrakenTentacleEntity t = ModEntities.KRAKEN_TENTACLE.get().create(sl);
        if (t == null) return;
        t.moveTo(x, surfaceY() - 6, z, (float) Math.toDegrees(ang) + 90f, 0f);
        t.setup(this, x, z);
        sl.addFreshEntity(t);
        if (mine.isEmpty()) {
            for (ServerPlayer p : sl.players()) {
                if (p.distanceToSqr(focus.x, focus.y, focus.z) < 80 * 80) {
                    p.displayClientMessage(Component.literal("§4§lSomething enormous stirs beneath the waves..."), true);
                }
            }
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel sl) {
            for (KrakenTentacleEntity t : sl.getEntitiesOfClass(KrakenTentacleEntity.class, getBoundingBox().inflate(150.0),
                    x -> getUUID().equals(x.getOwnerId()))) {
                t.discard();
            }
        }
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        spawnAtLocation(ModItems.KRAKEN_SUCKER.get(), 3 + random.nextInt(4));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // invisible body: nothing to animate
    }
}
