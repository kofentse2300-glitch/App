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

/** Stops time inside a sphere. Damage dealt to frozen mobs is paid back as launch speed. */
public class StasisEntity extends RelicEntity {
    private static final String FROZEN = "arcane_frozen";
    private record Held(Entity e, Vec3 velocity, float health, boolean gravityOff, boolean noAi) {}
    private final Map<Integer, Held> held = new HashMap<>();
    private int life = 200;

    public boolean slow() { return angle() != 0; }

    public StasisEntity(EntityType<?> t, Level l) { super(t, l); }

    public static void spawn(ServerLevel level, Player owner, Vec3 pos, boolean slow) {
        StasisEntity s = new StasisEntity(ArcaneRelics.STASIS.get(), level);
        s.setSize(16);
        if (slow) s.setAngle(1);
        s.add(level, owner, pos);
        s.sound(SoundEvents.BELL_RESONATE, 4f, 0.5f);
    }

    private static boolean freezable(Entity e) {
        return !(e instanceof Player) && !(e instanceof RelicEntity)
                && (e instanceof LivingEntity || e instanceof Projectile || e instanceof FallingBlockEntity || e instanceof PrimedTnt);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (slow()) {
            for (Entity e : near(position(), size())) {
                if (!freezable(e) || e == owner()) continue;
                e.setDeltaMovement(e.getDeltaMovement().scale(0.45));
                e.hurtMarked = true;
                if (e instanceof LivingEntity l) l.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 10, 4, true, false));
            }
            if (--life <= 0) discard();
            return;
        }
        for (Entity e : near(position(), size())) {
            if (!freezable(e) || held.containsKey(e.getId())) continue;
            boolean noAi = e instanceof Mob m && m.isNoAi();
            held.put(e.getId(), new Held(e, e.getDeltaMovement(), e instanceof LivingEntity l ? l.getHealth() : 0, e.isNoGravity(), noAi));
            e.getPersistentData().putBoolean(FROZEN, true);
            e.setNoGravity(true);
            if (e instanceof Mob m) m.setNoAi(true);
        }
        for (Held h : held.values()) {
            h.e().setDeltaMovement(Vec3.ZERO);
            h.e().hurtMarked = true;
            if (h.e() instanceof FallingBlockEntity f) f.time = 2;
            if (h.e() instanceof PrimedTnt t) t.setFuse(40);
        }
        ((ServerLevel) level()).sendParticles(ParticleTypes.WAX_OFF, getX(), getY() + 2, getZ(), 6, size() * 0.4, 3, size() * 0.4, 0);
        if (--life <= 0) release();
    }

    public void release() {
        for (Held h : held.values()) {
            Entity e = h.e();
            if (e.isRemoved()) continue;
            e.setNoGravity(h.gravityOff());
            e.getPersistentData().remove(FROZEN);
            if (e instanceof Mob m) m.setNoAi(h.noAi());
            Vec3 v = h.velocity();
            if (e instanceof LivingEntity l && l.getHealth() < h.health()) {
                double force = Math.min(3, (h.health() - l.getHealth()) * 0.2);
                v = e.position().subtract(position()).normalize().scale(force).add(0, force * 0.45, 0);
            }
            e.setDeltaMovement(v);
            e.hurtMarked = true;
        }
        sound(SoundEvents.BELL_BLOCK, 4f, 1.6f);
        discard();
    }

    public static void thaw(Entity e) {
        if (!e.getPersistentData().getBoolean(FROZEN)) return;
        e.setNoGravity(false);
        if (e instanceof Mob m) m.setNoAi(false);
        e.getPersistentData().remove(FROZEN);
    }
}
