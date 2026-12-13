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

public class AegisGlobeItem extends RelicItem {
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown()) {
            if (level instanceof ServerLevel)
                level.getEntitiesOfClass(DomeEntity.class, new AABB(player.blockPosition()).inflate(96),
                        d -> d.owner() == player).forEach(DomeEntity::implode);
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
        }
        return super.use(level, player, hand);
    }

    @Override
    protected void released(ServerLevel level, Player p, float c) {
        GlobeEntity.spawn(level, p, p.getEyePosition().add(p.getLookAngle()), p.getLookAngle().scale(0.6 + c), 5 + c * 7);
        sound(p, SoundEvents.ENDER_PEARL_THROW, 1f, 0.6f);
        p.swing(p.getUsedItemHand(), true);
        p.getCooldowns().addCooldown(this, 30);
    }
}
