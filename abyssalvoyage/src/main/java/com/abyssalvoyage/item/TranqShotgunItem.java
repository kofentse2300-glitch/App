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

public class TranqShotgunItem extends Item implements GeoItem {
    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("animation.tranq_shotgun.idle");
    private static final RawAnimation ANIM_FIRE = RawAnimation.begin().thenPlay("animation.tranq_shotgun.fire");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public TranqShotgunItem(Properties properties) {
        super(properties);
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.getAbilities().instabuild && !consumeAmmo(player)) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.literal("§cOut of Tranquilizer Darts! Craft more with Piranha Fangs & Venom."), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            for (int i = 0; i < 6; i++) {
                TranqDartProjectile dart = new TranqDartProjectile(level, sp, 28.0f, 2.0f);
                dart.shootFromRotation(sp,
                        sp.getXRot() + (level.random.nextFloat() - 0.5f) * 6.0f,
                        sp.getYRot() + (level.random.nextFloat() - 0.5f) * 9.5f,
                        0.0f, 2.65f, 1.4f);
                level.addFreshEntity(dart);
            }
            level.playSound(null, sp.blockPosition(), ModSounds.TRANQ_SHOT.get(), SoundSource.PLAYERS, 1.05f, 0.85f);
            sp.getCooldowns().addCooldown(this, 16);
            stack.hurtAndBreak(1, sp, p -> p.broadcastBreakEvent(hand));
            ModNetwork.sendToTracking(new PlayerAnimSyncPacket(sp.getUUID(), "gun_shoot"), sp);
            triggerAnim(sp, GeoItem.getOrAssignId(stack, sp.serverLevel()), "gun", "fire");
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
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
        tooltip.add(Component.literal("Fires a 6-dart tranquilizer spread (immobilizes on hit).").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Uses Tranquilizer Darts (craft from Piranha drops).").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar c) {
        c.add(new AnimationController<>(this, "gun", 1, s -> s.setAndContinue(ANIM_IDLE)).triggerableAnim("fire", ANIM_FIRE));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private GeoItemSimpleRenderer<TranqShotgunItem> renderer;
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new GeoItemSimpleRenderer<>("tranq_shotgun");
                return renderer;
            }
        });
    }
}
