package dev.regen.entity;

import dev.regen.Body;
import dev.regen.Regen;
import dev.regen.Regenesis;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.Optional;
import java.util.UUID;

/** A limb that has come off: it tumbles, bounces, bleeds, and monsters like to eat it. */
public class SeveredPart extends Entity {
    private static final EntityDataAccessor<Integer> PART = SynchedEntityData.defineId(SeveredPart.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(SeveredPart.class, EntityDataSerializers.OPTIONAL_UUID);

    public float spinX, spinZ, prevSpinX, prevSpinZ;
    private boolean recalled, bait;
    private int chewing;

    public SeveredPart(EntityType<?> type, Level level) {
        super(type, level);
    }

    /** Game time until which a monster is too busy with a limb to pick a target. */
    public static final String LURE = "regenesisLure";

    public static void spawn(ServerPlayer p, int part, double y, boolean bait) {
        SeveredPart s = new SeveredPart(Regenesis.SEVERED.get(), p.level());
        s.entityData.set(PART, part);
        s.bait = bait;
        s.entityData.set(OWNER, Optional.of(p.getUUID()));
        s.setPos(p.getX(), y, p.getZ());
        var r = p.getRandom();
        s.setDeltaMovement((r.nextDouble() - 0.5) * 0.55, 0.25 + r.nextDouble() * 0.2, (r.nextDouble() - 0.5) * 0.55);
        p.level().addFreshEntity(s);
    }

    public int part() {
        return entityData.get(PART);
    }

    public UUID owner() {
        return entityData.get(OWNER).orElse(null);
    }

    public boolean bait() {
        return bait;
    }

    public boolean recall(ServerPlayer p) {
        if (!p.getUUID().equals(owner()) || !Regen.body(p).gone[part()]) return false;
        recalled = true;
        noPhysics = true;
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        prevSpinX = spinX;
        prevSpinZ = spinZ;
        if (!onGround()) {
            spinX += 23;
            spinZ += 11;
        } else {
            // settle flat
            spinX += (Math.round((spinX - 90) / 180f) * 180 + 90 - spinX) * 0.3f;
            spinZ *= 0.7f;
        }
        if (level() instanceof ServerLevel level) serverTick(level);
        if (recalled) {
            move(MoverType.SELF, getDeltaMovement());
            return;
        }
        Vec3 v = getDeltaMovement().add(0, -0.045, 0);
        move(MoverType.SELF, v);
        if (onGround()) v = new Vec3(v.x * 0.6, v.y < -0.18 ? -v.y * 0.35 : 0, v.z * 0.6);
        if (isInLava()) v = new Vec3(v.x * 0.5, 0.04, v.z * 0.5);
        setDeltaMovement(v);
    }

    private void serverTick(ServerLevel level) {
        if (recalled) {
            Entity p = level.getPlayerByUUID(owner());
            if (!(p instanceof ServerPlayer sp)) {
                discard();
                return;
            }
            Vec3 to = p.position().add(0, 1, 0).subtract(position());
            if (to.length() < 1.1) {
                Regen.restore(sp, part());
                dev.regen.net.Net.sync(sp, Regen.body(sp));
                discard();
            } else {
                setDeltaMovement(to.normalize().scale(Math.min(0.9, to.length())));
                Regen.blood(level, getX(), getY(), getZ(), 1, 0.05, 0.02);
            }
            return;
        }
        if (tickCount > (bait ? 2400 : 600)) discard();
        if (tickCount < 100 && tickCount % (tickCount < 30 ? 2 : 6) == 0) Regen.blood(level, getX(), getY() + 0.2, getZ(), 3, 0.08, 0.05);
        if (tickCount < 80 && tickCount % 10 == 0 && onGround())
            level.sendParticles(Regenesis.POOL.get(), getX(), getY() + 0.02, getZ(), 1, 0.25, 0, 0.25, 0);
        if (tickCount > (bait ? 30 : 60) && tickCount % 10 == 0) feed(level);
    }

    /** A monster that reaches a severed part eats it and gets stronger. */
    private void feed(ServerLevel level) {
        for (Monster m : level.getEntitiesOfClass(Monster.class, getBoundingBox().inflate(bait ? 12 : 6, 3, bait ? 12 : 6))) {
            if (bait) {
                // a dropped limb is irresistible: it forgets whoever it was chasing
                m.getPersistentData().putLong(LURE, level.getGameTime() + 15);
                m.setTarget(null);
            }
            if (m.distanceTo(this) > 1.6 + m.getBbWidth() / 2) {
                if (bait || m.getTarget() == null) m.getNavigation().moveTo(this, 1.1);
                continue;
            }
            m.getNavigation().stop();
            Regen.blood(level, getX(), getY() + 0.3, getZ(), 12, 0.2, 0.08);
            level.playSound(null, blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.HOSTILE, 1, 0.6f);
            if (++chewing >= 4) {
                m.heal(8);
                m.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600));
                m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600));
                if (level.getPlayerByUUID(owner()) instanceof ServerPlayer p) {
                    Regen.body(p).eater = m.getUUID();
                    m.setPersistenceRequired();
                    p.displayClientMessage(net.minecraft.network.chat.Component.literal(
                            "A " + m.getName().getString() + " swallowed your " + Body.NAMES[part()] + " - press H to take it over"), false);
                }
                discard();
            }
            return;
        }
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(PART, 0);
        entityData.define(OWNER, Optional.empty());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
