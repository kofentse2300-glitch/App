package com.miraculousmod.client;

import com.miraculousmod.client.vfx.ClientVfxManager;
import com.miraculousmod.core.VfxType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;

public final class ClientPacketBridge {
    public static void playAnim(int playerId, String animName, boolean priority, int fadeTicks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity e = mc.level.getEntity(playerId);
        if (e instanceof AbstractClientPlayer acp) {
            MiraculousPlayerAnimator.playAction(acp, animName, fadeTicks);
        }
    }

    public static void spawnVfx(VfxType type, double x, double y, double z,
                                double dx, double dy, double dz, float scale, int c1, int c2, int ticks) {
        ClientVfxManager.spawn(type, x, y, z, dx, dy, dz, scale, c1, c2, ticks);
    }
}
