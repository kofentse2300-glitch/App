package com.tacticalarmory.gun;

import com.tacticalarmory.client.render.GeoGunRenderer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

public class GunItem extends Item implements GeoItem {
    public static final String TAG_AMMO = "Ammo";
    public static final String TAG_RELOAD_END = "ReloadEndTick";
    public static final String TAG_COOLDOWN_END = "CooldownEndTick";

    public static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("idle");
    public static final RawAnimation ANIM_SHOOT = RawAnimation.begin().thenPlay("shoot");
    public static final RawAnimation ANIM_RELOAD = RawAnimation.begin().thenPlay("reload");
    public static final RawAnimation ANIM_INSPECT = RawAnimation.begin().thenPlay("inspect");

    public final GunSpec spec;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public GunItem(GunSpec spec) {
        super(new Item.Properties().stacksTo(1));
        this.spec = spec;
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 2, state -> PlayState.CONTINUE)
                .triggerableAnim("shoot", ANIM_SHOOT)
                .triggerableAnim("reload", ANIM_RELOAD)
                .triggerableAnim("inspect", ANIM_INSPECT)
                .triggerableAnim("idle", ANIM_IDLE));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public void triggerGunAnim(ItemStack stack, Player player, String animName) {
        if (player.level() instanceof ServerLevel sl) {
            triggerAnim(player, GeoItem.getOrAssignId(stack, sl), "main", animName);
        }
    }

    public int getAmmo(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG_AMMO)) {
            return spec.magSize;
        }
        return Math.max(0, Math.min(spec.magSize, tag.getInt(TAG_AMMO)));
    }

    public void setAmmo(ItemStack stack, int ammo) {
        stack.getOrCreateTag().putInt(TAG_AMMO, Math.max(0, Math.min(spec.magSize, ammo)));
    }

    public boolean isReloading(ItemStack stack, long gameTime) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getLong(TAG_RELOAD_END) > gameTime;
    }

    public float getReloadProgress(ItemStack stack, long gameTime, float partialTick) {
        CompoundTag tag = stack.getTag();
        if (tag == null) return 0.0F;
        long end = tag.getLong(TAG_RELOAD_END);
        if (end <= gameTime) return 0.0F;
        float remaining = (end - gameTime) - partialTick;
        return Math.max(0.0F, Math.min(1.0F, 1.0F - (remaining / (float) spec.reloadTicks)));
    }

    public boolean canFire(ItemStack stack, long gameTime) {
        if (getAmmo(stack) <= 0) return false;
        if (isReloading(stack, gameTime)) return false;
        CompoundTag tag = stack.getTag();
        return tag == null || tag.getLong(TAG_COOLDOWN_END) <= gameTime;
    }

    public static int countReserveAmmo(Player player, GunSpec spec) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.getItem() instanceof AmmoItem ammo && ammo.ammoId.equals(spec.ammoId)) {
                total += st.getCount();
            }
        }
        return total;
    }

    public static int consumeReserveAmmo(Player player, GunSpec spec, int maxNeeded) {
        if (player.getAbilities().instabuild) return maxNeeded;
        int taken = 0;
        for (int i = 0; i < player.getInventory().getContainerSize() && taken < maxNeeded; i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.getItem() instanceof AmmoItem ammo && ammo.ammoId.equals(spec.ammoId)) {
                int take = Math.min(maxNeeded - taken, st.getCount());
                st.shrink(take);
                taken += take;
            }
        }
        return taken;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Ammo: " + getAmmo(stack) + " / " + spec.magSize).withStyle(ChatFormatting.GOLD));
        tip.add(Component.literal("Damage: " + String.format("%.1f", spec.damagePerPellet)
                + (spec.pellets > 1 ? " x" + spec.pellets : "")).withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("R: Reload | RMB: Aim | G: Inspect | O: Shaders").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private GeoGunRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (this.renderer == null) {
                    this.renderer = new GeoGunRenderer();
                }
                return this.renderer;
            }
        });
    }
}
