package com.abyssalvoyage.entity;

import com.abyssalvoyage.item.CapturedCreatureItem;
import com.abyssalvoyage.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/**
 * Tethered harpoon spear that reels sea creatures in and CAPTURES tranquilized/weakened
 * mythical creatures directly into a CapturedCreatureItem specimen crate!
 */
public class HarpoonEntity extends ThrowableProjectile {
    private static final EntityDataAccessor<Integer> DATA_HOOKED_ID = SynchedEntityData.defineId(HarpoonEntity.class, EntityDataSerializers.INT);

    public HarpoonEntity(EntityType<? extends HarpoonEntity> type, Level level) {
        super(type, level);
    }

    public HarpoonEntity(Level level, LivingEntity shooter) {
        super(ModEntities.HARPOON.get(), shooter, level);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_HOOKED_ID, -1);
    }

    public int getHookedEntityId() {
        return this.entityData.get(DATA_HOOKED_ID);
    }

    @Override
    protected float getGravity() {
        return getHookedEntityId() >= 0 ? 0.0f : 0.02f;
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount > 240) discard();
        if (level().isClientSide) return;

        Entity owner = getOwner();
        if (!(owner instanceof Player player)) {
            discard();
            return;
        }

        int hookedId = getHookedEntityId();
        if (hookedId >= 0) {
            Entity hooked = level().getEntity(hookedId);
            if (hooked == null || !hooked.isAlive()) {
                discard();
                return;
            }
            // Pull creature smoothly toward the player
            Vec3 pull = player.position().add(0, 1.0, 0).subtract(hooked.position());
            double dist = pull.length();
            hooked.setDeltaMovement(pull.normalize().scale(0.65));
            setPos(hooked.getX(), hooked.getY() + hooked.getBbHeight() * 0.5, hooked.getZ());

            // Capture when close AND tranquilized (or heavily weakened!)
            if (dist < 4.2 && hooked instanceof SedatableCreature sc && hooked instanceof LivingEntity living) {
                boolean weakened = living.getHealth() <= living.getMaxHealth() * 0.35f;
                if (sc.canCaptureWithHarpoon() || weakened) {
                    ItemStack crate = CapturedCreatureItem.createSpecimen(sc.getSpeciesId(), sc.getSpeciesDisplayName(), sc.getSedation());
                    if (!player.getInventory().add(crate)) {
                        player.drop(crate, false);
                    }
                    if (level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, hooked.getX(), hooked.getY() + 1.0, hooked.getZ(), 22, 0.8, 0.8, 0.8, 0.15);
                    }
                    player.playSound(SoundEvents.PLAYER_LEVELUP, 0.9f, 1.3f);
                    player.displayClientMessage(Component.literal("§a§lCAPTURED! §r§f" + sc.getSpeciesDisplayName() + " §asecured in your inventory!"), false);
                    hooked.discard();
                    discard();
                    return;
                }
            }
            if (dist < 3.0) {
                discard();
            }
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        if (level().isClientSide || target == getOwner()) return;
        if (target instanceof LivingEntity living) {
            living.hurt(damageSources().thrown(this, getOwner()), 9.0f);
            if (living instanceof SedatableCreature sc) {
                this.entityData.set(DATA_HOOKED_ID, living.getId());
                setDeltaMovement(Vec3.ZERO);
                if (getOwner() instanceof Player p) {
                    String hint = sc.canCaptureWithHarpoon() ? " §aReeling in for capture!" : " §eTranquilize it to capture!";
                    p.displayClientMessage(Component.literal("§bHarpoon hooked §f" + sc.getSpeciesDisplayName() + "!" + hint), true);
                }
                return;
            }
        }
        discard();
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide && result.getType() == HitResult.Type.BLOCK && getHookedEntityId() < 0) {
            discard();
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
