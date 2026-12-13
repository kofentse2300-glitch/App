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

public class StasisHourglassItem extends RelicItem {
    @Override
    public int cast(ServerLevel level, Player p, int move, float c, int ticks) {
        List<StasisEntity> mine = level.getEntitiesOfClass(StasisEntity.class, new AABB(p.blockPosition()).inflate(96), s -> s.owner() == p);
        switch (move) {
            case 0 -> {                                   // time stop
                if (mine.isEmpty()) StasisEntity.spawn(level, p, p.position(), false);
                return 40;
            }
            case 1 -> {                                   // release early
                mine.forEach(StasisEntity::release);
                return 10;
            }
            case 2 -> {                                   // slow-motion field
                StasisEntity.spawn(level, p, p.position(), true);
                return 100;
            }
            default -> {                                  // rewind to where I was
                Vec3 back = Casting.rewindPoint(p);
                if (back == null) return 0;
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY() + 1, p.getZ(), 80, 0.4, 0.8, 0.4, 0.2);
                p.teleportTo(back.x, back.y, back.z);
                p.fallDistance = 0;
                p.heal(8);
                sound(p, SoundEvents.ENDERMAN_TELEPORT, 1f, 0.6f);
                return 100;
            }
        }
    }
}
