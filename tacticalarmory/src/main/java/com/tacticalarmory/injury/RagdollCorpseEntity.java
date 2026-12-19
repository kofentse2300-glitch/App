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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

public class RagdollCorpseEntity extends Entity {
    public static final int MAX_CORPSES = 20;
    public static final int LIFETIME_TICKS = 6000;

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
    private static final EntityDataAccessor<Float> DATA_SQUASH =
            SynchedEntityData.defineId(RagdollCorpseEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_FLAIL =
            SynchedEntityData.defineId(RagdollCorpseEntity.class, EntityDataSerializers.FLOAT);

    public float prevPitch = 0.0F;
    public float prevRoll = 0.0F;
    public float prevSquash = 1.0F;
    private float angVelPitch = 0.0F;
    private float angVelRoll = 0.0F;
    private float angVelYaw = 0.0F;
    private float targetPitch = -88.0F;
    private float targetRoll = 0.0F;
    private int ageTicks = 0;
    private int groundTicks = 0;
    private int bounceCount = 0;
    private boolean isSlime = false;
    private LivingEntity clientPuppet = null;
    private String lastPuppetId = "";

    public RagdollCorpseEntity(EntityType<? extends RagdollCorpseEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = false;
    }

    public static void spawnFromLiving(LivingEntity dead, HitZone deathZone, Vec3 knockDir) {
        if (dead.level().isClientSide || !(dead.level() instanceof ServerLevel sl)) return;
        List<RagdollCorpseEntity> existing = sl.getEntitiesOfClass(
                RagdollCorpseEntity.class, dead.getBoundingBox().inflate(96.0));
        if (existing.size() >= MAX_CORPSES) {
            existing.stream().max(Comparator.comparingInt(c -> c.ageTicks)).ifPresent(Entity::discard);
        }

        RagdollCorpseEntity corpse = new RagdollCorpseEntity(ModEntities.RAGDOLL_CORPSE.get(), sl);
        corpse.setPos(dead.getX(), dead.getY() + 0.08, dead.getZ());
        ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(dead.getType());
        corpse.entityData.set(DATA_ENTITY_ID, key.toString());
        corpse.entityData.set(DATA_DEATH_ZONE, deathZone != null ? deathZone.ordinal() : HitZone.CHEST.ordinal());

        float randomYawBias = (dead.getRandom().nextFloat() - 0.5F) * 28.0F;
        corpse.entityData.set(DATA_BODY_YAW, dead.yBodyRot + randomYawBias);
        corpse.isSlime = dead instanceof Slime;

        CompoundTag extra = new CompoundTag();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (!dead.getItemBySlot(slot).isEmpty()) {
                extra.put(slot.getName(), dead.getItemBySlot(slot).save(new CompoundTag()));
            }
        }
        if (dead instanceof Slime slime) {
            extra.putInt("SlimeSize", Math.max(1, slime.getSize()));
        }
        corpse.entityData.set(DATA_EXTRA, extra);

        Vec3 dir = knockDir.lengthSqr() > 1e-4 ? knockDir.normalize() : new Vec3(0, 0, 1);
        float impulse = (deathZone == HitZone.HEAD) ? 0.36F : 0.25F;
        float upPop = corpse.isSlime ? 0.24F : (deathZone == HitZone.HEAD ? 0.22F : 0.16F);
        corpse.setDeltaMovement(dir.x * impulse, upPop, dir.z * impulse);

        // Varied physically-grounded tumble direction per death zone
        boolean fallBackward = (deathZone == HitZone.HEAD || deathZone == HitZone.CHEST);
        float sideSign = dead.getRandom().nextBoolean() ? 1.0F : -1.0F;
        if (corpse.isSlime) {
            corpse.targetPitch = 0.0F;
            corpse.targetRoll = sideSign * (4.0F + dead.getRandom().nextFloat() * 8.0F);
            corpse.angVelPitch = 0.0F;
            corpse.angVelRoll = sideSign * 4.5F;
            corpse.angVelYaw = sideSign * 6.0F;
        } else {
            corpse.targetPitch = fallBackward ? -90.0F : 90.0F;
            corpse.targetRoll = sideSign * (10.0F + dead.getRandom().nextFloat() * 18.0F);
            corpse.angVelPitch = fallBackward ? -13.5F : 12.5F;
            corpse.angVelRoll = sideSign * (3.2F + dead.getRandom().nextFloat() * 3.8F);
            corpse.angVelYaw = sideSign * (1.8F + dead.getRandom().nextFloat() * 3.5F);
        }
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
        this.entityData.define(DATA_SQUASH, 1.0F);
        this.entityData.define(DATA_FLAIL, 1.0F);
    }

    public int getDeathZoneOrdinal() { return this.entityData.get(DATA_DEATH_ZONE); }
    public float getCorpseYaw() { return this.entityData.get(DATA_BODY_YAW); }
    public float getCorpsePitch() { return this.entityData.get(DATA_PITCH); }
    public float getCorpseRoll() { return this.entityData.get(DATA_ROLL); }
    public boolean isSettled() { return this.entityData.get(DATA_SETTLED); }
    public float getSquash() { return this.entityData.get(DATA_SQUASH); }
    public float getFlail() { return this.entityData.get(DATA_FLAIL); }
    public String getMobTypeId() { return this.entityData.get(DATA_ENTITY_ID); }

    public LivingEntity getOrCreateClientPuppet(Level level) {
        String id = this.entityData.get(DATA_ENTITY_ID);
        if (clientPuppet == null || !id.equals(lastPuppetId)) {
            lastPuppetId = id;
            ResourceLocation rl = ResourceLocation.tryParse(id);
            if (rl == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(rl)) return null;
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(rl);
            Entity created = type.create(level);
            if (created instanceof LivingEntity le) {
                if (le instanceof Mob mob) mob.setNoAi(true);
                le.setSilent(true);
                le.setNoGravity(true);
                le.deathTime = 0;
                le.hurtTime = 0;
                CompoundTag extra = this.entityData.get(DATA_EXTRA);
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    if (extra.contains(slot.getName())) {
                        le.setItemSlot(slot, ItemStack.of(extra.getCompound(slot.getName())));
                    }
                }
                if (le instanceof Slime slime && extra.contains("SlimeSize")) {
                    slime.setSize(extra.getInt("SlimeSize"), false);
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
        this.prevSquash = getSquash();
        this.ageTicks++;
        if (this.level().isClientSide) return;
        if (this.ageTicks > LIFETIME_TICKS) {
            this.discard();
            return;
        }
        if (isSettled()) return;

        // Gravity & air drag
        Vec3 v = this.getDeltaMovement().add(0.0, -0.068, 0.0).scale(0.975);
        double prevVy = v.y;
        this.setDeltaMovement(v);
        boolean wasGrounded = this.onGround();
        this.move(MoverType.SELF, this.getDeltaMovement());

        float yaw = getCorpseYaw() + angVelYaw;
        float p = getCorpsePitch() + angVelPitch;
        float r = getCorpseRoll() + angVelRoll;
        float squash = getSquash();

        if (!isSlime) {
            // Bounce realistically off the floor instead of clipping or freezing stiff
            if (p < -94.0F) { p = -94.0F; angVelPitch = Math.abs(angVelPitch) * 0.34F; }
            if (p >  94.0F) { p =  94.0F; angVelPitch = -Math.abs(angVelPitch) * 0.34F; }
            if (r < -42.0F) { r = -42.0F; angVelRoll = Math.abs(angVelRoll) * 0.32F; }
            if (r >  42.0F) { r =  42.0F; angVelRoll = -Math.abs(angVelRoll) * 0.32F; }
        }

        if (this.onGround()) {
            groundTicks++;
            if (!wasGrounded && bounceCount < 2 && prevVy < -0.10) {
                bounceCount++;
                // True damped bounce on impact
                double bounceVy = Math.min(0.18, -prevVy * (isSlime ? 0.42 : 0.26));
                this.setDeltaMovement(this.getDeltaMovement().x * 0.62, bounceVy, this.getDeltaMovement().z * 0.62);
                this.level().playSound(null, blockPosition(),
                        isSlime ? SoundEvents.SLIME_SQUISH : SoundEvents.PLAYER_HURT,
                        SoundSource.NEUTRAL, 0.62F, isSlime ? 0.72F : 0.62F);
                if (this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,
                                    isSlime ? Blocks.SLIME_BLOCK.defaultBlockState() : Blocks.REDSTONE_BLOCK.defaultBlockState()),
                            getX(), getY() + 0.12, getZ(), 9, 0.28, 0.06, 0.28, 0.07);
                }
            } else {
                this.setDeltaMovement(this.getDeltaMovement().multiply(0.58, 0.0, 0.58));
            }

            if (isSlime) {
                squash += (0.20F - squash) * 0.28F;
            }
            angVelPitch += (targetPitch - p) * 0.20F;
            angVelRoll += (targetRoll - r) * 0.18F;
            angVelPitch *= 0.68F;
            angVelRoll *= 0.68F;
            angVelYaw *= 0.72F;

            if (groundTicks > 24 && Math.abs(targetPitch - p) < 4.0F && Math.abs(angVelPitch) < 0.7F) {
                p = targetPitch;
                r = targetRoll;
                if (isSlime) squash = 0.20F;
                this.entityData.set(DATA_SETTLED, true);
                this.entityData.set(DATA_FLAIL, 0.0F);
                this.setDeltaMovement(Vec3.ZERO);
            } else {
                this.entityData.set(DATA_FLAIL, Math.max(0.0F, Math.min(1.0F, (Math.abs(angVelPitch) + Math.abs(angVelRoll)) / 12.0F)));
            }
        } else {
            angVelPitch *= 0.98F;
            angVelRoll *= 0.98F;
            angVelYaw *= 0.98F;
            this.entityData.set(DATA_FLAIL, 1.0F);
        }

        this.entityData.set(DATA_BODY_YAW, yaw);
        this.entityData.set(DATA_PITCH, p);
        this.entityData.set(DATA_ROLL, r);
        this.entityData.set(DATA_SQUASH, squash);
    }

    @Override
    protected AABB makeBoundingBox() {
        return new AABB(getX() - 0.5, getY(), getZ() - 0.5, getX() + 0.5, getY() + 0.32, getZ() + 0.5);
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
        this.entityData.set(DATA_SQUASH, tag.contains("Squash") ? tag.getFloat("Squash") : 1.0F);
        this.entityData.set(DATA_FLAIL, 0.0F);
        this.ageTicks = tag.getInt("Age");
        this.isSlime = "minecraft:slime".equals(tag.getString("EId")) || "minecraft:magma_cube".equals(tag.getString("EId"));
        this.prevPitch = getCorpsePitch();
        this.prevRoll = getCorpseRoll();
        this.prevSquash = getSquash();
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
        tag.putFloat("Squash", getSquash());
        tag.putInt("Age", this.ageTicks);
    }
}
