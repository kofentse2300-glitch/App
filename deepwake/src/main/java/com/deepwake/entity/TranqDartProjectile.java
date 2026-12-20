package com.deepwake.entity;

import com.deepwake.registry.ModEffects;
import com.deepwake.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.network.NetworkHooks;

public class TranqDartProjectile extends ThrowableProjectile {
    private float sedationPower = 24.0f;
    private float directDamage = 3.5f;

    public TranqDartProjectile(EntityType<? extends TranqDartProjectile> type, Level level) {
        super(type, level);
    }

    public TranqDartProjectile(Level level, LivingEntity shooter, float sedationPower, float directDamage) {
        super(ModEntities.TRANQ_DART.get(), shooter, level);
        this.sedationPower = sedationPower;
        this.directDamage = directDamage;
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    protected float getGravity() {
        return 0.012f;
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount > 100) discard();
        if (level() instanceof ServerLevel sl && tickCount % 2 == 0) {
            sl.sendParticles(ParticleTypes.GLOW, getX(), getY(), getZ(), 1, 0.02, 0.02, 0.02, 0.0);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        if (!level().isClientSide && target instanceof LivingEntity living) {
            Entity owner = getOwner();
            living.hurt(damageSources().thrown(this, owner), directDamage);
            living.addEffect(new MobEffectInstance(ModEffects.SEDATED.get(), 100, 0));
            if (living instanceof SedatableCreature sc) {
                sc.addSedation(sedationPower);
                if (owner instanceof Player p) {
                    String status = sc.isFullySedated() ? " §a[TRANQUILIZED — HARPOON TO CAPTURE!]" : "";
                    p.displayClientMessage(Component.literal("§b" + sc.getSpeciesDisplayName()
                            + " Sedation: §f" + (int) sc.getSedation() + "/" + (int) sc.getMaxSedation() + status), true);
                }
            }
            if (level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, living.getX(), living.getY() + living.getBbHeight() * 0.6, living.getZ(), 8, 0.4, 0.4, 0.4, 0.05);
            }
        }
        discard();
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide && result.getType() == HitResult.Type.BLOCK) {
            discard();
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
