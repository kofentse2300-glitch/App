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

/** A shield dome that blasts a moat as it opens. It can be told to implode. */
public class DomeEntity extends RelicEntity {
    private int imploding = -1;

    public DomeEntity(EntityType<?> t, Level l) { super(t, l); }

    public static void spawn(ServerLevel level, Player owner, Vec3 pos, float radius) {
        DomeEntity d = new DomeEntity(ArcaneRelics.DOME.get(), level);
        d.setSize(radius);
        d.add(level, owner, pos);
    }

    public void implode() {
        if (imploding < 0) {
            imploding = 20;
            setAngle(1);
            sound(SoundEvents.BEACON_DEACTIVATE, 3f, 0.6f);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (tickCount == 2) Shake.add(1.2f);
            return;
        }
        ServerLevel sl = (ServerLevel) level();
        float r = size();
        Vec3 c = position();
        if (tickCount == 2) {
            sound(SoundEvents.BEACON_ACTIVATE, 3f, 1.2f);
            // the expanding wall throws a ring of ground outward
            for (double a = 0; a < Math.PI * 2; a += 0.8 / r) {
                BlockPos p = surface((int) Math.floor(c.x + Math.cos(a) * (r + 1)), getBlockY(), (int) Math.floor(c.z + Math.sin(a) * (r + 1)));
                if (p != null) Destruction.shatter(sl, p, new Vec3(Math.cos(a) * 0.35, 0.5, Math.sin(a) * 0.35));
            }
        }
        if (imploding >= 0) {
            for (Entity e : near(c, r + 5))
                if (isTarget(e)) push(e, c.add(0, 1, 0).subtract(e.position()).normalize().scale(0.22));
            if (--imploding <= 0) {
                for (Entity e : near(c, r)) if (isTarget(e)) hurt(e, 30);
                Destruction.sphere(sl, c, r * 0.8, 0.9);
                boom(c.add(0, 1, 0), 5f);
                discard();
            }
            return;
        }
        for (Entity e : near(c, r + 1.5)) {
            Vec3 out = e.position().subtract(c);
            if (e instanceof Projectile pr && pr.getOwner() != owner() && e.getDeltaMovement().dot(out) < 0) {
                e.setDeltaMovement(e.getDeltaMovement().scale(-1));
                e.hurtMarked = true;
            } else if (e instanceof Mob && out.length() < r + 0.8) {
                push(e, out.normalize().scale(0.45).add(0, 0.12, 0));
                hurt(e, 3);
            }
        }
        if (owner() != null && owner().position().distanceTo(c) < r) {
            owner().addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 30, 3, true, false));
            owner().addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 60, 1, true, false));
        }
        sl.sendParticles(ParticleTypes.SNOWFLAKE, c.x, c.y + r * 0.6, c.z, 4, r * 0.4, r * 0.2, r * 0.4, 0.01);
        if (tickCount > 400) discard();
    }
}
