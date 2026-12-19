package com.tacticalarmory.gun;

import net.minecraft.world.item.Item;

public class AmmoItem extends Item {
    public final String ammoId;

    public AmmoItem(String ammoId) {
        super(new Item.Properties().stacksTo(64));
        this.ammoId = ammoId;
    }
}
