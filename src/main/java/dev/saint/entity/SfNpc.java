package dev.saint.entity;

import dev.saint.story.Dialogues;
import dev.saint.world.Sites;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.UUID;

/** A person of the Saint Frontier: residents, merchants, quest givers, travellers and the Saint himself. */
public class SfNpc extends PathfinderMob {
    public enum Role {RESIDENT, MERCHANT, QUEST, SAINT, TRAVELER}

    private static final EntityDataAccessor<Integer> RACE = SynchedEntityData.defineId(SfNpc.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(SfNpc.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ROLE = SynchedEntityData.defineId(SfNpc.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> BARK = SynchedEntityData.defineId(SfNpc.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> SITTING = SynchedEntityData.defineId(SfNpc.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> FLYING = SynchedEntityData.defineId(SfNpc.class, EntityDataSerializers.BOOLEAN);

    /** which conversation this person has (empty: a plain resident) */
    public String talk = "";
    public BlockPos home = BlockPos.ZERO;
    /** 0 none, 1 walking, 2 flying, 3 teleporting */
    public int travelMode;
    public Vec3 dest;
    public int travelLife;
    private int talkTicks, barkTimer = 100, barkEnd;
    private UUID talkingTo;

    public SfNpc(EntityType<? extends SfNpc> type, Level level) {
        super(type, level);
        setInvulnerable(true);
        setPersistenceRequired();
        setMaxUpStep(1.0f);
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.26).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(RACE, 0);
        entityData.define(VARIANT, 0);
        entityData.define(ROLE, 0);
        entityData.define(BARK, "");
        entityData.define(SITTING, false);
        entityData.define(FLYING, false);
    }

    public Race race() {
        return Race.of(entityData.get(RACE));
    }

    public int variant() {
        return entityData.get(VARIANT);
    }

    public Role role() {
        Role[] v = Role.values();
        return v[Mth.clamp(entityData.get(ROLE), 0, v.length - 1)];
    }

    public String bark() {
        return entityData.get(BARK);
    }

    public boolean isSitting() {
        return entityData.get(SITTING);
    }

    public boolean isFlyingNpc() {
        return entityData.get(FLYING);
    }

    public void setup(Race race, int variant, Role role, String name, String talk) {
        entityData.set(RACE, race.ordinal());
        entityData.set(VARIANT, Math.floorMod(variant, 3));
        entityData.set(ROLE, role.ordinal());
        this.talk = talk;
        setCustomName(Component.literal(name));
        setCustomNameVisible(true);
    }

    public void setSitting(boolean b) {
        entityData.set(SITTING, b);
        if (b) getNavigation().stop();
    }

    public void setBark(String s, int ticks) {
        entityData.set(BARK, s);
        barkEnd = tickCount + ticks;
    }

    public void talkTo(Player p) {
        talkTicks = 240;
        talkingTo = p.getUUID();
    }

    public void stopTalking() {
        talkTicks = 0;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new TalkGoal());
        goalSelector.addGoal(2, new TravelGoal());
        goalSelector.addGoal(3, new HomeStroll());
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean isPushable() {
        return !isSitting() && super.isPushable();
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource s) {
        return !s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!level().isClientSide && p instanceof ServerPlayer sp) {
            talkTo(p);
            Dialogues.open(sp, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        ServerLevel sl = (ServerLevel) level();
        if (talkTicks > 0) talkTicks--;
        if (tickCount >= barkEnd && !bark().isEmpty()) entityData.set(BARK, "");
        if (--barkTimer <= 0) {
            barkTimer = 300 + random.nextInt(500);
            Player near = level().getNearestPlayer(this, 9);
            if (near != null && bark().isEmpty() && role() != Role.SAINT && talkTicks <= 0) {
                String line = travelMode != 0 && dest != null && travelLine != null ? travelLine : Barks.line(race(), random);
                setBark(line, 100);
            }
        }
        if (role() == Role.TRAVELER) {
            travelLife++;
            if (travelMode == 2) flyStep();
            if (travelMode == 3 && travelLife > 500) {
                sl.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1, getZ(), 40, 0.4, 0.8, 0.4, 0.3);
                discard();
                return;
            }
            if (travelLife > 7000 || (tickCount % 100 == 0 && level().getNearestPlayer(this, 160) == null)) {
                discard();
                return;
            }
            if (dest != null && position().distanceToSqr(dest.x, position().y, dest.z) < 36) discard();
        }
        if (race() == Race.ONI && tickCount % 3 == 0 && getDeltaMovement().horizontalDistanceSqr() > 1.0e-4) {
            sl.sendParticles(ParticleTypes.SMALL_FLAME, getX(), getY() + 0.1, getZ(), 1, 0.12, 0.0, 0.12, 0.0);
        }
    }

    public String travelLine;

    private void flyStep() {
        if (dest == null) return;
        setNoGravity(true);
        entityData.set(FLYING, true);
        Vec3 to = new Vec3(dest.x - getX(), 0, dest.z - getZ());
        double len = to.length();
        if (len > 1) to = to.scale(0.34 / len);
        double targetY = dest.y;
        double vy = Mth.clamp((targetY - getY()) * 0.05, -0.15, 0.15);
        setDeltaMovement(to.x, vy, to.z);
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90f;
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
        fallDistance = 0;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putInt("Race", entityData.get(RACE));
        t.putInt("Variant", variant());
        t.putInt("Role", entityData.get(ROLE));
        t.putString("Talk", talk);
        t.putBoolean("Sitting", isSitting());
        t.putInt("HomeX", home.getX());
        t.putInt("HomeY", home.getY());
        t.putInt("HomeZ", home.getZ());
        t.putInt("Travel", travelMode);
        if (dest != null) {
            t.putDouble("DX", dest.x);
            t.putDouble("DY", dest.y);
            t.putDouble("DZ", dest.z);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        entityData.set(RACE, t.getInt("Race"));
        entityData.set(VARIANT, t.getInt("Variant"));
        entityData.set(ROLE, t.getInt("Role"));
        talk = t.getString("Talk");
        entityData.set(SITTING, t.getBoolean("Sitting"));
        home = new BlockPos(t.getInt("HomeX"), t.getInt("HomeY"), t.getInt("HomeZ"));
        travelMode = t.getInt("Travel");
        if (t.contains("DX")) dest = new Vec3(t.getDouble("DX"), t.getDouble("DY"), t.getDouble("DZ"));
        if (hasCustomName()) setCustomNameVisible(true);
    }

    public void setHomeHere() {
        home = blockPosition();
    }

    // ---- goals ----

    private class TalkGoal extends Goal {
        TalkGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return talkTicks > 0;
        }

        @Override
        public void tick() {
            getNavigation().stop();
            if (talkingTo != null) {
                Player p = level().getPlayerByUUID(talkingTo);
                if (p != null) getLookControl().setLookAt(p, 30f, 30f);
            }
        }
    }

    private class TravelGoal extends Goal {
        TravelGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return (travelMode == 1 || travelMode == 3) && dest != null;
        }

        @Override
        public void tick() {
            Vec3 d = new Vec3(dest.x - getX(), 0, dest.z - getZ());
            double len = d.length();
            if (len < 2) return;
            Vec3 step = d.scale(Math.min(12, len) / len);
            double tx = getX() + step.x, tz = getZ() + step.z;
            int ty = level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(tx), Mth.floor(tz));
            getMoveControl().setWantedPosition(tx, ty, tz, 0.9);
        }
    }

    private class HomeStroll extends RandomStrollGoal {
        HomeStroll() {
            super(SfNpc.this, 0.6, 140);
        }

        @Override
        public boolean canUse() {
            if (isSitting() || travelMode != 0 || role() == Role.SAINT) return false;
            return super.canUse();
        }

        @Override
        protected Vec3 getPosition() {
            if (home != BlockPos.ZERO && home.distSqr(blockPosition()) > 18 * 18) return LandRandomPos.getPosTowards(SfNpc.this, 8, 4, Vec3.atBottomCenterOf(home));
            return LandRandomPos.getPos(SfNpc.this, 8, 4);
        }
    }

    public static Sites.Region regionOf(SfNpc n) {
        return Sites.nearestRegion(n.getX(), n.getZ());
    }
}
