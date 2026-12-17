package com.blockbody.body;

import com.blockbody.server.BodyGameplayHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

public final class BodyPartContainer implements Container {
    private final Player owner;

    public BodyPartContainer(Player owner) {
        this.owner = owner;
    }

    private BodyState state() {
        return BodyAccess.get(owner);
    }

    @Override
    public int getContainerSize() {
        return BodyState.SLOT_COUNT;
    }

    @Override
    public boolean isEmpty() {
        return state().getEquippedCount() == 0;
    }

    @Override
    public ItemStack getItem(int index) {
        return state().getStack(BodySlot.byIndex(index));
    }

    @Override
    public ItemStack removeItem(int index, int count) {
        ItemStack removed = state().removeStack(BodySlot.byIndex(index), count);
        if (!removed.isEmpty()) {
            setChanged();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int index) {
        return state().removeStack(BodySlot.byIndex(index), 1);
    }

    @Override
    public void setItem(int index, ItemStack stack) {
        state().setStack(BodySlot.byIndex(index), stack);
        setChanged();
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public void setChanged() {
        if (owner instanceof ServerPlayer sp) {
            BodyGameplayHandler.onBodyChanged(sp);
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return player == owner && owner.isAlive();
    }

    @Override
    public boolean canPlaceItem(int index, ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof BlockItem;
    }

    @Override
    public void clearContent() {
        state().clear();
        setChanged();
    }
}
