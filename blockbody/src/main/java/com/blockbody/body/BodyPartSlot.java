package com.blockbody.body;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

public final class BodyPartSlot extends Slot {
    private final BodySlot bodySlot;

    public BodyPartSlot(Container container, BodySlot bodySlot, int x, int y) {
        super(container, bodySlot.index(), x, y);
        this.bodySlot = bodySlot;
    }

    public BodySlot getBodySlot() {
        return bodySlot;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof BlockItem;
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return 1;
    }
}
