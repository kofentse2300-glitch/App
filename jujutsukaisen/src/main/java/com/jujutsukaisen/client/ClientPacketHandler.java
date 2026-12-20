package com.jujutsukaisen.client;

import com.jujutsukaisen.capability.JujutsuDataClient;
import com.jujutsukaisen.client.camera.CameraEffectsManager;
import com.jujutsukaisen.client.render.VfxBurstManager;
import com.jujutsukaisen.network.packet.CameraEffectS2CPacket;
import com.jujutsukaisen.network.packet.SyncJujutsuDataS2CPacket;
import com.jujutsukaisen.network.packet.VfxBurstS2CPacket;
import net.minecraft.client.Minecraft;

public final class ClientPacketHandler {
    public static void handleSync(SyncJujutsuDataS2CPacket msg) {
        Minecraft mc = Minecraft.getInstance();
        int localId = mc.player != null ? mc.player.getId() : -1;
        JujutsuDataClient.applySync(msg.getEntityId(), localId, msg.getDataTag());
    }

    public static void handleCameraEffect(CameraEffectS2CPacket msg) {
        CameraEffectsManager.applyPacket(msg);
    }

    public static void handleVfxBurst(VfxBurstS2CPacket msg) {
        VfxBurstManager.addBurst(msg);
    }

    private ClientPacketHandler() {}
}
