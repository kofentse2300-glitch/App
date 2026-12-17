package com.miraculousmod.item;

import com.miraculousmod.client.ClientState;
import net.minecraftforge.fml.loading.FMLEnvironment;
import com.miraculousmod.client.render.MiraculousWeaponRenderer;
import com.miraculousmod.core.MiraculousType;
import com.miraculousmod.system.CombatSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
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

public class MiraculousWeaponItem extends Item implements GeoItem {
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ACTIVE_ANIM = RawAnimation.begin().thenLoop("active");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final MiraculousType type;

    public MiraculousWeaponItem(MiraculousType type) {
        super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
        this.type = type;
    }

    public MiraculousType getMiraculousType() {
        return type;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            CombatSystem.performComboSwing(sp, type);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!attacker.level().isClientSide && attacker instanceof ServerPlayer sp) {
            CombatSystem.onDirectMeleeHit(sp, target, type);
        }
        return true;
    }

    @Override
    public boolean isDamageable(ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal(type.getHeroName() + "'s Signature Weapon").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Right-Click: 4-Hit Chaining Combo").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal("Weave [R], [Z], [G] mid-combo to extend chains").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "weapon_ctrl", 2, state -> {
            // Avoid touching client state on server thread
            if (isWeaponEnergizedClient()) {
                state.getController().setAnimation(ACTIVE_ANIM);
            } else {
                state.getController().setAnimation(IDLE_ANIM);
            }
            return PlayState.CONTINUE;
        }));
    }

    private boolean isWeaponEnergizedClient() {
        try {
            return FMLEnvironment.dist.isClient() && ClientState.isWeaponActiveFor(type);
        } catch (Throwable ignored) {
            return false;
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private MiraculousWeaponRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (this.renderer == null) {
                    this.renderer = new MiraculousWeaponRenderer();
                }
                return this.renderer;
            }
        });
    }
}
