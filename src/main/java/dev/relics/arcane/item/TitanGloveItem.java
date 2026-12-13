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

public class TitanGloveItem extends RelicItem {
    @Override
    protected void began(ServerLevel level, Player p) {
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
    protected void released(ServerLevel level, Player p, float c) {
        p.swing(p.getUsedItemHand(), true);
        p.getCooldowns().addCooldown(this, 10);
    }
}
