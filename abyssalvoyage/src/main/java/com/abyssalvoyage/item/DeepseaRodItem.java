package com.abyssalvoyage.item;

import com.abyssalvoyage.client.render.GeoItemSimpleRenderer;
import com.abyssalvoyage.entity.DeepseaBobberEntity;
import com.abyssalvoyage.network.ModNetwork;
import com.abyssalvoyage.network.PlayerAnimSyncPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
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

public class DeepseaRodItem extends Item implements GeoItem {
    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("animation.deepsea_rod.idle");
    private static final RawAnimation ANIM_CAST = RawAnimation.begin().thenPlay("animation.deepsea_rod.cast");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public DeepseaRodItem(Properties properties) {
        super(properties);
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            DeepseaBobberEntity existing = DeepseaBobberEntity.getActiveFor(sp);
            if (existing != null) {
                if (existing.isBiting()) {
                    // Touchscreen & mouse-friendly reel pulse during an active bite!
                    existing.onPlayerReelPress();
                } else {
                    existing.discard();
                    sp.displayClientMessage(Component.literal("§7Line retrieved."), true);
                }
            } else {
                DeepseaBobberEntity bobber = new DeepseaBobberEntity(level, sp);
                level.addFreshEntity(bobber);
                level.playSound(null, sp.blockPosition(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.85f, 1.0f);
                ModNetwork.sendToTracking(new PlayerAnimSyncPacket(sp.getUUID(), "rod_cast"), sp);
                triggerAnim(sp, GeoItem.getOrAssignId(stack, sp.serverLevel()), "rod", "cast");
                sp.displayClientMessage(Component.literal("§bCast! Wait ~2 seconds for a bite, then spam §f[R] §bor tap §fUse§b."), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Right-click / Use to cast into the deep sea.").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("When a fish bites, spam [R] or tap Use to reel in!").withStyle(ChatFormatting.GOLD));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "rod", 2, s -> s.setAndContinue(ANIM_IDLE))
                .triggerableAnim("cast", ANIM_CAST));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private GeoItemSimpleRenderer<DeepseaRodItem> renderer;
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new GeoItemSimpleRenderer<>("deepsea_rod");
                return renderer;
            }
        });
    }
}
