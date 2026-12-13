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

public class SingularityCoreItem extends RelicItem {
    @Override
    public void began(ServerLevel level, Player p, int move) {
        if (move == 0) SingularityEntity.spawn(level, p, p.position());
    }

    @Override
    public int cast(ServerLevel level, Player p, int move, float c, int ticks) {
        Vec3 at = aimPoint(p, 48);
        switch (move) {
            case 0 -> { return 30; }                       // the held black hole detonates by itself
            case 1 -> {                                    // white hole
                Destruction.sphere(level, at, 3 + c * 4, 1.3);
                for (Entity e : level.getEntities(p, new AABB(at, at).inflate(10 + c * 8))) {
                    e.setDeltaMovement(e.position().subtract(at).normalize().scale(2).add(0, 0.5, 0));
                    e.hurtMarked = true;
                    if (e instanceof LivingEntity) e.hurt(level.damageSources().playerAttack(p), 14);
                }
                level.sendParticles(ParticleTypes.FLASH, at.x, at.y, at.z, 4, 1, 1, 1, 0);
                level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 200, 0.2, 0.2, 0.2, 0.9);
                sound(p, SoundEvents.WARDEN_SONIC_BOOM, 3f, 1.6f);
                return 60;
            }
            case 2 -> {                                    // a black hole left behind at the aim point
                SingularityEntity.anchored(level, p, at.add(0, 3, 0), 160, 2 + c * 2);
                return 120;
            }
            default -> {                                   // instant collapse
                SingularityEntity.anchored(level, p, at.add(0, 1, 0), 24, 4 + c);
                return 60;
            }
        }
    }
}
