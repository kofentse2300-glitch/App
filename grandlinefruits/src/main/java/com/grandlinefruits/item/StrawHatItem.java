package com.grandlinefruits.item;

import com.grandlinefruits.client.ClientRendererHooks;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.DistExecutor;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public class StrawHatItem extends ArmorItem implements GeoItem {
    public static volatile BooleanSupplier isHatHoldingClient = () -> false;

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("animation.straw_hat.idle");
    private static final RawAnimation HOLD_ANIM = RawAnimation.begin().thenLoop("animation.straw_hat.hat_hold");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private static final ArmorMaterial STRAW_MATERIAL = new ArmorMaterial() {
        @Override public int getDurabilityForType(Type type) { return 480; }
        @Override public int getDefenseForType(Type type) { return 3; }
        @Override public int getEnchantmentValue() { return 18; }
        @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_LEATHER; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(Items.WHEAT); }
        @Override public String getName() { return "grandlinefruits:straw_hat"; }
        @Override public float getToughness() { return 1.0f; }
        @Override public float getKnockbackResistance() { return 0.1f; }
    };

    public StrawHatItem(Properties props) {
        super(STRAW_MATERIAL, Type.HELMET, props.rarity(Rarity.RARE));
    }

    public static boolean isWearing(Player player) {
        if (player == null) return false;
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        return head.getItem() instanceof StrawHatItem;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "hat_idle", 4, state -> {
            if (isHatHoldingClient.getAsBoolean()) {
                return state.setAndContinue(HOLD_ANIM);
            }
            return state.setAndContinue(IDLE_ANIM);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientRendererHooks.initStrawHatClient(consumer));
    }
}
