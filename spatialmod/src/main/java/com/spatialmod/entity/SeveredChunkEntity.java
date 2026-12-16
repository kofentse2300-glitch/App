package com.spatialmod.entity;

import com.spatialmod.network.FxPacket;
import com.spatialmod.network.ModNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A severed piece of the world that behaves as ONE rigid body.
 * Blocks are stored in a lattice (u = along fall direction, v = up, a = along hinge axis) relative to the hinge/pivot,
 * which is the entity position. The piece topples about the hinge like a felled tree/wall, driven by real
 * rod-torque physics (angular acceleration = 1.5 g sin(theta) / L), stops on contact with the world and settles
 * back into the block grid.
 */
public class SeveredChunkEntity extends Entity implements IEntityAdditionalSpawnData {
    private static final EntityDataAccessor<Float> DATA_ANGLE = SynchedEntityData.defineId(SeveredChunkEntity.class, EntityDataSerializers.FLOAT);
    private static final float HALF_PI = (float) (Math.PI / 2.0);

    public Direction face = Direction.NORTH;
    public int[] ru = new int[0];
    public int[] rv = new int[0];
    public int[] ra = new int[0];
    public BlockState[] states = new BlockState[0];
    public int[] exposed = new int[0];

    public float angle;
    public float prevAngle;
    private float omega;
    private int age;
    private boolean restored;
    private boolean finished;
    private int extent = 1;
    private float maxV = 3;
    private Set<Long> lookup = new HashSet<>();

    public SeveredChunkEntity(EntityType<? extends SeveredChunkEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    // ---------------------------------------------------------------- setup
    public void init(Direction face, int[] ru, int[] rv, int[] ra, BlockState[] states) {
        this.face = face;
        this.ru = ru;
        this.rv = rv;
        this.ra = ra;
        this.states = states;
        finishInit();
    }

    private static long key(int u, int v, int a) {
        return ((long) (u + 512) & 0x3FFL) | (((long) (v + 512) & 0x3FFL) << 10) | (((long) (a + 512) & 0x3FFL) << 20);
    }

    private void finishInit() {
        lookup = new HashSet<>();
        extent = 1;
        maxV = 1;
        for (int i = 0; i < ru.length; i++) {
            lookup.add(key(ru[i], rv[i], ra[i]));
            extent = Math.max(extent, Math.max(Math.abs(ru[i]), Math.max(Math.abs(rv[i]), Math.abs(ra[i]))) + 2);
            maxV = Math.max(maxV, rv[i] + 1);
        }
        List<Integer> ex = new ArrayList<>();
        for (int i = 0; i < ru.length; i++) {
            if (!lookup.contains(key(ru[i] + 1, rv[i], ra[i])) || !lookup.contains(key(ru[i] - 1, rv[i], ra[i]))
                    || !lookup.contains(key(ru[i], rv[i] + 1, ra[i])) || !lookup.contains(key(ru[i], rv[i] - 1, ra[i]))
                    || !lookup.contains(key(ru[i], rv[i], ra[i] + 1)) || !lookup.contains(key(ru[i], rv[i], ra[i] - 1))) {
                ex.add(i);
            }
        }
        exposed = new int[ex.size()];
        for (int i = 0; i < exposed.length; i++) exposed[i] = ex.get(i);
        setPos(getX(), getY(), getZ()); // refresh bounding box
    }

    public int blockCount() {
        return ru.length;
    }

    @Override
    protected AABB makeBoundingBox() {
        double e = extent;
        Vec3 p = position();
        return new AABB(p.x - e, p.y - e, p.z - e, p.x + e, p.y + e, p.z + e);
    }

    // ---------------------------------------------------------------- lattice math
    public Vec3 fVec() {
        return new Vec3(face.getStepX(), 0, face.getStepZ());
    }

    /** hinge axis = Y x F */
    public Vec3 aVec() {
        return new Vec3(face.getStepZ(), 0, -face.getStepX());
    }

    public Vec3 worldCenter(double u, double v, double a) {
        Vec3 f = fVec();
        Vec3 av = aVec();
        return new Vec3(getX() + f.x * u + av.x * a, getY() + v, getZ() + f.z * u + av.z * a);
    }

    private boolean isOwn(BlockPos pos) {
        double cx = pos.getX() + 0.5 - getX();
        double cz = pos.getZ() + 0.5 - getZ();
        double u = cx * face.getStepX() + cz * face.getStepZ();
        double v = pos.getY() + 0.5 - getY();
        double a = cx * face.getStepZ() - cz * face.getStepX();
        return lookup.contains(key((int) Math.floor(u), (int) Math.floor(v), (int) Math.floor(a)));
    }

    /** true if any exposed block, rotated by this angle, intersects the surrounding world. */
    public boolean collides(float ang) {
        double cos = Math.cos(ang);
        double sin = Math.sin(ang);
        for (int idx : exposed) {
            double cu = ru[idx] + 0.5;
            double cv = rv[idx] + 0.5;
            double ca = ra[idx] + 0.5;
            double u = cu * cos + cv * sin;
            double v = -cu * sin + cv * cos;
            BlockPos pos = BlockPos.containing(worldCenter(u, v, ca));
            if (isOwn(pos)) continue;
            BlockState s = level().getBlockState(pos);
            if (!s.getCollisionShape(level(), pos).isEmpty()) return true;
        }
        return false;
    }

    /** first angle at which the toppling piece would hit the world (PI/2 + epsilon if never). */
    public float firstCollisionAngle() {
        for (float a = 0.1F; a <= HALF_PI + 0.001F; a += 0.1F) {
            if (collides(Math.min(a, HALF_PI))) return a;
        }
        return HALF_PI + 1.0F;
    }

    // ---------------------------------------------------------------- tick
    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            prevAngle = angle;
            angle = entityData.get(DATA_ANGLE);
            return;
        }
        if (finished) return;
        age++;
        if (restored) {
            settle(angle);
            return;
        }
        ServerLevel sl = (ServerLevel) level();
        if (age < 8) {
            // the severed space "strains" before letting go
            prevAngle = angle;
            angle = 0.010F * (float) Math.sin(age * 2.6) * age / 8.0F;
            entityData.set(DATA_ANGLE, angle);
            if (age % 2 == 0) hingeDust(sl, 3);
            return;
        }
        if (age == 8) {
            angle = 0.03F;
            omega = 0.35F;
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.BLOCKS, 3.0F, 0.5F);
        }
        double len = Math.max(3.0, maxV);
        double alpha = 1.5 * 9.8 * 2.2 / len * Math.sin(angle + 0.1);
        omega += (float) (alpha * 0.05);
        omega *= 0.997F;
        float next = angle + omega * 0.05F;
        if (next >= HALF_PI) next = HALF_PI;
        if (next > angle && collides(next)) {
            settle(angle);
            return;
        }
        prevAngle = angle;
        angle = next;
        entityData.set(DATA_ANGLE, angle);
        crushEntities(sl);
        hingeDust(sl, 2);
        if (age % 4 == 0) {
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.GRAVEL_BREAK, SoundSource.BLOCKS, 2.0F, 0.5F);
        }
        if (angle >= HALF_PI - 1.0E-4F) settle(HALF_PI);
    }

    private void hingeDust(ServerLevel sl, int count) {
        if (states.length == 0) return;
        for (int i = 0; i < count; i++) {
            int idx = random.nextInt(states.length);
            Vec3 p = worldCenter(0, 0.2, ra[idx] + 0.5);
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, states[idx]), p.x, p.y, p.z, 2, 0.3, 0.15, 0.3, 0.08);
        }
    }

    private void crushEntities(ServerLevel sl) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        Vec3 f = fVec();
        for (LivingEntity le : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox(), e -> e.isAlive() && !e.isSpectator())) {
            Vec3 rel = le.position().add(0, le.getBbHeight() / 2, 0).subtract(position());
            double cu = rel.x * f.x + rel.z * f.z;
            double cv = rel.y;
            double ca = rel.x * face.getStepZ() - rel.z * face.getStepX();
            double u0 = cu * cos - cv * sin;
            double v0 = cu * sin + cv * cos;
            if (lookup.contains(key((int) Math.floor(u0), (int) Math.floor(v0), (int) Math.floor(ca)))) {
                le.hurt(sl.damageSources().fallingBlock(this), 4.0F + omega * 10.0F);
                le.setDeltaMovement(le.getDeltaMovement().add(f.x * (0.5 + omega * 0.5), 0.25, f.z * (0.5 + omega * 0.5)));
                le.hurtMarked = true;
            }
        }
    }

    private BlockState rotateState(BlockState s) {
        if (s.hasProperty(BlockStateProperties.AXIS)) {
            Direction.Axis ax = s.getValue(BlockStateProperties.AXIS);
            Direction.Axis fa = face.getAxis();
            if (ax == Direction.Axis.Y) ax = fa;
            else if (ax == fa) ax = Direction.Axis.Y;
            s = s.setValue(BlockStateProperties.AXIS, ax);
        }
        return s;
    }

    /** Place all blocks back into the grid at their rotated positions and finish. */
    private void settle(float ang) {
        if (finished) return;
        finished = true;
        ServerLevel sl = (ServerLevel) level();
        boolean snap90 = Math.abs(ang - HALF_PI) < 0.2F;
        boolean snap0 = ang < 0.12F;
        double cos = Math.cos(ang);
        double sin = Math.sin(ang);
        int dropped = 0;
        List<BlockPos> placed = new ArrayList<>();
        List<BlockState> placedStates = new ArrayList<>();
        for (int i = 0; i < ru.length; i++) {
            double cu = ru[i] + 0.5;
            double cv = rv[i] + 0.5;
            double ca = ra[i] + 0.5;
            double u;
            double v;
            if (snap90) {
                u = cv;
                v = -cu;
            } else if (snap0) {
                u = cu;
                v = cv;
            } else {
                u = cu * cos + cv * sin;
                v = -cu * sin + cv * cos;
            }
            BlockPos pos = BlockPos.containing(worldCenter(u, v, ca));
            BlockState cur = sl.getBlockState(pos);
            BlockState st = snap90 ? rotateState(states[i]) : states[i];
            if (cur.isAir() || cur.canBeReplaced()) {
                sl.setBlock(pos, st, 3);
                placed.add(pos);
                placedStates.add(st);
            } else if (dropped < 24 && !states[i].getBlock().asItem().equals(net.minecraft.world.item.Items.AIR)) {
                dropped++;
                Block.popResource(sl, pos.above(), new ItemStack(states[i].getBlock()));
            }
        }
        // impact: dust, sound, camera shake scaled by mass
        double mass = Math.min(1.0, ru.length / 400.0);
        Vec3 c = worldCenter(0, 0, 0);
        if (!placed.isEmpty()) {
            int n = Math.min(90, placed.size());
            for (int i = 0; i < n; i++) {
                int k = random.nextInt(placed.size());
                BlockPos p = placed.get(k);
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, placedStates.get(k)), p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 4, 0.5, 0.5, 0.5, 0.25);
                if (i % 3 == 0) sl.sendParticles(ParticleTypes.POOF, p.getX() + 0.5, p.getY() + 1.0, p.getZ() + 0.5, 2, 0.4, 0.2, 0.4, 0.04);
            }
        }
        if (snap90) {
            sl.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, (float) (2.0 + 3.0 * mass), 0.45F);
            sl.playSound(null, c.x, c.y, c.z, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 2.0F, 0.3F);
            ModNetwork.sendFx(sl, new FxPacket(FxPacket.SHAKE, -1, c.x, c.y, c.z, 0, 0, 0, 0.5F + 1.0F * (float) mass, 20), c.x, c.y, c.z);
        } else {
            sl.playSound(null, c.x, c.y, c.z, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 3.0F, 0.5F);
            ModNetwork.sendFx(sl, new FxPacket(FxPacket.SHAKE, -1, c.x, c.y, c.z, 0, 0, 0, 0.3F, 10), c.x, c.y, c.z);
        }
        discard();
    }

    // ---------------------------------------------------------------- data / networking
    @Override
    protected void defineSynchedData() {
        entityData.define(DATA_ANGLE, 0.0F);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        face = Direction.from3DDataValue(tag.getInt("Face"));
        angle = tag.getFloat("Angle");
        ListTag palette = tag.getList("Palette", Tag.TAG_COMPOUND);
        BlockState[] pal = new BlockState[palette.size()];
        for (int i = 0; i < pal.length; i++) {
            pal[i] = NbtUtils.readBlockState(level().holderLookup(Registries.BLOCK), palette.getCompound(i));
        }
        int[] pos = tag.getIntArray("Pos");
        int[] idx = tag.getIntArray("Idx");
        int n = Math.min(idx.length, pos.length / 3);
        ru = new int[n];
        rv = new int[n];
        ra = new int[n];
        states = new BlockState[n];
        for (int i = 0; i < n; i++) {
            ru[i] = pos[i * 3];
            rv[i] = pos[i * 3 + 1];
            ra[i] = pos[i * 3 + 2];
            states[i] = pal[idx[i]];
        }
        restored = true;
        finishInit();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Face", face.get3DDataValue());
        tag.putFloat("Angle", angle);
        List<BlockState> pal = new ArrayList<>();
        int[] idx = new int[states.length];
        int[] pos = new int[states.length * 3];
        for (int i = 0; i < states.length; i++) {
            int k = pal.indexOf(states[i]);
            if (k < 0) {
                pal.add(states[i]);
                k = pal.size() - 1;
            }
            idx[i] = k;
            pos[i * 3] = ru[i];
            pos[i * 3 + 1] = rv[i];
            pos[i * 3 + 2] = ra[i];
        }
        ListTag palette = new ListTag();
        for (BlockState s : pal) palette.add(NbtUtils.writeBlockState(s));
        tag.put("Palette", palette);
        tag.putIntArray("Pos", pos);
        tag.putIntArray("Idx", idx);
    }

    @Override
    public void writeSpawnData(FriendlyByteBuf buf) {
        buf.writeVarInt(face.get3DDataValue());
        buf.writeVarInt(states.length);
        for (int i = 0; i < states.length; i++) {
            buf.writeByte(ru[i]);
            buf.writeByte(rv[i]);
            buf.writeByte(ra[i]);
            buf.writeVarInt(Block.getId(states[i]));
        }
    }

    @Override
    public void readSpawnData(FriendlyByteBuf buf) {
        Direction f = Direction.from3DDataValue(buf.readVarInt());
        int n = buf.readVarInt();
        int[] u = new int[n];
        int[] v = new int[n];
        int[] a = new int[n];
        BlockState[] st = new BlockState[n];
        for (int i = 0; i < n; i++) {
            u[i] = buf.readByte();
            v[i] = buf.readByte();
            a[i] = buf.readByte();
            st[i] = Block.stateById(buf.readVarInt());
        }
        init(f, u, v, a, st);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return !finished;
    }
}
