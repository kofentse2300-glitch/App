package com.toonphysics.client;

import com.toonphysics.core.EntityCartoonState;
import com.toonphysics.core.PocketPhysicsMode;
import com.toonphysics.network.CameraKickS2CPacket;
import com.toonphysics.network.SyncCartoonStateS2CPacket;
import com.toonphysics.network.SyncStudioConfigS2CPacket;
import com.toonphysics.network.TunnelTraverseS2CPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class ClientPacketHandlers {
    private ClientPacketHandlers() {}

    public static void handleStateSync(SyncCartoonStateS2CPacket msg) {
        EntityCartoonState st = ClientCartoonState.getOrCreate(msg.entityId());
        st.scaleY = msg.scaleY();
        st.scaleYVel = msg.scaleYVel();
        st.coyoteTicksLeft = msg.coyoteTicks();
        st.coyoteGulpTicks = msg.coyoteGulpTicks();
        st.squashedTicks = msg.squashedTicks();
        st.selfSquashTicks = msg.selfSquashTicks();
        st.wheelSpinTicks = msg.wheelSpinTicks();
        st.malletPopTicks = msg.malletPopTicks();
        st.malletSlamTicks = msg.malletSlamTicks();
        st.rugPullTicks = msg.rugPullTicks();
        st.activePocketMode = PocketPhysicsMode.byOrdinal(msg.pocketModeOrdinal());
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            net.minecraft.world.entity.Entity e = mc.level.getEntity(msg.entityId());
            if (e != null) e.refreshDimensions();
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
        st.impulseScale(2.8F, 1.18F);
    }

    public static void handleCameraKick(CameraKickS2CPacket msg) {
        ClientCartoonState.cameraKickIntensity = Math.max(ClientCartoonState.cameraKickIntensity, msg.intensity());
        ClientCartoonState.cameraKickTicks = Math.max(ClientCartoonState.cameraKickTicks, msg.durationTicks());
    }
}
