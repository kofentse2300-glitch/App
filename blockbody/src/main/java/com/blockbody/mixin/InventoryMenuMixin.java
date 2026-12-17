package com.blockbody.mixin;

import com.blockbody.body.BodyPartContainer;
import com.blockbody.body.BodyPartSlot;
import com.blockbody.body.BodySlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InventoryMenu.class)
public abstract class InventoryMenuMixin extends AbstractContainerMenu {
    protected InventoryMenuMixin(MenuType<?> type, int containerId) {
        super(type, containerId);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void blockbody$addBodySlots(Inventory playerInventory, boolean active, Player owner, CallbackInfo ci) {
        // Move vanilla offhand slot (index 45) under the crafting result slot so YOUR BODY fits cleanly
        if (this.slots.size() > 45) {
            Slot offhand = this.slots.get(45);
            ((SlotAccessor) offhand).blockbody$setX(154);
            ((SlotAccessor) offhand).blockbody$setY(62);
        }

        BodyPartContainer bodyContainer = new BodyPartContainer(owner);
        for (BodySlot slot : BodySlot.values()) {
            this.addSlot(new BodyPartSlot(bodyContainer, slot, slot.invX(), slot.invY()));
        }
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void blockbody$quickMoveBodySlots(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
        if (index >= 46 && index < this.slots.size()) {
            Slot slot = this.slots.get(index);
            if (slot != null && slot.hasItem()) {
                ItemStack stack = slot.getItem();
                ItemStack copy = stack.copy();
                if (!this.moveItemStackTo(stack, 9, 45, false)) {
                    cir.setReturnValue(ItemStack.EMPTY);
                    return;
                }
                if (stack.isEmpty()) {
                    slot.setByPlayer(ItemStack.EMPTY);
                } else {
                    slot.setChanged();
                }
                slot.onTake(player, stack);
                cir.setReturnValue(copy);
                return;
            }
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }
}
