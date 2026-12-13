package dev.relics.arcane.entity;

import dev.relics.arcane.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

import java.util.*;

/** A flat blade of torn space. size = width, angle = roll in degrees. */
public class SlashEntity extends RelicEntity {
    private int life = 30;
    private final Set<Integer> hit = new HashSet<>();
    private final Set<BlockPos> done = new HashSet<>();
    private Vec3 origin;
    private int travelled;

    public SlashEntity(EntityType<?> t, Level l) { super(t, l); }

    public static void spawn(ServerLevel level, Player owner, Vec3 pos, Vec3 dir, float width, float roll, int life) {
        SlashEntity s = new SlashEntity(ArcaneRelics.SLASH.get(), level);
        dir = dir.normalize();
        s.setSize(width);
        s.setAngle(roll);
        s.life = life;
        s.setDeltaMovement(dir.scale(2.0));
        s.setYRot((float) Math.toDegrees(Math.atan2(-dir.x, dir.z)));
        s.setXRot((float) Math.toDegrees(-Math.asin(dir.y)));
        s.add(level, owner, pos);
    }

    /** The direction across the blade, in world space. */
    private Vec3 across() {
        Vec3 f = getDeltaMovement().normalize();
        Vec3 right = f.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
        right = right.normalize();
        Vec3 up = right.cross(f);
        double a = Math.toRadians(angle());
        return right.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 from = position();
        Vec3 step = getDeltaMovement();
        if (level() instanceof ServerLevel sl) {
            Vec3 side = across();
            double half = size() / 2;
            // the face of each block that the blade passes through decides how it is halved
            Vec3 normal = side.cross(step).normalize();
            if (normal.y < -0.01) normal = normal.scale(-1);
            net.minecraft.core.Direction cut = net.minecraft.core.Direction.getNearest(normal.x, normal.y, normal.z);
            for (double f = 0; f < 1; f += 0.4) {
                Vec3 c = from.add(step.scale(f));
                for (double w = -half; w <= half; w += 0.6) {
                    BlockPos p = BlockPos.containing(c.add(side.scale(w)));
                    if (!sl.getBlockState(p).isAir() && done.add(p)) {
                        Vec3 push = step.scale(0.08).add(side.scale(Math.signum(w) * 0.05));
                        Destruction.slice(sl, p, cut, push);
                    }
                }
            }
            for (Entity e : near(from, half + 2)) {
                if (!isTarget(e) || hit.contains(e.getId())) continue;
                Vec3 rel = e.getBoundingBox().getCenter().subtract(from);
                double along = rel.dot(step.normalize()), wide = rel.dot(side);
                double off = rel.subtract(step.normalize().scale(along)).subtract(side.scale(wide)).length();
                if (along > -1 && along < 2.5 && Math.abs(wide) <= half + 0.5 && off < 1.6) {
                    hit.add(e.getId());
                    hurt(e, 14 + size() * 0.5f);
                    push(e, step.scale(0.35).add(0, 0.35, 0));
                }
            }
            sl.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY(), getZ(), 6, half * 0.3, 0.2, half * 0.3, 0.2);
            if (origin == null) origin = from;
            travelled++;
            if (Boolean.getBoolean("arcane.selftest") && travelled == 1)
                org.apache.logging.log4j.LogManager.getLogger().info("SELFTEST DEBUG slash start={} normal={} life={}", from, normal, life);
            if (--life <= 0) {
                // a flat or slanted cut frees whatever is above it
                if (normal.y > 0.45) Sever.sever(sl, owner(), origin, step, side, normal, half, travelled * step.length());
                discard();
            }
        }
        setPos(from.add(step));
    }

    @Override public void lerpTo(double x, double y, double z, float yr, float xr, int steps, boolean tp) {}
}
