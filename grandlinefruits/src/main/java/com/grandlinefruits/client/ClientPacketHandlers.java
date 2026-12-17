package com.grandlinefruits.client;

import com.grandlinefruits.ability.CameraProfile;
import com.grandlinefruits.ability.GearForm;
import com.grandlinefruits.network.PlayPlayerAnimPacket;
import com.grandlinefruits.network.SyncDevilFruitPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;

public final class ClientPacketHandlers {
    private ClientPacketHandlers() {}

    public static void handleSync(SyncDevilFruitPacket msg) {
        ClientFruitState.updateFromNbt(msg.nbt());
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && !msg.animName().isEmpty()) {
            PlayerAnimationController.playAction(mc.player, msg.animName());
        }
        if (!msg.cutsceneFormId().isEmpty()) {
            CinematicsManager.startCutscene(GearForm.byId(msg.cutsceneFormId()));
        }
        if (!msg.cameraProfileName().isEmpty() && !"NONE".equals(msg.cameraProfileName())) {
            try {
                CinematicsManager.startAttackCamera(CameraProfile.valueOf(msg.cameraProfileName()));
            } catch (IllegalArgumentException ignored) {}
        }
    }

    public static void handleRemoteAnim(PlayPlayerAnimPacket msg) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var player = mc.level.getPlayerByUUID(msg.playerUuid());
        if (player instanceof AbstractClientPlayer acp && acp != mc.player) {
            PlayerAnimationController.playAction(acp, msg.animName());
        }
    }
}
