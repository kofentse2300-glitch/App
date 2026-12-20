package com.abyssalvoyage.item;

import com.abyssalvoyage.client.render.GeoItemSimpleRenderer;
import com.abyssalvoyage.entity.HarpoonEntity;
import com.abyssalvoyage.network.ModNetwork;
import com.abyssalvoyage.network.PlayerAnimSyncPacket;
import com.abyssalvoyage.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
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
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.function.Consumer;

public class HarpoonGunItem extends Item implements GeoItem {
    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("animation.harpoon_gun.idle");
    private static final RawAnimation ANIM_FIRE = RawAnimation.begin().thenPlay("animation.harpoon_gun.fire");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public HarpoonGunItem(Properties properties) {
        super(properties);
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            HarpoonEntity harpoon = new HarpoonEntity(level, sp);
            harpoon.shootFromRotation(sp, sp.getXRot(), sp.getYRot(), 0.0f, 2.55f, 0.5f);
            level.addFreshEntity(harpoon);
            level.playSound(null, sp.blockPosition(), ModSounds.HARPOON_FIRE.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
            sp.getCooldowns().addCooldown(this, 22);
            stack.hurtAndBreak(1, sp, p -> p.broadcastBreakEvent(hand));
            ModNetwork.sendToTracking(new PlayerAnimSyncPacket(sp.getUUID(), "harpoon_fire"), sp);
            triggerAnim(sp, GeoItem.getOrAssignId(stack, sp.serverLevel()), "harpoon", "fire");
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Fires a tethered harpoon that reels in sea creatures.").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Captures tranquilized or weakened mythical beasts!").withStyle(ChatFormatting.GREEN));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar c) {
        c.add(new AnimationController<>(this, "harpoon", 1, s -> s.setAndContinue(ANIM_IDLE)).triggerableAnim("fire", ANIM_FIRE));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private GeoItemSimpleRenderer<HarpoonGunItem> renderer;
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new GeoItemSimpleRenderer<>("harpoon_gun");
                return renderer;
            }
        });
    }
}
