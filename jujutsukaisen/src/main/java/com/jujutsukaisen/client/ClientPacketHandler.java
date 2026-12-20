package com.jujutsukaisen.client;

import com.jujutsukaisen.capability.JujutsuDataClient;
import com.jujutsukaisen.client.animation.JujutsuPlayerAnimator;
import com.jujutsukaisen.client.camera.CameraEffectsManager;
import com.jujutsukaisen.client.domain.ClientDomainState;
import com.jujutsukaisen.client.render.VfxBurstManager;
import com.jujutsukaisen.network.packet.CameraEffectS2CPacket;
import com.jujutsukaisen.network.packet.DomainSyncS2CPacket;
import com.jujutsukaisen.network.packet.PlayAnimationS2CPacket;
import com.jujutsukaisen.network.packet.SyncJujutsuDataS2CPacket;
import com.jujutsukaisen.network.packet.VfxBurstS2CPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;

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

    public static void handlePlayAnimation(PlayAnimationS2CPacket msg) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Entity entity = mc.level.getEntity(msg.getEntityId());
        if (entity instanceof AbstractClientPlayer player) {
            JujutsuPlayerAnimator.playAction(player, msg.getAnimationName(), msg.getFadeTicks(), msg.isShowFirstPerson());
        }
    }

    public static void handleDomainSync(DomainSyncS2CPacket msg) {
        ClientDomainState.applyPacket(msg);
    }

    private ClientPacketHandler() {}
}
