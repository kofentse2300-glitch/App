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

public class StarCallerItem extends RelicItem {
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.SPEAR; }

    @Override
    protected void released(ServerLevel level, Player p, float c) {
        Vec3 target = aimPoint(p, 120);
        int count = 1 + Math.round(c * c * 11);
        for (int i = 0; i < count; i++) {
            double spread = i == 0 ? 0 : 6 + c * 10;
            Vec3 goal = target.add((level.random.nextDouble() - 0.5) * spread, 0, (level.random.nextDouble() - 0.5) * spread);
            // later meteors start higher up, so they arrive one after another
            Vec3 start = goal.add(-14 - i * 2, 40 + i * 6, -8);
            Vec3 v = goal.subtract(start).normalize().scale(1.6);
            MeteorEntity.spawn(level, p, start, v, i == 0 ? 3 + c * 4 : 2.5f + level.random.nextFloat() * 2);
        }
        sound(p, SoundEvents.TRIDENT_THUNDER, 3f, 0.6f);
        p.swing(p.getUsedItemHand(), true);
        p.getCooldowns().addCooldown(this, 20 + count * 5);
    }
}
