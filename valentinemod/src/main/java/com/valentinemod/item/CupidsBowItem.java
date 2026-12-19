package com.valentinemod.item;

import com.valentinemod.client.render.CupidsBowRenderer;
import com.valentinemod.core.ValentineConstants;
import com.valentinemod.core.ValentineLogic;
import com.valentinemod.entity.HeartArrowEntity;
import com.valentinemod.network.ModNetwork;
import com.valentinemod.registry.ModBiomes;
import com.valentinemod.registry.ModParticles;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.function.Consumer;

public class CupidsBowItem extends Item implements GeoItem {
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public CupidsBowItem() {
        super(new Properties().durability(480).rarity(Rarity.EPIC));
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            String anim = player.onGround()
                    ? ValentineConstants.ANIM_CUPID_BOW_DRAW
                    : ValentineConstants.ANIM_CUPID_HOVER_SHOT;
            ModNetwork.playAnimNear(sp, anim, 4);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!(entity instanceof Player player)) return;
        int charge = getUseDuration(stack) - timeLeft;
        float power = ValentineLogic.cupidBowPower(charge);
        if (power < 0.15f) return;

        if (!level.isClientSide) {
            boolean inSanctuary = level.getBiome(player.blockPosition()).is(ModBiomes.ROSEPETAL_SANCTUARY);
            HeartArrowEntity arrow = new HeartArrowEntity(level, player);
            arrow.setArrowPower(power);
            arrow.setBaseDamage(ValentineLogic.cupidArrowDamage(power, inSanctuary));
            arrow.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, power * 3.1f, 0.8f);
            arrow.setCritArrow(power >= 0.95f);
            level.addFreshEntity(arrow);

            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(player.getUsedItemHand()));
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0f, 1.25f + power * 0.25f);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, 1.6f);
            if (level instanceof ServerLevel sl) {
                sl.sendParticles(ModParticles.HEART_RING.get(),
                        player.getX(), player.getEyeY() - 0.2, player.getZ(),
                        1, 0.0, 0.0, 0.0, 0.0);
                sl.sendParticles(ModParticles.GOLDEN_SPARKLE.get(),
                        player.getX(), player.getEyeY() - 0.2, player.getZ(),
                        8, 0.3, 0.2, 0.3, 0.05);
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.valentinemod.cupids_bow").withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "bow_ctrl", 0, state -> {
            state.getController().setAnimation(IDLE_ANIM);
            return PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private CupidsBowRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new CupidsBowRenderer();
                return renderer;
            }
        });
    }
}
