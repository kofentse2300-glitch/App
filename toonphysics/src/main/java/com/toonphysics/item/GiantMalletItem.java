package com.toonphysics.item;

import com.toonphysics.ToonConfig;
import com.toonphysics.core.CartoonPhysicsManager;
import com.toonphysics.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

public class GiantMalletItem extends Item {
    public GiantMalletItem(Properties props) {
        super(props);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!target.level().isClientSide) {
            ServerLevel sl = (ServerLevel) target.level();
            target.hurt(attacker instanceof Player p
                    ? sl.damageSources().playerAttack(p)
                    : sl.damageSources().mobAttack(attacker), ToonConfig.MALLET_DAMAGE.get().floatValue());
            CartoonPhysicsManager.squashEntity(sl, target, Math.max(40, ToonConfig.MALLET_SQUASH_TICKS.get() / 2), true);
            Vec3 away = target.position().subtract(attacker.position()).multiply(1, 0, 1);
            if (away.lengthSqr() > 1e-4) away = away.normalize().scale(0.85);
            target.setDeltaMovement(away.x, 0.25, away.z);
            target.hurtMarked = true;
            sl.playSound(null, target.getX(), target.getY() + 0.6, target.getZ(),
                    ModSounds.MALLET_BONK.get(), SoundSource.PLAYERS, 1.15F, 1.05F);
            CartoonPhysicsManager.getState(attacker).impulseScale(-3.4F, 0.78F);
            CartoonPhysicsManager.syncState(attacker, CartoonPhysicsManager.getState(attacker));
        }
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            CartoonPhysicsManager.triggerMalletSlam(sp);
        }
        player.swing(hand);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Left-click: Bonk & flatten").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Right-click: Overhead mega slam").withStyle(ChatFormatting.GOLD));
        tip.add(Component.literal("Press R anytime to pull or stow from your pocket").withStyle(ChatFormatting.BLUE));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return com.toonphysics.client.render.GiantMalletRenderer.getInstance();
            }
        });
    }
}
