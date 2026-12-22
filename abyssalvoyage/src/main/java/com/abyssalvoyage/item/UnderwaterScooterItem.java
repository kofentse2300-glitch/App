package com.abyssalvoyage.item;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Hold use in water and the scooter drags you wherever you look, up, down or ahead. */
public class UnderwaterScooterItem extends Item {
    private static final double SPEED = 0.65;

    public UnderwaterScooterItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (!user.isInWater() || user.isPassenger()) return;
        // player movement is decided on the client, so the thrust is applied there
        if (level.isClientSide) {
            Vec3 v = user.getDeltaMovement();
            Vec3 want = user.getLookAngle().scale(SPEED);
            user.setDeltaMovement(v.add(want.subtract(v).scale(0.3)));
            Vec3 back = user.position().subtract(user.getLookAngle().scale(1.2));
            for (int i = 0; i < 3; i++) {
                level.addParticle(ParticleTypes.BUBBLE, back.x + (level.random.nextDouble() - 0.5) * 0.4,
                        back.y + 0.8, back.z + (level.random.nextDouble() - 0.5) * 0.4, 0, 0.02, 0);
            }
        }
        user.fallDistance = 0;
    }
}
