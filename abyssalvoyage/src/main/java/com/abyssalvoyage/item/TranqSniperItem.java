package com.abyssalvoyage.item;

import com.abyssalvoyage.client.render.GeoItemSimpleRenderer;
import com.abyssalvoyage.entity.TranqDartProjectile;
import com.abyssalvoyage.network.ModNetwork;
import com.abyssalvoyage.network.PlayerAnimSyncPacket;
import com.abyssalvoyage.registry.ModItems;
import com.abyssalvoyage.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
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

public class TranqSniperItem extends Item implements GeoItem {
    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("animation.tranq_sniper.idle");
    private static final RawAnimation ANIM_FIRE = RawAnimation.begin().thenPlay("animation.tranq_sniper.fire");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public TranqSniperItem(Properties properties) {
        super(properties);
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    @Override public int getUseDuration(ItemStack stack) { return 72000; }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.SPYGLASS; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            ModNetwork.sendToTracking(new PlayerAnimSyncPacket(sp.getUUID(), "sniper_aim"), sp);
        }
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity living, int timeLeft) {
        if (!(living instanceof Player player)) return;
        int charge = getUseDuration(stack) - timeLeft;
        if (charge < 4) return;
        if (!player.getAbilities().instabuild && !consumeAmmo(player)) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.literal("§cOut of Tranquilizer Darts!"), true);
            }
            return;
        }
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            float power = charge >= 18 ? 140.0f : 100.0f;
            TranqDartProjectile dart = new TranqDartProjectile(level, sp, power, 4.0f);
            dart.shootFromRotation(sp, sp.getXRot(), sp.getYRot(), 0.0f, 4.2f, 0.08f);
            level.addFreshEntity(dart);
            level.playSound(null, sp.blockPosition(), ModSounds.TRANQ_SHOT.get(), SoundSource.PLAYERS, 1.25f, 1.35f);
            sp.getCooldowns().addCooldown(this, 20);
            stack.hurtAndBreak(1, sp, p -> p.broadcastBreakEvent(player.getUsedItemHand()));
            ModNetwork.sendToTracking(new PlayerAnimSyncPacket(sp.getUUID(), "gun_shoot"), sp);
            triggerAnim(sp, GeoItem.getOrAssignId(stack, sp.serverLevel()), "sniper", "fire");
        }
    }

    private boolean consumeAmmo(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(ModItems.TRANQ_DART.get())) {
                s.shrink(1);
                return true;
            }
        }
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Hold Right-Click to scope in; release to fire high-dose dart.").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.literal("Instant-stuns Megalodons & Kraken Tentacles!").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar c) {
        c.add(new AnimationController<>(this, "sniper", 1, s -> s.setAndContinue(ANIM_IDLE)).triggerableAnim("fire", ANIM_FIRE));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private GeoItemSimpleRenderer<TranqSniperItem> renderer;
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new GeoItemSimpleRenderer<>("tranq_sniper");
                return renderer;
            }
        });
    }
}
