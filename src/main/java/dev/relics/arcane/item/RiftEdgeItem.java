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

public class RiftEdgeItem extends RelicItem {
    @Override
    protected void released(ServerLevel level, Player p, float c) {
        Vec3 from = p.getEyePosition().add(0, -0.2, 0).add(p.getLookAngle().scale(1.5));
        Vec3 dir = p.getLookAngle();
        int combo = (p.getPersistentData().getInt("arcane_combo") + 1) % 3;
        p.getPersistentData().putInt("arcane_combo", combo);
        float roll = p.isShiftKeyDown() ? 90 : c > 0.5f ? 0 : new float[]{0, 35, -35}[combo];
        float width = 5 + c * c * 20;
        int life = 14 + (int) (c * 26);
        if (c >= 1) {
            SlashEntity.spawn(level, p, from, dir, width, roll + 30, life);
            SlashEntity.spawn(level, p, from, dir, width, roll - 30, life);
        } else {
            SlashEntity.spawn(level, p, from, dir, width, roll, life);
        }
        sound(p, SoundEvents.TRIDENT_RIPTIDE_3, 1.5f, 1.8f - c);
        p.swing(p.getUsedItemHand(), true);
        p.getCooldowns().addCooldown(this, 4 + (int) (c * 20));
    }
}
