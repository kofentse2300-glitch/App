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

/** Each cut's angle decides which way the severed part slides off. */
public class RiftEdgeItem extends RelicItem {
    @Override
    public int cast(ServerLevel level, Player p, int move, float c, int ticks) {
        Vec3 from = p.getEyePosition().add(0, -0.2, 0).add(p.getLookAngle().scale(1.5));
        float width = 6 + c * c * 20;
        int life = 12 + (int) (c * 24);
        float roll = move == 0 ? 0 : move == 1 ? -38 : move == 2 ? 38 : 90;
        SlashEntity.spawn(level, p, from, p.getLookAngle(), width, roll, life);
        sound(p, SoundEvents.TRIDENT_RIPTIDE_3, 1.5f, 1.8f - c);
        return 8 + (int) (c * 20);
    }
}
