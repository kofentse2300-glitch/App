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

public class PrismLanceItem extends RelicItem {
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown()) {
            if (level instanceof ServerLevel sl) {
                Vec3 base = player.position().add(0, -0.9, 0), dir = player.getLookAngle();
                Vec3 side = new Vec3(-dir.z, 0, dir.x).normalize();
                for (double d = 0; d < 40; d += 0.5)
                    for (int w = -1; w <= 1; w++)
                        Destruction.bridge(sl, BlockPos.containing(base.add(dir.scale(d)).add(side.scale(w))),
                                Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState(), 400);
                sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 3f, 1.4f);
                player.getCooldowns().addCooldown(this, 40);
            }
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
        }
        return super.use(level, player, hand);
    }

    @Override
    protected void began(ServerLevel level, Player p) {
        BeamEntity.spawn(level, p, p.position());
    }
}
