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

/** Tap: shooting star. Hold: meteor storm. Sneak + tap: giant comet. Sneak + hold: star ring. */
public class StarCallerItem extends RelicItem {
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.SPEAR; }

    @Override
    protected void released(ServerLevel level, Player p, float c) {
        Vec3 target = aimPoint(p, 120);
        boolean tap = c < 0.3f;
        int cooldown;
        if (p.isShiftKeyDown() && tap) {                    // one huge, slow comet
            fall(level, p, target, new Vec3(-30, 55, -18), 0.9, 9);
            cooldown = 100;
        } else if (p.isShiftKeyDown()) {                    // a closing ring of stars, then one in the middle
            int n = 8 + Math.round(c * 6);
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n, r = 7 + c * 6;
                Vec3 goal = target.add(Math.cos(a) * r, 0, Math.sin(a) * r);
                fall(level, p, goal, new Vec3(Math.cos(a) * 12, 30 + i * 3, Math.sin(a) * 12), 1.6, 2.5f);
            }
            fall(level, p, target, new Vec3(0, 90, 0), 1.6, 5);
            cooldown = 100;
        } else if (tap) {                                   // fast, small and nearly instant
            Vec3 from = p.getEyePosition().add(0, 6, 0);
            Vec3 v = target.subtract(from).normalize().scale(2.6);
            MeteorEntity.spawn(level, p, from, v, 2);
            cooldown = 8;
        } else {                                            // storm
            int count = 3 + Math.round(c * c * 10);
            for (int i = 0; i < count; i++) {
                double spread = i == 0 ? 0 : 6 + c * 10;
                Vec3 goal = target.add((level.random.nextDouble() - 0.5) * spread, 0, (level.random.nextDouble() - 0.5) * spread);
                fall(level, p, goal, new Vec3(-14 - i * 2, 40 + i * 6, -8), 1.6, i == 0 ? 3 + c * 4 : 2.5f + level.random.nextFloat() * 2);
            }
            cooldown = 20 + count * 5;
        }
        sound(p, SoundEvents.TRIDENT_THUNDER, 3f, tap ? 1.4f : 0.6f);
        p.swing(p.getUsedItemHand(), true);
        p.getCooldowns().addCooldown(this, cooldown);
    }

    private static void fall(ServerLevel level, Player p, Vec3 goal, Vec3 offset, double speed, float radius) {
        Vec3 start = goal.add(offset);
        MeteorEntity.spawn(level, p, start, goal.subtract(start).normalize().scale(speed), radius);
    }
}
