package com.devilfruitsmod.item;

import com.devilfruitsmod.client.render.StrawHatItemRenderer;
import com.devilfruitsmod.client.render.StrawHatRenderer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntPredicate;

public class StrawHatItem extends ArmorItem implements GeoItem {
    /** Registered on the client only so server bytecode never references client classes. */
    public static volatile IntPredicate isHatHoldingClient = id -> false;

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation SPRINT_ANIM = RawAnimation.begin().thenLoop("sprint");
    private static final RawAnimation HOLD_ANIM = RawAnimation.begin().thenLoop("hat_hold");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public StrawHatItem() {
        super(StrawHatArmorMaterial.INSTANCE, Type.HELMET, new Properties()
                .stacksTo(1)
                .fireResistant()
                .rarity(Rarity.RARE));
    }

    @Override
    public boolean isDamageable(ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.literal("A treasured woven hat with a crimson ribbon.").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Stand still while wearing it for Luffy's iconic hat pose.").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "hat_ctrl", 4, state -> {
            Entity entity = state.getData(DataTickets.ENTITY);
            if (entity instanceof LivingEntity living) {
                if (living.level().isClientSide && isHatHoldingClient.test(living.getId())) {
                    state.getController().setAnimation(HOLD_ANIM);
                    return PlayState.CONTINUE;
                }
                if (living.isSprinting() || living.getDeltaMovement().horizontalDistanceSqr() > 0.045) {
                    state.getController().setAnimation(SPRINT_ANIM);
                    return PlayState.CONTINUE;
                }
            }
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
            private StrawHatRenderer armorRenderer;
            private StrawHatItemRenderer itemRenderer;

            @Override
            public @NotNull HumanoidModel<?> getHumanoidArmorModel(LivingEntity livingEntity, ItemStack itemStack,
                                                                   EquipmentSlot equipmentSlot, HumanoidModel<?> original) {
                if (this.armorRenderer == null) {
                    this.armorRenderer = new StrawHatRenderer();
                }
                this.armorRenderer.prepForRender(livingEntity, itemStack, equipmentSlot, original);
                return this.armorRenderer;
            }

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (this.itemRenderer == null) {
                    this.itemRenderer = new StrawHatItemRenderer();
                }
                return this.itemRenderer;
            }
        });
    }
}
