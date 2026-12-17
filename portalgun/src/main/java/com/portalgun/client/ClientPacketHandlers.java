package com.portalgun.client;

import com.portalgun.core.PortalColor;
import com.portalgun.core.PortalManager;
import com.portalgun.core.PortalPhysics;
import com.portalgun.network.S2CPortalFizzlePacket;
import com.portalgun.network.S2CPortalGunAnimPacket;
import com.portalgun.network.S2CPortalTeleportPacket;
import com.portalgun.network.S2CSyncPortalsPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import org.joml.Vector3f;

public final class ClientPacketHandlers {
    private ClientPacketHandlers() {}

    public static void handleSyncPortals(S2CSyncPortalsPacket msg) {
        PortalManager.setClientPortals(msg.portals());
    }

    public static void handleGunAnim(S2CPortalGunAnimPacket msg) {
        ClientPortalState.triggerGunAnim(msg.animId());
    }

    public static void handleTeleport(S2CPortalTeleportPacket msg) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        // If client already predicted this exact portal crossing and agrees closely,
        // skip snapping so walking through feels 100% buttery seamless!
        if (ClientPortalState.wasRecentlyPredicted(msg.exitPortalId())) {
            double dx = player.getX() - msg.x();
            double dy = player.getY() - msg.y();
            double dz = player.getZ() - msg.z();
            if ((dx * dx + dy * dy + dz * dz) < 0.85 * 0.85) {
                return;
            }
        }

        applyLocalPlayerTeleport(player, msg.exitPortalId(),
            msg.x(), msg.y(), msg.z(), msg.yaw(), msg.pitch(),
            msg.vx(), msg.vy(), msg.vz());
    }

    public static void applyLocalPlayerTeleport(LocalPlayer player, java.util.UUID exitPortalId,
                                                double x, double y, double z,
                                                float yaw, float pitch,
                                                double vx, double vy, double vz) {
        PortalPhysics.recordClientExit(exitPortalId, player.level().getGameTime());
        player.setPosRaw(x, y, z);
        player.xo = x;
        player.yo = y;
        player.zo = z;
        player.xOld = x;
        player.yOld = y;
        player.zOld = z;
        player.setYRot(yaw);
        player.setXRot(pitch);
        player.yRotO = yaw;
        player.xRotO = pitch;
        player.yHeadRot = yaw;
        player.yHeadRotO = yaw;
        player.yBob = pitch;
        player.xBob = yaw;
        player.yBobO = pitch;
        player.xBobO = yaw;
        player.setBoundingBox(player.getDimensions(player.getPose()).makeBoundingBox(x, y, z));
        player.setDeltaMovement(vx, vy, vz);
        if (vy >= -0.25) {
            player.fallDistance = 0.0f;
        }
        // Keep zero vanilla portal swirl/wobble
        player.spinningEffectIntensity = 0.0f;
        player.oSpinningEffectIntensity = 0.0f;
        ClientInputHandler.syncPreviousCenter(x, y + player.getBbHeight() * 0.5, z);
    }

    public static void handleFizzle(S2CPortalFizzlePacket msg) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        PortalColor c = msg.color();
        DustParticleOptions main = new DustParticleOptions(new Vector3f(c.r, c.g, c.b), msg.collapse() ? 1.3f : 0.9f);
        DustParticleOptions hot = new DustParticleOptions(new Vector3f(c.hotR, c.hotG, c.hotB), 0.75f);
        RandomSource rng = level.random;
        int count = msg.collapse() ? 26 : 16;
        for (int i = 0; i < count; i++) {
            double spread = msg.collapse() ? 0.55 : 0.25;
            double ox = (rng.nextDouble() - 0.5) * spread;
            double oy = (rng.nextDouble() - 0.5) * (msg.collapse() ? 1.2 : 0.25);
            double oz = (rng.nextDouble() - 0.5) * spread;
            double vx = msg.nx() * (0.06 + rng.nextDouble() * 0.14) + (rng.nextDouble() - 0.5) * 0.14;
            double vy = msg.ny() * (0.06 + rng.nextDouble() * 0.14) + (rng.nextDouble() - 0.5) * 0.14;
            double vz = msg.nz() * (0.06 + rng.nextDouble() * 0.14) + (rng.nextDouble() - 0.5) * 0.14;
            level.addParticle(i % 3 == 0 ? hot : main,
                msg.x() + ox + msg.nx() * 0.06,
                msg.y() + oy + msg.ny() * 0.06,
                msg.z() + oz + msg.nz() * 0.06,
                vx, vy, vz);
        }
    }
}
