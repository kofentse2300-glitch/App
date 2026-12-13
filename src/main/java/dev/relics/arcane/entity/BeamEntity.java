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

/** The Prism Lance beam. size = current length. */
public class BeamEntity extends RelicEntity {
    private int age;

    public BeamEntity(EntityType<?> t, Level l) { super(t, l); }

    public static void spawn(ServerLevel level, Player owner, Vec3 pos) {
        BeamEntity b = new BeamEntity(ArcaneRelics.BEAM.get(), level);
        b.setSize(12);
        b.add(level, owner, owner == null ? pos : owner.getEyePosition());
    }

    private boolean held() {
        Player o = owner();
        return o != null && o.isUsingItem() && o.getUseItem().is(ArcaneRelics.PRISM_LANCE.get());
    }

    @Override
    public void tick() {
        super.tick();
        Player o = owner();
        if (o != null) setPos(o.getEyePosition());
        if (level().isClientSide) {
            Shake.add(0.25f);
            return;
        }
        ServerLevel sl = (ServerLevel) level();
        if (++age > 3 && !held() && (o != null || age > 60)) {
            discard();
            return;
        }
        Vec3 dir = o == null ? new Vec3(1, -0.3, 0).normalize() : o.getLookAngle();
        Vec3 from = position();
        double len = 64;
        for (double d = 2; d < 64; d += 0.5) {
            if (!sl.getBlockState(BlockPos.containing(from.add(dir.scale(d)))).getCollisionShape(sl, BlockPos.containing(from.add(dir.scale(d)))).isEmpty()) {
                len = d;
                break;
            }
        }
        setSize((float) len);
        Vec3 end = from.add(dir.scale(len));
        if (len < 64) {
            Destruction.sphere(sl, end.add(dir.scale(0.8)), 2.2, 0.55);
            sl.sendParticles(ParticleTypes.LAVA, end.x, end.y, end.z, 4, 0.5, 0.5, 0.5, 0);
            sl.sendParticles(ParticleTypes.FLAME, end.x, end.y, end.z, 8, 0.8, 0.8, 0.8, 0.05);
        }
        for (double d = 2; d < len; d += 1.5) {
            for (Entity e : near(from.add(dir.scale(d)), 1.6)) {
                if (!isTarget(e)) continue;
                e.setSecondsOnFire(4);
                hurt(e, 7);
                push(e, dir.scale(0.2));
            }
        }
        if (age % 8 == 1) sound(SoundEvents.BEACON_POWER_SELECT, 1.5f, 1.8f);
    }

    @Override public void lerpTo(double x, double y, double z, float yr, float xr, int steps, boolean tp) {}
}
