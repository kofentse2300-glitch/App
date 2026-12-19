package com.realballistics.item;

import com.realballistics.client.GunModelRenderer;
import com.realballistics.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

public class GunItem extends Item {
    public static final String TAG_AMMO = "RBAmmo";
    public static final String TAG_AUTO = "RBAuto";
    public static final String TAG_LAST_SHOT = "RBLastShot";
    public static final String TAG_RELOADING = "RBReloading";
    public static final String TAG_RELOAD_END = "RBReloadEnd";

    private final GunType gunType;

    public GunItem(GunType gunType, Properties properties) {
        super(properties);
        this.gunType = gunType;
    }

    public GunType getGunType() {
        return gunType;
    }

    public int getAmmo(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        if (!tag.contains(TAG_AMMO)) {
            tag.putInt(TAG_AMMO, gunType.magSize);
        }
        return Math.max(0, Math.min(gunType.magSize, tag.getInt(TAG_AMMO)));
    }

    public void setAmmo(ItemStack stack, int ammo) {
        stack.getOrCreateTag().putInt(TAG_AMMO, Math.max(0, Math.min(gunType.magSize, ammo)));
    }

    public boolean isAutoMode(ItemStack stack) {
        if (!gunType.supportsAuto) return false;
        CompoundTag tag = stack.getOrCreateTag();
        if (!tag.contains(TAG_AUTO)) {
            tag.putBoolean(TAG_AUTO, true);
        }
        return tag.getBoolean(TAG_AUTO);
    }

    public void toggleFireMode(ItemStack stack, Player player) {
        if (!gunType.supportsAuto) {
            player.displayClientMessage(Component.literal("SEMI-AUTO ONLY").withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        boolean next = !isAutoMode(stack);
        stack.getOrCreateTag().putBoolean(TAG_AUTO, next);
        player.displayClientMessage(
                Component.literal("Mode: " + (next ? "FULL AUTO" : "SEMI-AUTO"))
                        .withStyle(next ? ChatFormatting.GOLD : ChatFormatting.AQUA),
                true
        );
    }

    public boolean isReloading(ItemStack stack, long gameTime) {
        CompoundTag tag = stack.getOrCreateTag();
        if (!tag.getBoolean(TAG_RELOADING)) return false;
        if (gameTime >= tag.getLong(TAG_RELOAD_END)) {
            tag.putBoolean(TAG_RELOADING, false);
            return false;
        }
        return true;
    }

    public void startReload(ItemStack stack, long gameTime) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putBoolean(TAG_RELOADING, true);
        tag.putLong(TAG_RELOAD_END, gameTime + gunType.reloadTicks);
    }

    public void finishReload(ItemStack stack, Player player) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putBoolean(TAG_RELOADING, false);
        int current = getAmmo(stack);
        int needed = gunType.magSize - current;
        if (needed <= 0) return;

        if (player.getAbilities().instabuild) {
            setAmmo(stack, gunType.magSize);
            return;
        }

        Item ammoItem = ModItems.getAmmoFor(gunType);
        int taken = 0;
        for (int i = 0; i < player.getInventory().getContainerSize() && taken < needed; i++) {
            ItemStack inv = player.getInventory().getItem(i);
            if (inv.is(ammoItem)) {
                int remove = Math.min(needed - taken, inv.getCount());
                inv.shrink(remove);
                taken += remove;
            }
        }
        setAmmo(stack, current + taken);
    }

    public boolean hasReserveAmmo(Player player) {
        if (player.getAbilities().instabuild) return true;
        Item ammoItem = ModItems.getAmmoFor(gunType);
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(ammoItem)) return true;
        }
        return false;
    }

    public int countReserveAmmo(Player player) {
        if (player.getAbilities().instabuild) return 999;
        Item ammoItem = ModItems.getAmmoFor(gunType);
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack inv = player.getInventory().getItem(i);
            if (inv.is(ammoItem)) total += inv.getCount();
        }
        return total;
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return false;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.realballistics.ammo", getAmmo(stack), gunType.magSize)
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.realballistics.controls")
                .withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return GunModelRenderer.getInstance();
            }
        });
    }
}
