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

/** The thrown globe: gravity, bouncing with energy loss, then it unfolds. */
public class GlobeEntity extends RelicEntity {
    private int fuse = 40;
    private float radius = 6;

    public GlobeEntity(EntityType<?> t, Level l) {
        super(t, l);
        noPhysics = false;
    }

    public static void spawn(ServerLevel level, Player owner, Vec3 pos, Vec3 velocity, float radius) {
        GlobeEntity g = new GlobeEntity(ArcaneRelics.GLOBE.get(), level);
        g.radius = radius;
        g.setDeltaMovement(velocity);
        g.add(level, owner, pos);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        Vec3 v = getDeltaMovement().add(0, -0.06, 0);
        move(MoverType.SELF, v);
        double x = v.x, y = v.y, z = v.z;
        if (horizontalCollision) {
            x = -x * 0.6;
            z = -z * 0.6;
        }
        if (verticalCollision) {
            if (Math.abs(y) > 0.15) sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 0.8f);
            y = -y * 0.6;
            x *= 0.75;
            z *= 0.75;
        }
        setDeltaMovement(x, y, z);
        ((ServerLevel) level()).sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.2, getZ(), 2, 0.05, 0.05, 0.05, 0.01);
        if (--fuse <= 0) {
            DomeEntity.spawn((ServerLevel) level(), owner(), position(), radius);
            discard();
        }
    }
}
