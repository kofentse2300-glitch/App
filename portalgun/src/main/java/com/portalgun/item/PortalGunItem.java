package com.portalgun.item;

import com.portalgun.client.ClientPortalState;
import com.portalgun.client.PortalGunRenderer;
import com.portalgun.core.PortalColor;
import com.portalgun.core.PortalManager;
import com.portalgun.entity.PortalBoltEntity;
import com.portalgun.network.ModNetwork;
import com.portalgun.network.S2CPortalGunAnimPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.PacketDistributor;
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

/**
 * Smooth-sculpted 3D GeckoLib Handheld Portal Device.
 * - Right-Click: Fire Blue Portal
 * - Z:           Fire Orange Portal
 * - R:           Reload & collapse both active portals
 */
public class PortalGunItem extends Item implements GeoItem {
    public static final String TAG_COLOR = "LastPortalColor"; // 0=idle, 1=blue, 2=orange
    public static final int FIRE_COOLDOWN_TICKS = 6;
    public static final int RELOAD_COOLDOWN_TICKS = 16;

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation FIRE_BLUE_ANIM = RawAnimation.begin().thenPlay("fire_blue");
    private static final RawAnimation FIRE_ORANGE_ANIM = RawAnimation.begin().thenPlay("fire_orange");
    private static final RawAnimation RELOAD_ANIM = RawAnimation.begin().thenPlay("reload");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public PortalGunItem() {
        super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
    }

    public static boolean isHolding(Player player) {
        return player.getMainHandItem().getItem() instanceof PortalGunItem
            || player.getOffhandItem().getItem() instanceof PortalGunItem;
    }

    public static ItemStack getHeldStack(Player player) {
        if (player.getMainHandItem().getItem() instanceof PortalGunItem) return player.getMainHandItem();
        if (player.getOffhandItem().getItem() instanceof PortalGunItem) return player.getOffhandItem();
        return ItemStack.EMPTY;
    }

    public static int getColorState(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null ? tag.getInt(TAG_COLOR) : 0;
    }

    public static void setColorState(ItemStack stack, int state) {
        stack.getOrCreateTag().putInt(TAG_COLOR, state);
    }

    /** Right-click fires the Blue Portal. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            firePortal(sp, stack, PortalColor.BLUE);
        }
        return InteractionResultHolder.consume(stack);
    }

    /** Server-authoritative portal shot (used by Right-Click for Blue and Z key for Orange). */
    public static boolean firePortal(ServerPlayer player, ItemStack stack, PortalColor color) {
        if (player.getCooldowns().isOnCooldown(stack.getItem())) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        player.getCooldowns().addCooldown(stack.getItem(), FIRE_COOLDOWN_TICKS);
        setColorState(stack, color == PortalColor.BLUE ? 1 : 2);

        Vec3 look = player.getLookAngle().normalize();
        Vec3 eye = player.getEyePosition();
        Vec3 spawnPos = eye.add(look.scale(0.55));
        PortalBoltEntity bolt = new PortalBoltEntity(
            level, player.getUUID(), color, spawnPos, look, player.getDirection()
        );
        level.addFreshEntity(bolt);
        // Perform one immediate step so close-range shots snap with instant responsiveness
        bolt.tick();

        // Crisp layered sci-fi energy pulse (distinct harmonic pitch for blue vs orange)
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
            SoundEvents.SHULKER_SHOOT, SoundSource.PLAYERS, 0.42f, color.firePitch + 0.55f);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
            SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.36f, color.firePitch + 0.45f);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
            SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.PLAYERS, 0.25f, color.firePitch + 0.65f);

        if (player.connection != null) ModNetwork.CHANNEL.send(
            PacketDistributor.PLAYER.with(() -> player),
            new S2CPortalGunAnimPacket(color == PortalColor.BLUE
                ? S2CPortalGunAnimPacket.ANIM_FIRE_BLUE
                : S2CPortalGunAnimPacket.ANIM_FIRE_ORANGE)
        );
        return true;
    }

    /** Server-authoritative reload / reset (R key): vents the chamber and clears both portals. */
    public static int reloadPortals(ServerPlayer player, ItemStack stack) {
        if (player.getCooldowns().isOnCooldown(stack.getItem())) {
            return -1;
        }
        ServerLevel level = player.serverLevel();
        player.getCooldowns().addCooldown(stack.getItem(), RELOAD_COOLDOWN_TICKS);
        setColorState(stack, 0);

        int removed = PortalManager.clearOwned(level, player.getUUID());

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
            SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.52f, 1.35f);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
            SoundEvents.PISTON_CONTRACT, SoundSource.PLAYERS, 0.28f, 1.65f);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
            SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.35f, 1.45f);

        player.displayClientMessage(
            Component.translatable(removed > 0 ? "message.portalgun.reloaded" : "message.portalgun.no_portals")
                .withStyle(ChatFormatting.AQUA),
            true
        );

        if (player.connection != null) ModNetwork.CHANNEL.send(
            PacketDistributor.PLAYER.with(() -> player),
            new S2CPortalGunAnimPacket(S2CPortalGunAnimPacket.ANIM_RELOAD)
        );
        return removed;
    }

    /** Keep the gun steady when LastPortalColor NBT updates — no hotbar re-equip dip! */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public boolean isDamageable(ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.portalgun.subtitle").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.portalgun.controls_blue").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.portalgun.controls_orange", "Z").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.portalgun.controls_reload", "R").withStyle(ChatFormatting.WHITE));
        tooltip.add(Component.translatable("tooltip.portalgun.physics").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "portal_gun_ctrl", 2, state -> {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                int anim = ClientPortalState.getCurrentGunAnim();
                if (anim == S2CPortalGunAnimPacket.ANIM_FIRE_BLUE) {
                    if (ClientPortalState.consumeGunAnimRestart()) state.getController().forceAnimationReset();
                    return state.setAndContinue(FIRE_BLUE_ANIM);
                } else if (anim == S2CPortalGunAnimPacket.ANIM_FIRE_ORANGE) {
                    if (ClientPortalState.consumeGunAnimRestart()) state.getController().forceAnimationReset();
                    return state.setAndContinue(FIRE_ORANGE_ANIM);
                } else if (anim == S2CPortalGunAnimPacket.ANIM_RELOAD) {
                    if (ClientPortalState.consumeGunAnimRestart()) state.getController().forceAnimationReset();
                    return state.setAndContinue(RELOAD_ANIM);
                }
            }
            return state.setAndContinue(IDLE_ANIM);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private PortalGunRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (this.renderer == null) {
                    this.renderer = new PortalGunRenderer();
                }
                return this.renderer;
            }
        });
    }
}
