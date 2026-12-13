package dev.relics.arcane.item;

import dev.relics.arcane.*;
import dev.relics.arcane.Casting;
import dev.relics.arcane.entity.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class AegisGlobeItem extends RelicItem {
    @Override
    public int cast(ServerLevel level, Player p, int move, float c, int ticks) {
        switch (move) {
            case 0 -> {                                   // shield dome
                GlobeEntity.spawn(level, p, p.getEyePosition().add(p.getLookAngle()), p.getLookAngle().scale(0.6 + c), 5 + c * 7);
                sound(p, SoundEvents.ENDER_PEARL_THROW, 1f, 0.6f);
                return 30;
            }
            case 1 -> {                                   // implode my domes
                level.getEntitiesOfClass(DomeEntity.class, new AABB(p.blockPosition()).inflate(96), d -> d.owner() == p)
                        .forEach(DomeEntity::implode);
                return 10;
            }
            case 2 -> {                                   // gravity flip: throw the ground at the aim point into the sky
                Vec3 at = aimPoint(p, 64);
                double r = 4 + c * 5;
                for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(at.x - r, at.y - 2, at.z - r), BlockPos.containing(at.x + r, at.y + 2, at.z + r))) {
                    if (Math.hypot(q.getX() + .5 - at.x, q.getZ() + .5 - at.z) > r || level.getBlockState(q).isAir()) continue;
                    Destruction.shatter(level, q, level.random.nextInt(3) == 0 ? new Vec3(0, 0.7 + level.random.nextDouble() * 0.6, 0) : null);
                }
                for (Entity e : level.getEntities(p, new AABB(at, at).inflate(r, 4, r)))
                    if (e instanceof LivingEntity) { e.setDeltaMovement(0, 1.6, 0); e.hurtMarked = true; }
                sound(p, SoundEvents.BEACON_ACTIVATE, 2f, 1.8f);
                return 60;
            }
            default -> {                                  // repulse: blow everything away from me
                double r = 8 + c * 8;
                for (Entity e : level.getEntities(p, new AABB(p.blockPosition()).inflate(r))) {
                    Vec3 out = e.position().subtract(p.position()).normalize();
                    e.setDeltaMovement(out.scale(1.8).add(0, 0.7, 0));
                    e.hurtMarked = true;
                    if (e instanceof LivingEntity) e.hurt(level.damageSources().playerAttack(p), 8);
                }
                for (int i = 0; i < 200; i++) {
                    double a = i * Math.PI * 2 / 200;
                    level.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 0, Math.cos(a), 0, Math.sin(a), 1.1);
                }
                sound(p, SoundEvents.GENERIC_EXPLODE, 2f, 1.3f);
                return 50;
            }
        }
    }
}
