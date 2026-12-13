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

/** An expanding ring that ripples the ground like water. size = final radius. */
public class ShockwaveEntity extends RelicEntity {
    public ShockwaveEntity(EntityType<?> t, Level l) { super(t, l); }

    public static void spawn(ServerLevel level, Player owner, Vec3 pos, float radius) {
        ShockwaveEntity s = new ShockwaveEntity(ArcaneRelics.SHOCKWAVE.get(), level);
        s.setSize(radius);
        s.add(level, owner, pos);
    }

    @Override
    public void tick() {
        super.tick();
        double r = 2 + tickCount * 0.9;
        if (level().isClientSide) {
            if (tickCount < 8) Shake.add(3f - tickCount * 0.3f);
            return;
        }
        ServerLevel sl = (ServerLevel) level();
        Vec3 c = position();
        if (tickCount == 1) {
            Destruction.sphere(sl, c.add(0, 0.5, 0), Math.min(5, size() * 0.3), 0.8);
            sound(SoundEvents.GENERIC_EXPLODE, 4f, 0.6f);
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 1, c.z, 1, 0, 0, 0, 0);
        }
        if (r > size()) {
            if (tickCount > 4) discard();
            return;
        }
        for (double a = 0; a < Math.PI * 2; a += 1.1 / r) {
            int x = (int) Math.floor(c.x + Math.cos(a) * r), z = (int) Math.floor(c.z + Math.sin(a) * r);
            BlockPos p = surface(x, getBlockY(), z);
            if (p == null) continue;
            if (Destruction.launch(sl, p, new Vec3(0, 0.32 + random.nextDouble() * 0.12, 0)) != null && random.nextInt(4) == 0)
                sl.sendParticles(ParticleTypes.CLOUD, x + 0.5, p.getY() + 1.2, z + 0.5, 1, 0.2, 0.1, 0.2, 0.02);
        }
        for (Entity e : near(c, r + 1)) {
            if (!isTarget(e) || e.position().distanceTo(c) < r - 1.5) continue;
            hurt(e, 14);
            push(e, e.position().subtract(c).normalize().scale(0.5).add(0, 0.8, 0));
        }
    }
}
