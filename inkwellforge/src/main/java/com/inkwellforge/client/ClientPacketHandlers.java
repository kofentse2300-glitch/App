package com.inkwellforge.client;

import com.inkwellforge.client.hud.InkwellClientState;
import com.inkwellforge.client.render.InkwellVfxManager;
import com.inkwellforge.network.S2CArenaStatePacket;
import com.inkwellforge.network.S2CPlayerAnimPacket;
import com.inkwellforge.network.S2CSpawnVfxPacket;
import com.inkwellforge.network.S2CVfxPopupPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;

public final class ClientPacketHandlers {
    public static void handleArenaState(S2CArenaStatePacket p) {
        InkwellClientState.updateFromPacket(p);
    }

    public static void handlePopup(S2CVfxPopupPacket p) {
        InkwellClientState.triggerPopup(p.text(), p.colorHex(), p.durationTicks());
    }

    public static void handleVfx(S2CSpawnVfxPacket p) {
        InkwellVfxManager.spawn(p);
    }

    public static void handlePlayerAnim(S2CPlayerAnimPacket p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            Entity e = mc.level.getEntity(p.entityId());
            if (e instanceof AbstractClientPlayer cp) {
                InkwellPlayerAnimator.playAction(cp, p.animName(), p.fadeTicks());
            }
        }
    }

    private ClientPacketHandlers() {}
}
