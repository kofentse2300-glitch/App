package com.tacticalarmory.injury;

import com.tacticalarmory.registry.ModEntities;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

public class RagdollCorpseEntity extends Entity {
    public static final int MAX_CORPSES = 20;
    public static final int LIFETIME_TICKS = 6000; // 5 minutes persistent body!

    private static final EntityDataAccessor<String> DATA_ENTITY_ID =
            SynchedEntityData.defineId(RagdollCorpseEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_DEATH_ZONE =
            SynchedEntityData.defineId(RagdollCorpseEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_BODY_YAW =
            SynchedEntityData.defineId(RagdollCorpseEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_PITCH =
            SynchedEntityData.defineId(RagdollCorpseEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_ROLL =
            SynchedEntityData.defineId(RagdollCorpseEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_SETTLED =
            SynchedEntityData.defineId(RagdollCorpseEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<CompoundTag> DATA_EXTRA =
            SynchedEntityData.defineId(RagdollCorpseEntity.class, EntityDataSerializers.COMPOUND_TAG);

    public float prevPitch = 0.0F;
    public float prevRoll = 0.0F;
    private float angVelPitch = 0.0F;
    private float angVelRoll = 0.0F;
    private int ageTicks = 0;
    private int groundTicks = 0;
    private boolean bounced = false;
    private LivingEntity clientPuppet = null;
    private String lastPuppetId = "";

    public RagdollCorpseEntity(EntityType<? extends RagdollCorpseEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = false;
    }

    public static void spawnFromLiving(LivingEntity dead, HitZone deathZone, Vec3 knockDir) {
        if (dead.level().isClientSide || !(dead.level() instanceof ServerLevel sl)) return;

        // Enforce FPS-friendly cap of 20 corpses in the dimension (remove oldest)
        List<RagdollCorpseEntity> existing = sl.getEntitiesOfClass(
                RagdollCorpseEntity.class, dead.getBoundingBox().inflate(96.0));
        if (existing.size() >= MAX_CORPSES) {
            existing.stream().min(Comparator.comparingInt(c -> c.ageTicks == 0 ? Integer.MIN_VALUE : -c.ageTicks))
                    .ifPresent(Entity::discard);
        }

        RagdollCorpseEntity corpse = new RagdollCorpseEntity(ModEntities.RAGDOLL_CORPSE.get(), sl);
        corpse.setPos(dead.getX(), dead.getY() + 0.05, dead.getZ());

        ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(dead.getType());
        corpse.entityData.set(DATA_ENTITY_ID, key.toString());
        corpse.entityData.set(DATA_DEATH_ZONE, deathZone != null ? deathZone.ordinal() : HitZone.CHEST.ordinal());
        corpse.entityData.set(DATA_BODY_YAW, dead.yBodyRot);

        // Save visible equipment (armor + mainhand) onto corpse puppet tag
        CompoundTag extra = new CompoundTag();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (!dead.getItemBySlot(slot).isEmpty()) {
                extra.put(slot.getName(), dead.getItemBySlot(slot).save(new CompoundTag()));
            }
        }
        corpse.entityData.set(DATA_EXTRA, extra);

        // Launch with crisp ragdoll tumble momentum based on shot zone!
        Vec3 dir = knockDir.lengthSqr() > 1e-4 ? knockDir.normalize() : new Vec3(0, 0, 1);
        float impulse = (deathZone == HitZone.HEAD) ? 0.34F : 0.24F;
        corpse.setDeltaMovement(dir.x * impulse, 0.20, dir.z * impulse);

        // Headshot & chest fall backward (-90°); leg/back collapse tumbles forward (+88°)
        boolean fallBackward = (deathZone == HitZone.HEAD || deathZone == HitZone.CHEST);
        corpse.angVelPitch = fallBackward ? -11.5F : 10.5F;
        corpse.angVelRoll = (dead.getRandom().nextBoolean() ? 1.0F : -1.0F) * 2.8F;

        sl.addFreshEntity(corpse);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_ENTITY_ID, "minecraft:zombie");
        this.entityData.define(DATA_DEATH_ZONE, HitZone.CHEST.ordinal());
        this.entityData.define(DATA_BODY_YAW, 0.0F);
        this.entityData.define(DATA_PITCH, 0.0F);
        this.entityData.define(DATA_ROLL, 0.0F);
        this.entityData.define(DATA_SETTLED, false);
        this.entityData.define(DATA_EXTRA, new CompoundTag());
    }

    public int getDeathZoneOrdinal() { return this.entityData.get(DATA_DEATH_ZONE); }
    public float getCorpseYaw() { return this.entityData.get(DATA_BODY_YAW); }
    public float getCorpsePitch() { return this.entityData.get(DATA_PITCH); }
    public float getCorpseRoll() { return this.entityData.get(DATA_ROLL); }
    public boolean isSettled() { return this.entityData.get(DATA_SETTLED); }

    public LivingEntity getOrCreateClientPuppet(Level level) {
        String id = this.entityData.get(DATA_ENTITY_ID);
        if (clientPuppet == null || !id.equals(lastPuppetId)) {
            lastPuppetId = id;
            ResourceLocation rl = ResourceLocation.tryParse(id);
            if (rl == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(rl)) return null;
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(rl);
            Entity created = type.create(level);
            if (created instanceof LivingEntity le) {
                if (le instanceof net.minecraft.world.entity.Mob mob) mob.setNoAi(true);
                le.setSilent(true);
                le.deathTime = 0;
                le.hurtTime = 0;
                CompoundTag extra = this.entityData.get(DATA_EXTRA);
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    if (extra.contains(slot.getName())) {
                        le.setItemSlot(slot, net.minecraft.world.item.ItemStack.of(extra.getCompound(slot.getName())));
                    }
                }
                clientPuppet = le;
            }
        }
        return clientPuppet;
    }

    @Override
    public void tick() {
        super.tick();
        this.prevPitch = getCorpsePitch();
        this.prevRoll = getCorpseRoll();
        this.ageTicks++;

        if (this.level().isClientSide) return;

        if (this.ageTicks > LIFETIME_TICKS) {
            this.discard();
            return;
        }
        if (isSettled()) return;

        // Gravity & ground friction
        Vec3 v = this.getDeltaMovement().add(0.0, -0.06, 0.0).scale(0.96);
        this.setDeltaMovement(v);
        boolean wasGrounded = this.onGround();
        this.move(MoverType.SELF, this.getDeltaMovement());

        float p = getCorpsePitch() + angVelPitch;
        float r = getCorpseRoll() + angVelRoll;

        // Settle target: flat on back (-88) or face down (+88)
        float targetPitch = angVelPitch < 0 ? -88.0F : 88.0F;
        if (p < -90.0F) { p = -90.0F; angVelPitch *= -0.25F; }
        if (p >  90.0F) { p =  90.0F; angVelPitch *= -0.25F; }
        if (r < -22.0F) { r = -22.0F; angVelRoll *= -0.3F; }
        if (r >  22.0F) { r =  22.0F; angVelRoll *= -0.3F; }

        if (this.onGround()) {
            groundTicks++;
            if (!wasGrounded && !bounced) {
                bounced = true;
                this.level().playSound(null, blockPosition(), SoundEvents.PLAYER_HURT, SoundSource.NEUTRAL, 0.65F, 0.65F);
                if (this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState()),
                            getX(), getY() + 0.15, getZ(), 10, 0.28, 0.08, 0.28, 0.08);
                }
            }
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.55, 0.0, 0.55));
            angVelPitch += (targetPitch - p) * 0.22F;
            angVelPitch *= 0.62F;
            angVelRoll *= 0.68F;

            if (groundTicks > 18 && Math.abs(targetPitch - p) < 4.5F && Math.abs(angVelPitch) < 0.8F) {
                p = targetPitch;
                this.entityData.set(DATA_SETTLED, true);
                this.setDeltaMovement(Vec3.ZERO);
            }
        } else {
            angVelPitch *= 0.96F;
            angVelRoll *= 0.96F;
        }

        this.entityData.set(DATA_PITCH, p);
        this.entityData.set(DATA_ROLL, r);
    }

    @Override
    protected AABB makeBoundingBox() {
        return new AABB(getX() - 0.5, getY(), getZ() - 0.5, getX() + 0.5, getY() + 0.35, getZ() + 0.5);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(DATA_ENTITY_ID, tag.getString("EId"));
        this.entityData.set(DATA_DEATH_ZONE, tag.getInt("Zone"));
        this.entityData.set(DATA_BODY_YAW, tag.getFloat("Yaw"));
        this.entityData.set(DATA_PITCH, tag.getFloat("Pitch"));
        this.entityData.set(DATA_ROLL, tag.getFloat("Roll"));
        this.entityData.set(DATA_SETTLED, tag.getBoolean("Settled"));
        this.entityData.set(DATA_EXTRA, tag.getCompound("Extra"));
        this.ageTicks = tag.getInt("Age");
        this.prevPitch = getCorpsePitch();
        this.prevRoll = getCorpseRoll();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putString("EId", this.entityData.get(DATA_ENTITY_ID));
        tag.putInt("Zone", getDeathZoneOrdinal());
        tag.putFloat("Yaw", getCorpseYaw());
        tag.putFloat("Pitch", getCorpsePitch());
        tag.putFloat("Roll", getCorpseRoll());
        tag.putBoolean("Settled", isSettled());
        tag.put("Extra", this.entityData.get(DATA_EXTRA));
        tag.putInt("Age", this.ageTicks);
    }
}
