package dev.relics.arcane.entity;

import dev.relics.arcane.ArcaneRelics;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A broken-off piece of a block with its own small physics: gravity, bouncing, friction,
 * tumbling in the air, rolling on the ground and finally lying flat.
 * Client and server run the same simulation from the same starting values.
 */
public class FragmentEntity extends RelicEntity implements IEntityAdditionalSpawnData {
    private BlockState state = Blocks.STONE.defaultBlockState();
    private float w = 0.5f, h = 0.5f, d = 0.5f;
    private Vec3 velocity = Vec3.ZERO;
    private final Vector3f spin = new Vector3f();
    public final Quaternionf rotation = new Quaternionf();
    public final Quaternionf lastRotation = new Quaternionf();
    private int life = 240;

    public FragmentEntity(EntityType<?> t, Level l) {
        super(t, l);
        noPhysics = false;
    }

    public static FragmentEntity spawn(ServerLevel level, BlockState state, Vec3 centre, float w, float h, float d, Vec3 velocity) {
        FragmentEntity f = new FragmentEntity(ArcaneRelics.FRAGMENT.get(), level);
        f.state = state;
        f.w = w;
        f.h = h;
        f.d = d;
        f.velocity = velocity;
        f.life = 200 + level.random.nextInt(120);
        f.spin.set((level.random.nextFloat() - .5f) * .5f, (level.random.nextFloat() - .5f) * .3f, (level.random.nextFloat() - .5f) * .5f);
        f.refreshDimensions();
        f.setPos(centre.x, centre.y - f.thickness() / 2, centre.z);
        level.addFreshEntity(f);
        return f;
    }

    public BlockState state() { return state; }
    public float width() { return w; }
    public float height() { return h; }
    public float depth() { return d; }
    public float thickness() { return Math.min(w, Math.min(h, d)); }
    public int remaining() { return life - tickCount; }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        float s = Math.max(0.2f, thickness() * 0.95f);
        return EntityDimensions.fixed(s, s);
    }

    @Override
    public void tick() {
        super.tick();
        lastRotation.set(rotation);
        Vec3 v = velocity.add(0, -0.055, 0);
        if (isInWater()) v = v.scale(0.7);
        Vec3 before = position();
        move(MoverType.SELF, v);
        Vec3 moved = position().subtract(before);

        double x = v.x * 0.98, y = v.y * 0.98, z = v.z * 0.98;
        if (Math.abs(moved.x - v.x) > 1e-5) x = -v.x * 0.35;
        if (Math.abs(moved.z - v.z) > 1e-5) z = -v.z * 0.35;
        boolean landed = v.y < 0 && Math.abs(moved.y - v.y) > 1e-5;
        if (landed) {
            y = -v.y > 0.16 ? -v.y * 0.32 : 0;
            x *= 0.82;
            z *= 0.82;
            // rolling: the spin axis is "up" crossed with the direction of travel
            float radius = Math.max(0.15f, (w + h + d) / 6);
            spin.set((float) z / radius, spin.y * 0.5f, (float) -x / radius);
        }
        velocity = new Vec3(x, y, z);
        setDeltaMovement(velocity);

        float speed = spin.length();
        if (speed > 0.001f)
            rotation.premul(new Quaternionf().rotationAxis(Math.min(speed, 1.2f), spin.x / speed, spin.y / speed, spin.z / speed)).normalize();

        if (landed && x * x + z * z < 0.004) settle();

        if (!level().isClientSide) {
            if (v.lengthSqr() > 0.3 && tickCount % 4 == 0)
                for (Entity e : level().getEntities(this, getBoundingBox().inflate(0.3)))
                    if (e instanceof LivingEntity && !(e instanceof Player)) e.hurt(damageSources().fallingBlock(this), 3);
            if (tickCount >= life || getY() < level().getMinBuildHeight() - 16) discard();
        }
    }

    /** Turn until the thinnest side faces up, so pieces come to rest flat. */
    private void settle() {
        Vector3f axis = thickness() == h ? new Vector3f(0, 1, 0) : thickness() == w ? new Vector3f(1, 0, 0) : new Vector3f(0, 0, 1);
        rotation.transform(axis);
        if (axis.y < 0) axis.negate();
        Quaternionf flat = new Quaternionf().rotationTo(axis, new Vector3f(0, 1, 0)).mul(rotation);
        rotation.slerp(flat, 0.35f);
        spin.zero();
    }

    @Override
    public void writeSpawnData(FriendlyByteBuf buf) {
        buf.writeVarInt(Block.getId(state));
        buf.writeFloat(w);
        buf.writeFloat(h);
        buf.writeFloat(d);
        buf.writeDouble(velocity.x);
        buf.writeDouble(velocity.y);
        buf.writeDouble(velocity.z);
        buf.writeFloat(spin.x);
        buf.writeFloat(spin.y);
        buf.writeFloat(spin.z);
    }

    @Override
    public void readSpawnData(FriendlyByteBuf buf) {
        state = Block.stateById(buf.readVarInt());
        w = buf.readFloat();
        h = buf.readFloat();
        d = buf.readFloat();
        velocity = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        spin.set(buf.readFloat(), buf.readFloat(), buf.readFloat());
        refreshDimensions();
    }

    // the client simulates on its own, so ignore server corrections that would make pieces jitter
    @Override public void lerpTo(double x, double y, double z, float yr, float xr, int steps, boolean tp) {}
    @Override public void lerpMotion(double x, double y, double z) {}
}
