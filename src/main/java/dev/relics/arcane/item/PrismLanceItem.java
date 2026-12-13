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

public class PrismLanceItem extends RelicItem {
    @Override
    public void began(ServerLevel level, Player p, int move) {
        if (move == 0) BeamEntity.spawn(level, p, p.position());
    }

    @Override
    public int cast(ServerLevel level, Player p, int move, float c, int ticks) {
        switch (move) {
            case 0 -> { return 10; }
            case 1 -> {                                   // light bridge
                Vec3 base = p.position().add(0, -0.9, 0), dir = p.getLookAngle();
                Vec3 side = new Vec3(-dir.z, 0, dir.x).normalize();
                for (double d = 0; d < 40; d += 0.5)
                    for (int w = -1; w <= 1; w++)
                        Destruction.bridge(level, BlockPos.containing(base.add(dir.scale(d)).add(side.scale(w))),
                                Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState(), 400);
                sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 3f, 1.4f);
                return 40;
            }
            case 2 -> {                                   // one instant, very long, very thin cut
                Vec3 from = p.getEyePosition().add(p.getLookAngle().scale(1.5));
                SlashEntity.spawn(level, p, from, p.getLookAngle(), 3, 0, 40 + (int) (c * 20));
                sound(p, SoundEvents.BEACON_POWER_SELECT, 2f, 2f);
                return 30;
            }
            default -> {                                  // prism burst: seven rays in a fan
                Vec3 eye = p.getEyePosition();
                for (int ray = -3; ray <= 3; ray++) {
                    Vec3 dir = p.getLookAngle().yRot(ray * 0.13f);
                    for (double d = 3; d < 20 + c * 30; d += 0.8) {
                        Vec3 at = eye.add(dir.scale(d));
                        BlockPos q = BlockPos.containing(at);
                        if (!level.getBlockState(q).isAir())
                            Destruction.shatter(level, q, level.random.nextInt(4) == 0 ? dir.scale(0.4).add(0, 0.3, 0) : null);
                        if ((int) (d * 10) % 3 == 0) level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 1, 0, 0, 0, 0);
                        for (Entity e : level.getEntities(p, new AABB(at, at).inflate(0.7)))
                            if (e instanceof LivingEntity) e.hurt(level.damageSources().playerAttack(p), 10);
                    }
                }
                sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 3f, 0.6f);
                return 60;
            }
        }
    }
}
