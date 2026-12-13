package dev.relics.arcane.item;

import dev.relics.arcane.*;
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

/** Tap: force punch. Sneak + tap: rock wall. Hold: grab and hurl. Sneak + hold: rip up a huge boulder. */
public class TitanGloveItem extends RelicItem {
    private static final int GRAB_AFTER = 8;

    @Override
    public void onUseTick(Level level, LivingEntity who, ItemStack stack, int remaining) {
        if (level instanceof ServerLevel sl && who instanceof Player p && getUseDuration(stack) - remaining == GRAB_AFTER) grab(sl, p);
    }

    private void grab(ServerLevel level, Player p) {
        Vec3 from = p.getEyePosition(), to = from.add(p.getLookAngle().scale(24));
        Vec3 wall = aimPoint(p, 24);
        EntityHitResult mob = ProjectileUtil.getEntityHitResult(level, p, from, wall,
                new AABB(from, to).inflate(1), e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator());
        if (mob != null) {
            BoulderEntity.grab(level, p, mob.getEntity());
        } else if (wall.distanceTo(from) < 23.9) {
            BlockPos at = BlockPos.containing(wall.add(p.getLookAngle().scale(1.2)));
            BoulderEntity.ripUp(level, p, at, p.isShiftKeyDown() ? 4 : 2);
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity who, int timeLeft) {
        if (!(level instanceof ServerLevel sl) || !(who instanceof Player p)) return;
        p.swing(p.getUsedItemHand(), true);
        if (getUseDuration(stack) - timeLeft >= GRAB_AFTER) {
            p.getCooldowns().addCooldown(this, 10);
        } else if (p.isShiftKeyDown()) {
            rockWall(sl, p);
            p.getCooldowns().addCooldown(this, 40);
        } else {
            forcePunch(sl, p);
            p.getCooldowns().addCooldown(this, 14);
        }
    }

    private void forcePunch(ServerLevel level, Player p) {
        Vec3 look = p.getLookAngle(), eye = p.getEyePosition();
        for (int i = 3; i <= 11; i += 2) {
            Vec3 c = eye.add(look.scale(i));
            double r = 1.2 + i * 0.2;
            for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(c.x - r, c.y - r, c.z - r), BlockPos.containing(c.x + r, c.y + r, c.z + r))) {
                if (Vec3.atCenterOf(q).distanceTo(c) > r || level.getBlockState(q).isAir()) continue;
                Destruction.shatter(level, q, level.random.nextInt(2) == 0 ? look.scale(0.9).add(0, 0.25, 0) : null);
            }
            level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 2, r * 0.3, r * 0.3, r * 0.3, 0);
        }
        for (Entity e : level.getEntities(p, new AABB(eye, eye.add(look.scale(12))).inflate(3))) {
            Vec3 rel = e.getBoundingBox().getCenter().subtract(eye);
            if (!(e instanceof LivingEntity) || rel.length() > 13 || rel.normalize().dot(look) < 0.7) continue;
            e.hurt(level.damageSources().playerAttack(p), 14);
            e.setDeltaMovement(look.scale(2.2).add(0, 0.6, 0));
            e.hurtMarked = true;
        }
        sound(p, SoundEvents.GENERIC_EXPLODE, 2f, 1.5f);
    }

    /** Pulls a wall of the ground's own material up in front of the player. */
    private void rockWall(ServerLevel level, Player p) {
        Vec3 flat = new Vec3(p.getLookAngle().x, 0, p.getLookAngle().z).normalize();
        Vec3 side = new Vec3(-flat.z, 0, flat.x);
        for (int w = -5; w <= 5; w++) {
            Vec3 c = p.position().add(flat.scale(5 - Math.abs(w) * 0.2)).add(side.scale(w));
            BlockPos ground = BlockPos.containing(c.x, p.getY() - 0.5, c.z);
            for (int i = 0; i < 4 && level.getBlockState(ground).isAir(); i++) ground = ground.below();
            if (!level.getBlockState(ground).isCollisionShapeFullBlock(level, ground) || level.getBlockState(ground).hasBlockEntity()) continue;
            int height = 5 - Math.abs(w) / 3;
            for (int y = 1; y <= height; y++)
                if (level.getBlockState(ground.above(y)).canBeReplaced())
                    level.setBlock(ground.above(y), level.getBlockState(ground), 3);
            level.levelEvent(2001, ground.above(), net.minecraft.world.level.block.Block.getId(level.getBlockState(ground)));
        }
        for (Entity e : level.getEntities(p, new AABB(p.blockPosition()).inflate(7))) {
            if (e instanceof LivingEntity && e.position().subtract(p.position()).dot(flat) > 3) {
                e.setDeltaMovement(flat.scale(0.8).add(0, 0.8, 0));
                e.hurtMarked = true;
            }
        }
        sound(p, SoundEvents.ANVIL_LAND, 1.5f, 0.5f);
    }
}
