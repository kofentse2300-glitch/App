package com.ninjagomod.item;

import com.ninjagomod.ability.AbilityManager;
import com.ninjagomod.client.render.GoldenWeaponRenderer;
import com.ninjagomod.data.NinjagoElement;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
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

public class GoldenWeaponItem extends SwordItem implements GeoItem {
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final String weaponId;
    private final NinjagoElement element;
    private final boolean megaWeapon;
    private final boolean darkWeapon;

    public GoldenWeaponItem(String weaponId, NinjagoElement element, float bonusDamage,
                            boolean megaWeapon, boolean darkWeapon, Properties props) {
        super(Tiers.NETHERITE, (int) bonusDamage, -2.2F, props);
        this.weaponId = weaponId;
        this.element = element;
        this.megaWeapon = megaWeapon;
        this.darkWeapon = darkWeapon;
    }

    public String getWeaponId() {
        return weaponId;
    }

    public NinjagoElement getElement() {
        return element;
    }

    public boolean isMegaWeapon() {
        return megaWeapon;
    }

    public boolean isDarkWeapon() {
        return darkWeapon;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            AbilityManager.executeWeaponSkill(serverPlayer, this);
        }
        player.swing(hand, true);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (darkWeapon) {
            tooltip.add(Component.literal("Lord Garmadon's Evil Merged Golden Weapon").withStyle(ChatFormatting.DARK_PURPLE));
            tooltip.add(Component.literal("[Right Click] Shadow Destruction Rift").withStyle(ChatFormatting.GRAY));
        } else if (megaWeapon) {
            tooltip.add(Component.literal("All 4 Golden Weapons Forged Into One").withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.literal("[Right Click] Golden Creation Nova").withStyle(ChatFormatting.YELLOW));
        } else {
            tooltip.add(Component.literal("Golden Weapon of " + element.getDisplayName()).withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.literal("[Right Click] Unleashes " + element.getDisplayName() + " Weapon Art (or Quad-Barrage in Four Arms)").withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "weapon_ctrl", 0, state -> {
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
            private GoldenWeaponRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (this.renderer == null) {
                    this.renderer = new GoldenWeaponRenderer();
                }
                return this.renderer;
            }
        });
    }
}
