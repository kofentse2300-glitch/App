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

/** A chunk of real terrain (or a mob) held by the Titan Glove, then thrown. */
public class BoulderEntity extends RelicEntity implements IEntityAdditionalSpawnData {
    private final List<BlockPos> offsets = new ArrayList<>();
    private final List<BlockState> states = new ArrayList<>();
    private Entity captive;
    private boolean thrown;
    private int flight;

    public BoulderEntity(EntityType<?> t, Level l) { super(t, l); }

    public List<BlockPos> offsets() { return offsets; }
    public List<BlockState> states() { return states; }

    public static BoulderEntity ripUp(ServerLevel level, Player owner, BlockPos at, int radius) {
        BoulderEntity b = new BoulderEntity(ArcaneRelics.BOULDER.get(), level);
        for (int x = -radius; x <= radius; x++)
            for (int y = -radius; y <= radius; y++)
                for (int z = -radius; z <= radius; z++) {
                    BlockPos p = at.offset(x, y, z);
                    if (x * x + y * y + z * z > radius * radius + 1 || !Destruction.canBreak(level, p)) continue;
                    b.offsets.add(new BlockPos(x, y, z));
                    b.states.add(level.getBlockState(p));
                }
        if (b.states.isEmpty()) return null;
        for (BlockPos o : b.offsets) level.setBlock(at.offset(o), Blocks.AIR.defaultBlockState(), 2);
        b.setSize(radius);
        b.add(level, owner, Vec3.atCenterOf(at));
        b.sound(SoundEvents.ENDER_DRAGON_FLAP, 2f, 0.5f);
        return b;
    }

    public static BoulderEntity grab(ServerLevel level, Player owner, Entity target) {
        BoulderEntity b = new BoulderEntity(ArcaneRelics.BOULDER.get(), level);
        b.captive = target;
        b.add(level, owner, target.position());
        return b;
    }

    private boolean held() {
        Player o = owner();
        return !thrown && o != null && o.isUsingItem() && o.getUseItem().is(ArcaneRelics.TITAN_GLOVE.get());
    }

    public void hurl(Vec3 dir) {
        thrown = true;
        setAngle(1);
        setDeltaMovement(dir.scale(2.2));
        if (captive != null) {
            captive.setDeltaMovement(dir.scale(2.6));
            captive.hurtMarked = true;
            hurt(captive, 10);
            discard();
        }
        sound(SoundEvents.TRIDENT_THROW, 2f, 0.5f);
    }

    @Override
    public void tick() {
        super.tick();
        Player o = owner();
        if (held()) {
            Vec3 goal = o.getEyePosition().add(o.getLookAngle().scale(5 + size()));
            setPos(position().lerp(goal, 0.4));
            if (captive != null && !level().isClientSide) {
                if (!captive.isAlive()) discard();
                captive.teleportTo(getX(), getY() - captive.getBbHeight() / 2, getZ());
                captive.setDeltaMovement(Vec3.ZERO);
                captive.fallDistance = 0;
            }
            return;
        }
        if (angle() == 0) {
            if (!level().isClientSide && (o != null || tickCount > 20)) hurl(o == null ? new Vec3(1, 0.3, 0).normalize() : o.getLookAngle());
            return;
        }
        Vec3 v = getDeltaMovement().add(0, -0.05, 0);
        setDeltaMovement(v);
        if (level() instanceof ServerLevel sl) {
            flight++;
            boolean struck = !near(position(), size() + 1).stream().filter(this::isTarget).toList().isEmpty();
            for (double f = 0; f <= 1 && !struck; f += 0.25) {
                BlockPos p = BlockPos.containing(position().add(v.scale(f)).add(0, -size() * 0.5, 0));
                struck = !sl.getBlockState(p).getCollisionShape(sl, p).isEmpty();
            }
            if (struck || flight > 100) {
                smash(sl);
                return;
            }
        }
        setPos(position().add(v));
    }

    private void smash(ServerLevel sl) {
        Vec3 c = position();
        float r = size();
        for (Entity e : near(c, r + 4)) {
            if (!isTarget(e)) continue;
            hurt(e, 12 + r * 5);
            push(e, e.position().subtract(c).normalize().scale(1.1).add(0, 0.7, 0));
        }
        Destruction.sphere(sl, c, r + 1.5, 0.8);
        for (int i = 0; i < states.size(); i += 2) {
            BlockPos p = BlockPos.containing(c).offset(offsets.get(i)).above(2);
            if (ArcaneRelics.GRIEFING.get() && sl.getBlockState(p).isAir())
                sl.levelEvent(2001, p, Block.getId(states.get(i)));
        }
        boom(c, 2f + r);
        ShockwaveEntity.spawn(sl, owner(), c, 6 + r * 2);
        discard();
    }

    @Override
    public void writeSpawnData(FriendlyByteBuf buf) {
        buf.writeVarInt(states.size());
        for (int i = 0; i < states.size(); i++) {
            buf.writeBlockPos(offsets.get(i));
            buf.writeVarInt(Block.getId(states.get(i)));
        }
    }

    @Override
    public void readSpawnData(FriendlyByteBuf buf) {
        for (int i = buf.readVarInt(); i > 0; i--) {
            offsets.add(buf.readBlockPos());
            states.add(Block.stateById(buf.readVarInt()));
        }
    }

    @Override public void lerpTo(double x, double y, double z, float yr, float xr, int steps, boolean tp) {}
}
