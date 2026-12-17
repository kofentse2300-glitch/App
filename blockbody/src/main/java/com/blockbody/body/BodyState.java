package com.blockbody.body;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Arrays;

public final class BodyState {
    public static final int SLOT_COUNT = BodySlot.values().length;

    private final ItemStack[] slots = new ItemStack[SLOT_COUNT];

    public BodyState() {
        Arrays.fill(slots, ItemStack.EMPTY);
    }

    public ItemStack getStack(BodySlot slot) {
        return slots[slot.index()];
    }

    public void setStack(BodySlot slot, ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof BlockItem)) {
            slots[slot.index()] = ItemStack.EMPTY;
            return;
        }
        ItemStack single = stack.copy();
        single.setCount(1);
        slots[slot.index()] = single;
    }

    public ItemStack removeStack(BodySlot slot, int amount) {
        ItemStack existing = slots[slot.index()];
        if (existing.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        slots[slot.index()] = ItemStack.EMPTY;
        return existing;
    }

    public void clear() {
        Arrays.fill(slots, ItemStack.EMPTY);
    }

    public boolean has(BodySlot slot) {
        return !slots[slot.index()].isEmpty() && slots[slot.index()].getItem() instanceof BlockItem;
    }

    public boolean hasTorso() {
        return has(BodySlot.TORSO);
    }

    public boolean hasMainArm() {
        return has(BodySlot.MAIN_ARM);
    }

    public boolean hasOffArm() {
        return has(BodySlot.OFF_ARM);
    }

    public boolean hasHeart() {
        return has(BodySlot.HEART);
    }

    public boolean hasLeftLeg() {
        return has(BodySlot.LEFT_LEG);
    }

    public boolean hasRightLeg() {
        return has(BodySlot.RIGHT_LEG);
    }

    public boolean hasAnyLeg() {
        return hasLeftLeg() || hasRightLeg();
    }

    public boolean isJustRollingHead() {
        return !hasTorso() && !hasAnyLeg();
    }

    public int getEquippedCount() {
        int count = 0;
        for (ItemStack s : slots) {
            if (!s.isEmpty()) count++;
        }
        return count;
    }

    public Block getBlock(BodySlot slot) {
        ItemStack stack = slots[slot.index()];
        if (!stack.isEmpty() && stack.getItem() instanceof BlockItem bi) {
            return bi.getBlock();
        }
        return Blocks.AIR;
    }

    public BlockState getBlockState(BodySlot slot) {
        return getBlock(slot).defaultBlockState();
    }

    public CompoundTag save() {
        CompoundTag root = new CompoundTag();
        ListTag list = new ListTag();
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (!slots[i].isEmpty()) {
                CompoundTag entry = new CompoundTag();
                entry.putByte("Slot", (byte) i);
                slots[i].save(entry);
                list.add(entry);
            }
        }
        root.put("Slots", list);
        return root;
    }

    public void load(CompoundTag root) {
        clear();
        if (root == null || !root.contains("Slots", Tag.TAG_LIST)) {
            return;
        }
        ListTag list = root.getList("Slots", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int idx = entry.getByte("Slot") & 255;
            if (idx < SLOT_COUNT) {
                ItemStack stack = ItemStack.of(entry);
                if (!stack.isEmpty() && stack.getItem() instanceof BlockItem) {
                    stack.setCount(1);
                    slots[idx] = stack;
                }
            }
        }
    }

    public BodyState copy() {
        BodyState copy = new BodyState();
        for (int i = 0; i < SLOT_COUNT; i++) {
            copy.slots[i] = slots[i].copy();
        }
        return copy;
    }

    public void copyFrom(BodyState other) {
        for (int i = 0; i < SLOT_COUNT; i++) {
            this.slots[i] = other.slots[i].copy();
        }
    }

    public boolean equalsState(BodyState other) {
        if (other == null) return false;
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (!ItemStack.matches(this.slots[i], other.slots[i])) {
                return false;
            }
        }
        return true;
    }
}
