package com.valentinemod.item;

import com.valentinemod.registry.ModBiomes;
import com.valentinemod.registry.ModParticles;
import com.mojang.datafixers.util.Pair;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ValentineKeyItem extends Item {
    public ValentineKeyItem() {
        super(new Properties().stacksTo(1).rarity(Rarity.EPIC));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && level instanceof ServerLevel sl) {
            Pair<BlockPos, Holder<Biome>> found = sl.findClosestBiome3d(
                    b -> b.is(ModBiomes.ROSEPETAL_SANCTUARY),
                    player.blockPosition(), 6400, 32, 64);
            if (found != null) {
                BlockPos target = found.getFirst();
                int dist = (int) Math.sqrt(target.distSqr(player.blockPosition()));
                player.displayClientMessage(
                        Component.translatable("message.valentinemod.sanctuary_found",
                                target.getX(), target.getZ(), dist).withStyle(ChatFormatting.LIGHT_PURPLE),
                        true);
            } else {
                player.displayClientMessage(
                        Component.translatable("message.valentinemod.sanctuary_missing").withStyle(ChatFormatting.GOLD),
                        true);
            }
            sl.sendParticles(ModParticles.GOLDEN_SPARKLE.get(),
                    player.getX(), player.getY() + 1.2, player.getZ(), 18, 0.7, 0.6, 0.7, 0.05);
            sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.9f, 1.4f);
            player.getCooldowns().addCooldown(this, 60);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.valentinemod.valentine_key").withStyle(ChatFormatting.GOLD));
    }
}
