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

/** A black hole that follows the caster's aim while the core is held, then detonates. */
public class SingularityEntity extends RelicEntity {
    private float reach = 12;
    private int age;
    private int fuse = 400;
    private boolean anchored;

    public static void anchored(ServerLevel level, Player owner, Vec3 pos, int fuse, float size) {
        SingularityEntity s = new SingularityEntity(ArcaneRelics.SINGULARITY.get(), level);
        s.anchored = true;
        s.fuse = fuse;
        s.setSize(size);
        s.add(level, owner, pos);
    }

    public SingularityEntity(EntityType<?> t, Level l) { super(t, l); }

    public static void spawn(ServerLevel level, Player owner, Vec3 pos) {
        SingularityEntity s = new SingularityEntity(ArcaneRelics.SINGULARITY.get(), level);
        s.add(level, owner, owner == null ? pos : owner.getEyePosition().add(owner.getLookAngle().scale(12)));
    }

    @Override
    public void tick() {
        super.tick();
        Player o = owner();
        boolean held = updateHeld(ArcaneRelics.SINGULARITY_CORE.get(), 0);
        if (held && o != null) {
            if (o.isShiftKeyDown()) reach = Math.min(40, reach + 0.7f);
            else reach = Math.max(12, reach - 0.25f);
            Vec3 goal = o.getEyePosition().add(o.getLookAngle().scale(reach + size()));
            setPos(position().lerp(goal, 0.35));
        }
        if (level().isClientSide) {
            Shake.add(size() * 0.08f);
            return;
        }
        ServerLevel sl = (ServerLevel) level();
        age++;
        if (!anchored) setSize(Math.min(5f, 1f + age / 30f));
        Vec3 c = position();
        double r = size() + 3;

        // tear blocks loose: random samples, so the hole gnaws rather than cuts a neat ball
        for (int i = 0; i < 40; i++) {
            BlockPos p = BlockPos.containing(c.add((random.nextDouble() * 2 - 1) * r, (random.nextDouble() * 2 - 1) * r, (random.nextDouble() * 2 - 1) * r));
            if (sl.getBlockState(p).isAir() || Vec3.atCenterOf(p).distanceTo(c) > r) continue;
            Vec3 v = c.subtract(Vec3.atCenterOf(p)).normalize().scale(0.4);
            if (Destruction.launch(sl, p, v) == null) Destruction.shatter(sl, p, null);
        }
        for (Entity e : near(c, r * 2.2)) {
            if (e == o || e instanceof RelicEntity || e.isSpectator()) continue;
            Vec3 to = c.subtract(e.position());
            double d = Math.max(1, to.length());
            Vec3 pull = to.normalize().scale(Math.min(0.5, 2.2 / d));
            Vec3 swirl = new Vec3(-to.z, 0, to.x).normalize().scale(0.18);
            e.setDeltaMovement(e.getDeltaMovement().scale(0.85).add(pull).add(swirl));
            e.hurtMarked = true;
            if (e instanceof FallingBlockEntity f) {
                f.time = 2;
                if (d < size() * 0.6) f.discard();
            } else if (isTarget(e) && d < size() + 0.5 && age % 10 == 0) {
                hurt(e, 6);
            }
        }
        sl.sendParticles(ParticleTypes.PORTAL, c.x, c.y, c.z, 20, size() * 0.5, size() * 0.5, size() * 0.5, 1.5);
        if (age % 30 == 1) sound(SoundEvents.PORTAL_AMBIENT, 2f, 0.4f);
        if (anchored ? age >= fuse : (!held && (o != null || age > 100)) || age > 400) detonate(sl, c);
    }

    private void detonate(ServerLevel sl, Vec3 c) {
        double r = size() + 3;
        for (Entity e : near(c, r * 2)) {
            if (e instanceof FallingBlockEntity || isTarget(e)) {
                push(e, e.position().subtract(c).normalize().scale(1.4).add(0, 0.6, 0));
                if (isTarget(e)) hurt(e, 8 + size() * 6);
            }
        }
        Destruction.sphere(sl, c, size() + 1.5, 1.1);
        boom(c, size() + 1);
        sl.sendParticles(ParticleTypes.SONIC_BOOM, c.x, c.y, c.z, 1, 0, 0, 0, 0);
        sound(SoundEvents.WARDEN_SONIC_BOOM, 4f, 0.7f);
        discard();
    }

    @Override public void lerpTo(double x, double y, double z, float yr, float xr, int steps, boolean tp) {
        if (!heldFlag()) setPos(x, y, z);
    }
}
