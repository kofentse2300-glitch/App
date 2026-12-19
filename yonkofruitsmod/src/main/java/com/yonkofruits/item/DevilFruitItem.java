package com.yonkofruits.item;

import com.yonkofruits.capability.YonkoDataProvider;
import com.yonkofruits.client.render.DevilFruitGeoRenderer;
import com.yonkofruits.core.FruitType;
import com.yonkofruits.network.ModNetwork;
import com.yonkofruits.network.VfxBurstPacket;
import com.yonkofruits.server.FormHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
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

public class DevilFruitItem extends Item implements GeoItem {
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final FruitType fruitType;

    public DevilFruitItem(FruitType fruitType) {
        super(new Properties()
                .stacksTo(1)
                .rarity(Rarity.EPIC)
                .food(new FoodProperties.Builder()
                        .alwaysEat()
                        .nutrition(4)
                        .saturationMod(0.6f)
                        .build()));
        this.fruitType = fruitType;
    }

    public FruitType getFruitType() {
        return fruitType;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide && entity instanceof ServerPlayer player) {
            player.getCapability(YonkoDataProvider.CAPABILITY).ifPresent(cap -> {
                cap.state().setFruit(fruitType);
                cap.state().setTransformInvulnTicks(20);
                FormHandler.applyFormAttributes(player);
                FormHandler.ensureAvatarEntity(player);
                ModNetwork.syncToPlayer(player);
                ModNetwork.broadcastVfx(player.serverLevel(), new VfxBurstPacket(
                        player.getX(), player.getY() + 1.0, player.getZ(),
                        fruitType.getPrimaryColor(), fruitType.getAccentColor(),
                        4.5f, 36, fruitType.getId() + "_eat",
                        fruitType.getCanonName()
                ));
                player.displayClientMessage(
                        Component.literal("Consumed ").withStyle(ChatFormatting.GOLD)
                                .append(Component.literal(fruitType.getCanonName()).withStyle(ChatFormatting.BOLD, ChatFormatting.WHITE)),
                        true
                );
                level.playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 0.9f);
            });
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal(fruitType.getCanonName()).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("R: Cycle Form | Z/X/C/V/G/B: Abilities | H: Flight").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Grant powers of the Yonko seas. Weakness: Deep water.").withStyle(ChatFormatting.DARK_AQUA));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "idle", 0, state -> {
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
            private DevilFruitGeoRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (this.renderer == null) {
                    this.renderer = new DevilFruitGeoRenderer();
                }
                return this.renderer;
            }
        });
    }
}
