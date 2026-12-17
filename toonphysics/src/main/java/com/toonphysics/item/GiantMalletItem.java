package com.toonphysics.item;

import com.toonphysics.core.CartoonMath;
import com.toonphysics.core.CartoonPhysicsManager;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

public class GiantMalletItem extends Item {
    public static final int MAX_CHARGE_TICKS = 24;

    public GiantMalletItem(Properties props) {
        super(props);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!target.level().isClientSide) {
            CartoonPhysicsManager.executeMalletHomeRun((ServerLevel) target.level(), attacker, target);
        }
        return true;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE; // Driven by GiantMalletRenderer & RenderHandEvent!
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!(entity instanceof ServerPlayer sp)) return;
        int held = Math.max(0, getUseDuration(stack) - timeLeft);
        float charge = CartoonMath.clamp(held / (float) MAX_CHARGE_TICKS, 0.0F, 1.0F);
        float power = 1.0F + charge * 1.25F; // 1.0x tap -> 2.25x colossal GIGA slam!
        CartoonPhysicsManager.triggerMalletSlam(sp, power);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Left-click: Home-run pinwheel whack (bounces & wall-splats!)").withStyle(ChatFormatting.YELLOW));
        tip.add(Component.literal("Right-click: Tap or HOLD to charge a GIGA pancake slam!").withStyle(ChatFormatting.GOLD));
        tip.add(Component.literal("Press R anytime to pull or stow").withStyle(ChatFormatting.GRAY));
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
