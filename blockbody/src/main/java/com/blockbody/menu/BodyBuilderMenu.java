package com.blockbody.menu;

import com.blockbody.body.BodyPartContainer;
import com.blockbody.body.BodyPartSlot;
import com.blockbody.body.BodySlot;
import com.blockbody.body.BodyState;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

public class BodyBuilderMenu extends AbstractContainerMenu {
    private final Player player;
    private final BodyPartContainer bodyContainer;

    public BodyBuilderMenu(int containerId, Inventory playerInv) {
        super(ModMenus.BODY_BUILDER.get(), containerId);
        this.player = playerInv.player;
        this.bodyContainer = new BodyPartContainer(this.player);

        // 6 Body Slots arranged on the left-center card (slots 0..5)
        this.addSlot(new BodyPartSlot(bodyContainer, BodySlot.MAIN_ARM, 26, 22));
        this.addSlot(new BodyPartSlot(bodyContainer, BodySlot.TORSO, 48, 22));
        this.addSlot(new BodyPartSlot(bodyContainer, BodySlot.OFF_ARM, 70, 22));
        this.addSlot(new BodyPartSlot(bodyContainer, BodySlot.HEART, 48, 44));
        this.addSlot(new BodyPartSlot(bodyContainer, BodySlot.LEFT_LEG, 37, 66));
        this.addSlot(new BodyPartSlot(bodyContainer, BodySlot.RIGHT_LEG, 59, 66));

        // Player Inventory (slots 6..32)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 102 + row * 18));
            }
        }
        // Hotbar (slots 33..41)
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col, 8 + col * 18, 160));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return player == this.player && player.isAlive();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            copy = stack.copy();
            if (index < BodyState.SLOT_COUNT) {
                if (!this.moveItemStackTo(stack, BodyState.SLOT_COUNT, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (stack.getItem() instanceof BlockItem) {
                if (!this.moveItemStackTo(stack, 0, BodyState.SLOT_COUNT, false)) {
                    if (index < 33) {
                        if (!this.moveItemStackTo(stack, 33, 42, false)) return ItemStack.EMPTY;
                    } else if (!this.moveItemStackTo(stack, 6, 33, false)) {
                        return ItemStack.EMPTY;
                    }
                }
            } else {
                if (index < 33) {
                    if (!this.moveItemStackTo(stack, 33, 42, false)) return ItemStack.EMPTY;
                } else if (!this.moveItemStackTo(stack, 6, 33, false)) {
                    return ItemStack.EMPTY;
                }
            }

            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            if (stack.getCount() == copy.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, stack);
        }
        return copy;
    }
}
