package com.miraculousmod.entity;

import com.miraculousmod.core.VfxType;
import com.miraculousmod.network.ModNetwork;
import com.miraculousmod.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

public class MirageDecoyEntity extends PathfinderMob {
    private int lifeTicks = 100;
    private UUID ownerUuid;

    public MirageDecoyEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setNoAi(false);
        setPersistenceRequired();
    }

    public static MirageDecoyEntity spawn(ServerLevel level, UUID owner, Vec3 pos, int lifeTicks) {
        MirageDecoyEntity decoy = new MirageDecoyEntity(ModEntities.MIRAGE_DECOY.get(), level);
        decoy.ownerUuid = owner;
        decoy.lifeTicks = lifeTicks;
        decoy.moveTo(pos.x, pos.y, pos.z, level.random.nextFloat() * 360f, 0f);
        level.addFreshEntity(decoy);
        return decoy;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 2.0)
            .add(Attributes.MOVEMENT_SPEED, 0.25)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            lifeTicks--;
            if (tickCount % 8 == 0) {
                List<Mob> hostiles = level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(16.0),
                    m -> m instanceof Enemy && m.isAlive());
                for (Mob m : hostiles) {
                    m.setTarget(this);
                }
            }
            if (lifeTicks <= 0) {
                shatter();
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && source.getEntity() != null && source.getEntity().getUUID().equals(ownerUuid)) {
            return false;
        }
        if (!level().isClientSide) {
            shatter();
        }
        return true;
    }

    private void shatter() {
        if (level() instanceof ServerLevel sl) {
            ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, position().add(0, 1, 0), Vec3.ZERO, 2.6f, 0xFFB84D, 0xE86A17, 16);
            ModNetwork.broadcastVfx(sl, VfxType.ENERGY_ORB, position().add(0, 1, 0), Vec3.ZERO, 1.4f, 0xFFF2D6, 0xE86A17, 12);
            sl.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 0.8f, 1.6f);
        }
        discard();
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) { super.addAdditionalSaveData(tag); tag.putInt("Life", lifeTicks); }
    @Override public void readAdditionalSaveData(CompoundTag tag) { super.readAdditionalSaveData(tag); lifeTicks = tag.getInt("Life"); }
}
