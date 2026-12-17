package com.toonphysics.client;

import com.toonphysics.core.EntityCartoonState;
import com.toonphysics.core.PocketPhysicsMode;
import com.toonphysics.network.CameraKickS2CPacket;
import com.toonphysics.network.ComicPopS2CPacket;
import com.toonphysics.network.SyncCartoonStateS2CPacket;
import com.toonphysics.network.SyncStudioConfigS2CPacket;
import com.toonphysics.network.TunnelTraverseS2CPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class ClientPacketHandlers {
    private ClientPacketHandlers() {}

    public static void handleStateSync(SyncCartoonStateS2CPacket msg) {
        EntityCartoonState st = ClientCartoonState.getOrCreate(msg.entityId());
        boolean wasPancaked = st.isPancaked();
        st.scaleY = msg.scaleY();
        st.scaleYVel = msg.scaleYVel();
        st.coyoteTicksLeft = msg.coyoteTicks();
        st.coyoteGulpTicks = msg.coyoteGulpTicks();
        st.squashedTicks = msg.squashedTicks();
        st.selfSquashTicks = msg.selfSquashTicks();
        st.wheelSpinTicks = Math.max(st.wheelSpinTicks, msg.wheelSpinTicks());
        st.peelOutTicks = Math.max(st.peelOutTicks, msg.peelOutTicks());
        st.skidTicks = msg.skidTicks();
        st.malletPopTicks = msg.malletPopTicks();
        st.malletSlamTicks = msg.malletSlamTicks();
        st.malletSlamPower = msg.malletSlamPower();
        st.malletWhackTicks = msg.malletWhackTicks();
        st.rugPullTicks = msg.rugPullTicks();
        st.pinwheelTicks = msg.pinwheelTicks();
        st.spinVelX = msg.spinVelX();
        st.spinVelZ = msg.spinVelZ();
        st.wallSplatTicks = msg.wallSplatTicks();
        st.wallNormalX = msg.wallNormalX();
        st.wallNormalZ = msg.wallNormalZ();
        st.airStompTicks = msg.airStompTicks();
        st.boingChain = msg.boingChain();
        st.boingCooldown = msg.boingCd();
        st.rugPullCooldown = msg.rugCd();
        st.slamCooldown = msg.slamCd();
        st.activePocketMode = PocketPhysicsMode.byOrdinal(msg.pocketModeOrdinal());

        // Only refresh bounding-box dimensions when pancake state actually flips (avoids client jitter!)
        if (wasPancaked != st.isPancaked()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                net.minecraft.world.entity.Entity e = mc.level.getEntity(msg.entityId());
                if (e != null) e.refreshDimensions();
            }
        }
    }

    public static void handleStudioSync(SyncStudioConfigS2CPacket msg) {
        ClientCartoonState.applyStudioSync(msg.studioTag());
    }

    public static void handleTunnelTraverse(TunnelTraverseS2CPacket msg) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) return;
        p.setPos(msg.x(), msg.y(), msg.z());
        p.setDeltaMovement(msg.vx(), msg.vy(), msg.vz());
        p.setYRot(msg.yaw());
        p.setXRot(msg.pitch());
        p.yRotO = msg.yaw();
        p.xRotO = msg.pitch();
        EntityCartoonState st = ClientCartoonState.getOrCreate(p.getId());
        st.activePocketMode = PocketPhysicsMode.byOrdinal(msg.pocketModeOrd());
        st.impulseScale(4.5F, 1.38F);
        ClientCartoonState.fovTarget = Math.max(ClientCartoonState.fovTarget, 12.0F);
    }

    public static void handleCameraKick(CameraKickS2CPacket msg) {
        ClientCartoonState.cameraKickIntensity = Math.max(ClientCartoonState.cameraKickIntensity, msg.intensity());
        ClientCartoonState.cameraKickTicks = Math.max(ClientCartoonState.cameraKickTicks, msg.durationTicks());
        if (Math.abs(msg.fovPunch()) > Math.abs(ClientCartoonState.fovTarget)) {
            ClientCartoonState.fovTarget = msg.fovPunch();
        }
        ClientCartoonState.flashTicks = Math.max(ClientCartoonState.flashTicks, msg.flashTicks());
    }

    public static void handleComicPop(ComicPopS2CPacket msg) {
        switch (msg.kind()) {
            case 0 -> ComicPopManager.addWord(msg.x(), msg.y(), msg.z(), msg.value(), msg.a());
            case 1 -> ComicPopManager.addRing(msg.x(), msg.y(), msg.z(), msg.a(), msg.b(), msg.c(),
                    msg.extra(), msg.value(), msg.life());
            case 2 -> ComicPopManager.addSmear(msg.x(), msg.y(), msg.z(), msg.a(), msg.b(),
                    msg.c() > 0.5F, msg.value(), msg.life());
            default -> {}
        }
    }
}
