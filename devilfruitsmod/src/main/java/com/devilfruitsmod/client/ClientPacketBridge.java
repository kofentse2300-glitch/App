package com.devilfruitsmod.client;

import com.devilfruitsmod.client.vfx.ClientVfxManager;
import com.devilfruitsmod.core.CameraStyle;
import com.devilfruitsmod.core.GearForm;
import com.devilfruitsmod.network.S2CAttackCameraPacket;
import com.devilfruitsmod.network.S2CCutscenePacket;
import com.devilfruitsmod.network.S2CPlayAnimPacket;
import com.devilfruitsmod.network.S2CScreenShakePacket;
import com.devilfruitsmod.network.S2CSpawnVfxPacket;
import com.devilfruitsmod.network.S2CSyncStatePacket;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;

public final class ClientPacketBridge {
    public static void onSyncState(S2CSyncStatePacket msg) {
        Minecraft mc = Minecraft.getInstance();
        boolean isLocal = mc.player != null && mc.player.getId() == msg.entityId();
        ClientState.updatePlayer(msg, isLocal);
    }

    public static void onPlayAnim(S2CPlayAnimPacket msg) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity e = mc.level.getEntity(msg.entityId());
        if (e instanceof AbstractClientPlayer acp) {
            NikaPlayerAnimator.playAction(acp, msg.animName(), msg.fadeTicks());
        }
    }

    public static void onCutscene(S2CCutscenePacket msg) {
        Minecraft mc = Minecraft.getInstance();
        if (!ClientState.isInCutscene() && !ClientState.isInAttackCamera()) {
            ClientState.savedCameraType = mc.options.getCameraType();
        }
        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        ClientState.cutsceneForm = GearForm.byIndex(msg.targetFormIndex());
        ClientState.cutsceneTicks = Math.max(1, msg.durationTicks());
        ClientState.cutsceneTotal = Math.max(1, msg.durationTicks());
        ClientState.cutsceneBaseYaw = msg.baseYaw();
        ClientState.attackCamTicks = 0;
    }

    public static void onAttackCamera(S2CAttackCameraPacket msg) {
        Minecraft mc = Minecraft.getInstance();
        if (ClientState.isInCutscene()) return;
        CameraStyle style = CameraStyle.byOrdinal(msg.styleOrdinal());
        if (style == CameraStyle.NONE) return;
        if (!ClientState.isInAttackCamera()) {
            ClientState.savedCameraType = mc.options.getCameraType();
        }
        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        ClientState.attackCamStyle = style;
        ClientState.attackCamTicks = Math.max(1, msg.durationTicks());
        ClientState.attackCamTotal = Math.max(1, msg.durationTicks());
        ClientState.attackCamYaw = msg.baseYaw();
        ClientState.attackCamPitch = msg.basePitch();
    }

    public static void onSpawnVfx(S2CSpawnVfxPacket msg) {
        ClientVfxManager.spawn(msg);
    }

    public static void onScreenShake(S2CScreenShakePacket msg) {
        if (msg.intensity() >= ClientState.shakeIntensity || ClientState.shakeTicks <= 2) {
            ClientState.shakeIntensity = msg.intensity();
            ClientState.shakeTicks = Math.max(1, msg.ticks());
            ClientState.shakeMaxTicks = Math.max(1, msg.ticks());
        }
        if (msg.impactFlashTicks() > 0) {
            ClientState.flashTicks = Math.min(4, msg.impactFlashTicks());
            ClientState.flashMaxTicks = ClientState.flashTicks;
            ClientState.flashColor = msg.flashColor();
        }
    }

    private ClientPacketBridge() {}
}
