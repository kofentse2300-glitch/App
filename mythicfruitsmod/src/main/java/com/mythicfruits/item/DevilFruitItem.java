package com.mythicfruits.item;

import com.mythicfruits.client.render.DevilFruitItemRenderer;
import com.mythicfruits.core.FruitType;
import com.mythicfruits.data.FruitDataProvider;
import com.mythicfruits.network.ModNetwork;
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
    private final String modelName;

    public DevilFruitItem(FruitType fruitType, String modelName) {
        super(new Item.Properties()
                .stacksTo(1)
                .rarity(Rarity.EPIC)
                .food(new FoodProperties.Builder().nutrition(6).saturationMod(0.8f).alwaysEat().build()));
        this.fruitType = fruitType;
        this.modelName = modelName;
    }

    public FruitType getFruitType() { return fruitType; }
    public String getModelName() { return modelName; }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide() && entity instanceof ServerPlayer player) {
            player.getCapability(FruitDataProvider.FRUIT_CAP).ifPresent(cap -> {
                cap.setFruit(this.fruitType);
                ModNetwork.syncToPlayer(player, cap);
                ModNetwork.playAnimTracking(player, "transform_roar", 4);
                ModNetwork.sendVfxPulse(player, this.fruitType.getId() + "_eat", this.fruitType.getPrimaryColor(), 2.2f, 0.8f, this.fruitType.getDisplayName() + " Awakened");
            });
            level.playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 0.9f);
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§6Mythical Devil Fruit: §f" + fruitType.getDisplayName()));
        tooltip.add(Component.literal("§7Abilities: §eZ / X / C / V / R  §7| Transform: §bG / H"));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "idle_controller", 0, state -> {
            state.getController().setAnimation(IDLE_ANIM);
            return PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private DevilFruitItemRenderer renderer;
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (this.renderer == null) this.renderer = new DevilFruitItemRenderer(modelName);
                return this.renderer;
            }
        });
    }
}
