package dev.relics.arcane.entity;

import dev.relics.arcane.ArcaneRelics;
import dev.relics.arcane.Destruction;
import dev.relics.arcane.Shake;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

/**
 * The part of a tree, wall or mountain that a cut removed. Trees topple about their stump;
 * everything else slides down the cut face, tips over the edge, falls and lands as rubble.
 * Its motion depends only on its age, so client and server always agree.
 */
public class SeveredEntity extends RelicEntity implements IEntityAdditionalSpawnData {
    public record Frame(Vec3 move, Quaternionf turn, Vec3 pivot) {}

    private final List<BlockPos> offsets = new ArrayList<>();
    private final List<BlockState> states = new ArrayList<>();
    private final List<Integer> surface = new ArrayList<>();
    private Vec3 slide = new Vec3(1, 0, 0), fall = new Vec3(1, 0, 0), pivot = Vec3.ZERO, centre = Vec3.ZERO;
    private boolean tree;
    private float travel = 4;

    public SeveredEntity(EntityType<?> t, Level l) { super(t, l); }

    public List<BlockPos> offsets() { return offsets; }
    public List<BlockState> states() { return states; }
    /** Indexes of blocks with at least one open side: the only ones worth drawing. */
    public List<Integer> surface() { return surface; }
    public boolean isTree() { return tree; }

    public static void spawn(ServerLevel level, Player owner, BlockPos base, List<BlockPos> offsets, List<BlockState> states,
                             Vec3 slide, Vec3 forward) {
        SeveredEntity e = new SeveredEntity(ArcaneRelics.SEVERED.get(), level);
        e.offsets.addAll(offsets);
        e.states.addAll(states);
        e.slide = slide;
        Vec3 flat = new Vec3(slide.x, 0, slide.z);
        e.fall = (flat.lengthSqr() < 0.01 ? new Vec3(forward.x, 0, forward.z) : flat).normalize();
        e.prepare();
        e.add(level, owner, Vec3.atLowerCornerOf(base));
        e.sound(e.tree ? SoundEvents.WOOD_BREAK : SoundEvents.GENERIC_EXPLODE, 4f, 0.5f);
    }

    private void prepare() {
        Set<BlockPos> set = new HashSet<>(offsets);
        surface.clear();
        int minX = 0, maxX = 0, minZ = 0, maxZ = 0, maxY = 0, minY = 0;
        double sx = 0, sy = 0, sz = 0, edge = -1e9, lo = 1e9, hi = -1e9;
        boolean logs = false;
        for (int i = 0; i < offsets.size(); i++) {
            BlockPos o = offsets.get(i);
            minX = Math.min(minX, o.getX());
            maxX = Math.max(maxX, o.getX());
            minZ = Math.min(minZ, o.getZ());
            maxZ = Math.max(maxZ, o.getZ());
            minY = Math.min(minY, o.getY());
            maxY = Math.max(maxY, o.getY());
            sx += o.getX() + .5;
            sy += o.getY() + .5;
            sz += o.getZ() + .5;
            double along = (o.getX() + .5) * slide.x + (o.getY() + .5) * slide.y + (o.getZ() + .5) * slide.z;
            lo = Math.min(lo, along);
            hi = Math.max(hi, along);
            logs |= states.get(i).is(BlockTags.LOGS);
            for (Direction d : Direction.values())
                if (!set.contains(o.relative(d))) {
                    surface.add(i);
                    break;
                }
        }
        int n = Math.max(1, offsets.size());
        centre = new Vec3(sx / n, sy / n, sz / n);
        tree = logs && maxX - minX <= 10 && maxZ - minZ <= 10 && maxY - minY >= 2;
        travel = (float) Math.max(3, Math.min(14, (hi - lo) * 0.55 + 1));
        // the stump edge the tree turns around: the lowest log furthest towards the fall
        for (int i = 0; i < offsets.size(); i++) {
            BlockPos o = offsets.get(i);
            if (o.getY() != minY || (tree && !states.get(i).is(BlockTags.LOGS))) continue;
            double reach = (o.getX() + .5) * fall.x + (o.getZ() + .5) * fall.z;
            if (reach > edge) {
                edge = reach;
                pivot = new Vec3(o.getX() + .5 + fall.x * .5, o.getY(), o.getZ() + .5 + fall.z * .5);
            }
        }
    }

    /** Where the body is at age t ticks. */
    public Frame frame(float t) {
        Vector3f axis = new Vector3f((float) fall.z, 0, (float) -fall.x).normalize();
        if (tree) {
            double angle = 0, speed = 0;
            for (int i = 0; i < (int) t && angle < 1.65; i++) {
                speed += 0.0015 + 0.006 * Math.sin(angle);
                angle += speed;
            }
            angle += speed * (t - (int) t);
            return new Frame(Vec3.ZERO, new Quaternionf().rotationAxis((float) Math.min(1.65, angle), axis), pivot);
        }
        double a = 0.008 + 0.05 * Math.max(0, -slide.y);
        double t1 = Math.sqrt(2 * travel / a);
        if (t <= t1) return new Frame(slide.scale(0.5 * a * t * t), new Quaternionf(), centre);
        double dt = t - t1, v = a * t1;
        Vec3 move = slide.scale(travel + v * dt).add(0, -0.022 * dt * dt, 0);
        float tip = (float) Math.min(1.3, 0.0016 * dt * dt);
        return new Frame(move, new Quaternionf().rotationAxis(tip, axis), centre);
    }

    /** World position of the middle of block i at a given frame. */
    private Vec3 where(int i, Frame f) {
        BlockPos o = offsets.get(i);
        Vector3f v = new Vector3f((float) (o.getX() + .5 - f.pivot().x), (float) (o.getY() + .5 - f.pivot().y), (float) (o.getZ() + .5 - f.pivot().z));
        f.turn().transform(v);
        return position().add(f.pivot()).add(f.move()).add(v.x, v.y, v.z);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (tickCount % 3 == 0) Shake.add(Math.min(1.2f, states.size() / 700f));
            return;
        }
        ServerLevel sl = (ServerLevel) level();
        if (states.isEmpty()) {
            discard();
            return;
        }
        Frame f = frame(tickCount);
        double a = 0.008 + 0.05 * Math.max(0, -slide.y);
        boolean falling = tree ? f.turn().angle() > 0.6 : tickCount > Math.sqrt(2 * travel / a) + 6;
        int step = Math.max(1, surface.size() / 160), samples = 0, hits = 0;
        for (int k = 0; k < surface.size(); k += step) {
            int i = surface.get(k);
            Vec3 p = where(i, f);
            if (tree && p.distanceTo(position().add(pivot)) < 2.5) continue;
            samples++;
            BlockPos bp = BlockPos.containing(p);
            if (falling && !sl.getBlockState(bp).getCollisionShape(sl, bp).isEmpty()) hits++;
            if (tickCount % 5 == 0 && k % (step * 8) == 0) sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, p.x, p.y, p.z, 1, 0.3, 0.3, 0.3, 0.01);
        }
        if (tickCount % 4 == 0) {
            Vec3 mid = position().add(centre).add(f.move());
            for (Entity e : near(mid, 8))
                if (isTarget(e)) {
                    hurt(e, 8);
                    push(e, slide.scale(0.5));
                }
        }
        if (hits > Math.max(2, samples / 12) || (tree && f.turn().angle() >= 1.6f) || tickCount > 140) land(sl, f);
    }

    private void land(ServerLevel sl, Frame f) {
        for (int i = 0; i < offsets.size(); i++) {      // lowest blocks were listed first, so the pile builds upward
            BlockState s = states.get(i);
            if (tree && s.hasProperty(RotatedPillarBlock.AXIS))
                s = s.setValue(RotatedPillarBlock.AXIS, Math.abs(fall.x) > Math.abs(fall.z) ? Direction.Axis.X : Direction.Axis.Z);
            Destruction.settle(sl, BlockPos.containing(where(i, f)), s);
        }
        Vec3 mid = position().add(centre).add(f.move());
        for (int k = 0; k < surface.size(); k += Math.max(1, surface.size() / 30)) {
            int i = surface.get(k);
            Vec3 p = where(i, f);
            Destruction.burst(sl, BlockPos.containing(p).above(), states.get(i), new Vec3((random.nextDouble() - .5) * .5, .3, (random.nextDouble() - .5) * .5));
        }
        sl.sendParticles(ParticleTypes.EXPLOSION, mid.x, mid.y, mid.z, 12, 4, 2, 4, 0);
        sl.playSound(null, mid.x, mid.y, mid.z, SoundEvents.GENERIC_EXPLODE, net.minecraft.sounds.SoundSource.BLOCKS, 4f, 0.45f);
        discard();
    }

    @Override
    public void writeSpawnData(FriendlyByteBuf buf) {
        buf.writeDouble(slide.x);
        buf.writeDouble(slide.y);
        buf.writeDouble(slide.z);
        buf.writeDouble(fall.x);
        buf.writeDouble(fall.z);
        buf.writeVarInt(states.size());
        for (int i = 0; i < states.size(); i++) {
            buf.writeBlockPos(offsets.get(i));
            buf.writeVarInt(Block.getId(states.get(i)));
        }
    }

    @Override
    public void readSpawnData(FriendlyByteBuf buf) {
        slide = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        fall = new Vec3(buf.readDouble(), 0, buf.readDouble());
        for (int i = buf.readVarInt(); i > 0; i--) {
            offsets.add(buf.readBlockPos());
            states.add(Block.stateById(buf.readVarInt()));
        }
        prepare();
    }

    @Override public void lerpTo(double x, double y, double z, float yr, float xr, int steps, boolean tp) {}
}
