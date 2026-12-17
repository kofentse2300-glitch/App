package com.grandlinefruits.item;

import com.grandlinefruits.ability.GearForm;
import com.grandlinefruits.capability.DevilFruitProvider;
import com.grandlinefruits.client.ClientRendererHooks;
import com.grandlinefruits.network.NetworkHandler;
import com.grandlinefruits.network.SyncDevilFruitPacket;
import com.grandlinefruits.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.DistExecutor;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.function.Consumer;

public class GumGumFruitItem extends Item implements GeoItem {
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("animation.gum_gum_fruit.idle");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public GumGumFruitItem(Properties props) {
        super(props.rarity(Rarity.EPIC).food(new FoodProperties.Builder()
                .nutrition(6)
                .saturationMod(0.8f)
                .alwaysEat()
                .build()));
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.EAT;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return super.use(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide && entity instanceof ServerPlayer sp) {
            sp.getCapability(DevilFruitProvider.DEVIL_FRUIT_CAP).ifPresent(data -> {
                data.setHasGumGumFruit(true);
                data.setCurrentForm(GearForm.NO_GEAR);
                NetworkHandler.sendToPlayer(sp, new SyncDevilFruitPacket(data.saveNbt(), "", "", "NONE"));
            });
            level.playSound(null, sp.blockPosition(), ModSounds.FRUIT_EAT.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
            sp.displayClientMessage(Component.translatable("message.grandlinefruits.ate_fruit"), true);
        }
        return result;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "idle", 0, state -> state.setAndContinue(IDLE_ANIM)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientRendererHooks.initGumGumFruitClient(consumer));
    }
}
