package com.blockbody.body;

import net.minecraft.world.entity.player.Player;

public final class BodyAccess {
    private BodyAccess() {}

    public static BodyState get(Player player) {
        if (player instanceof IBodyHolder holder) {
            return holder.blockbody$getBodyState();
        }
        return new BodyState();
    }
}
