package com.abyssalvoyage.client;

import com.abyssalvoyage.entity.CustomShipEntity;
import com.abyssalvoyage.network.ShipCellPacket;
import com.abyssalvoyage.network.ShipStatePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Client-only helpers called (lazily) from common classes and packet handlers. */
public final class ClientShipSupport {
    private ClientShipSupport() {}

    public static Player localPlayer() {
        return Minecraft.getInstance().player;
    }

    public static void applyState(ShipStatePacket p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity e = mc.level.getEntity(p.id());
        if (e instanceof CustomShipEntity ship) {
            ship.clientApplyState(p.x(), p.y(), p.z(), p.qx(), p.qy(), p.qz(), p.qw(), p.steer(), p.throttle());
        }
    }

    public static void removeCell(ShipCellPacket p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity e = mc.level.getEntity(p.id());
        if (e instanceof CustomShipEntity ship) ship.clientRemoveCell(p.cell());
    }
}
