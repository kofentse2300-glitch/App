package com.inkwellforge.item;

import com.inkwellforge.client.render.CupWeaponGeoRenderer;
import com.inkwellforge.core.WeaponType;
import com.inkwellforge.world.ArenaManager;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.function.Consumer;

public class CupWeaponItem extends Item implements GeoItem {
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private final WeaponType weaponType;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public CupWeaponItem(WeaponType weaponType, Properties properties) {
        super(properties);
        this.weaponType = weaponType;
    }

    public WeaponType getWeaponType() {
        return weaponType;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            boolean fired = ArenaManager.fireWeapon(serverPlayer, weaponType, false);
            if (fired) {
                player.getCooldowns().addCooldown(this, weaponType.getCooldownTicks());
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Weapon: " + weaponType.getDisplayName()).withStyle(ChatFormatting.GOLD));
        tip.add(Component.literal(String.format("DMG: %.1f x%d | EX: %.0f (1 Card)",
                weaponType.getBaseDamage(), weaponType.getPellets(), weaponType.getExDamage()))
                .withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Right-click: Fire  •  R: EX Shot  •  V: Super Art")
                .withStyle(ChatFormatting.AQUA));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "weapon_ctrl", 4, state -> state.setAndContinue(IDLE_ANIM)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private CupWeaponGeoRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (this.renderer == null) {
                    this.renderer = new CupWeaponGeoRenderer();
                }
                return this.renderer;
            }
        });
    }
}
