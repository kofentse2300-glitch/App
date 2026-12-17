package com.portalgun.client;

import com.portalgun.PortalGunMod;
import com.portalgun.core.PortalColor;
import com.portalgun.core.PortalData;
import com.portalgun.core.PortalManager;
import com.portalgun.core.PortalMath;
import com.portalgun.core.PortalPhysics;
import com.portalgun.item.PortalGunItem;
import com.portalgun.network.C2SFirePortalPacket;
import com.portalgun.network.C2SPortalCrossPacket;
import com.portalgun.network.C2SReloadPortalsPacket;
import com.portalgun.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderBlockScreenEffectEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3d;
import org.joml.Vector3f;

import java.util.List;

/**
 * Handles Z (orange portal) and R (reload) keybinds, instant 0-latency local-player
 * portal crossing prediction, subtle ambient rim sparks, and suppression of the
 * dark "inside block" screen overlay while passing through a linked portal doorway.
 */
@Mod.EventBusSubscriber(modid = PortalGunMod.MOD_ID, value = Dist.CLIENT)
public final class ClientInputHandler {
    private static Vec3 prevPlayerCenter = null;

    private ClientInputHandler() {}

    public static void syncPreviousCenter(double x, double y, double z) {
        prevPlayerCenter = new Vec3(x, y, z);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null) {
            prevPlayerCenter = null;
            return;
        }

        // Poll Z (fire orange portal) and R (reload / clear both portals) while holding gun
        if (mc.screen == null && PortalGunItem.isHolding(player)) {
            while (ClientSetup.KEY_FIRE_ORANGE.consumeClick()) {
                ModNetwork.CHANNEL.sendToServer(new C2SFirePortalPacket(PortalColor.ORANGE));
            }
            while (ClientSetup.KEY_RELOAD.consumeClick()) {
                ModNetwork.CHANNEL.sendToServer(new C2SReloadPortalsPacket());
            }
        } else {
            // Drain queued clicks so switching to the gun never fires a stale key press
            while (ClientSetup.KEY_FIRE_ORANGE.consumeClick()) {}
            while (ClientSetup.KEY_RELOAD.consumeClick()) {}
        }

        if (!PortalManager.hasAnyPortals(level)) {
            prevPlayerCenter = null;
            return;
        }

        List<PortalData> portals = PortalManager.getPortals(level);

        // Instant zero-latency client-side crossing prediction for LocalPlayer
        Vec3 currCenter = new Vec3(player.getX(), player.getY() + player.getBbHeight() * 0.5, player.getZ());
        if (prevPlayerCenter != null && !player.isSpectator() && !player.isPassenger() && player.isAlive()) {
            for (PortalData portal : portals) {
                if (PortalPhysics.isOnCooldown(player, portal.getId())) continue;
                PortalData partner = PortalManager.findPartner(level, portal);
                if (partner == null) continue;
                if (currCenter.distanceToSqr(portal.getCenter()) > 9.0) continue;

                double trigger = PortalPhysics.getTriggerDistance(player, portal);
                double t = PortalMath.segmentCrossesPortal(
                    portal.getFrame(),
                    new Vector3d(prevPlayerCenter.x, prevPlayerCenter.y, prevPlayerCenter.z),
                    new Vector3d(currCenter.x, currCenter.y, currCenter.z),
                    trigger,
                    portal.getFace() == Direction.UP ? 0.02 : 0.14
                );
                if (t >= 0.0) {
                    Vec3 hitCenter = prevPlayerCenter.lerp(currCenter, t);
                    Vec3 vel = player.getDeltaMovement();
                    PortalPhysics.ExitPose pose = PortalPhysics.computeExitPose(player, portal, partner, hitCenter, vel);
                    ClientPortalState.recordPredictedTeleport(partner.getId());
                    ClientPacketHandlers.applyLocalPlayerTeleport(
                        player, partner.getId(),
                        pose.feetX(), pose.feetY(), pose.feetZ(),
                        pose.yaw(), pose.pitch(),
                        pose.velocity().x, pose.velocity().y, pose.velocity().z
                    );
                    ModNetwork.CHANNEL.sendToServer(new C2SPortalCrossPacket(portal.getId(), vel.x, vel.y, vel.z));
                    return;
                }
            }
        }
        prevPlayerCenter = currCenter;

        // Subtle sparse ambient plasma sparks orbiting the outer rim only (keeps view crystal clear!)
        RandomSource rng = level.random;
        if ((level.getGameTime() & 1L) == 0L) {
            for (PortalData portal : portals) {
                if (portal.getCenter().distanceToSqr(player.position()) > 40.0 * 40.0) continue;
                PortalMath.Frame f = portal.getFrame();
                PortalColor c = portal.getColor();
                double ang = rng.nextDouble() * Math.PI * 2.0;
                double cu = Math.cos(ang) * f.halfWidth() * 0.96;
                double cv = Math.sin(ang) * f.halfHeight() * 0.98;
                double px = f.center().x + f.right().x * cu + f.up().x * cv + f.normal().x * 0.06;
                double py = f.center().y + f.right().y * cu + f.up().y * cv + f.normal().y * 0.06;
                double pz = f.center().z + f.right().z * cu + f.up().z * cv + f.normal().z * 0.06;
                level.addParticle(
                    new DustParticleOptions(new Vector3f(c.r, c.g, c.b), 0.55f),
                    px, py, pz,
                    f.normal().x * 0.015, f.normal().y * 0.015 + 0.008, f.normal().z * 0.015
                );
            }
        }
    }

    /** Suppresses the dark suffocation block texture when walking through a linked portal wall. */
    @SubscribeEvent
    public static void onRenderBlockOverlay(RenderBlockScreenEffectEvent event) {
        if (event.getOverlayType() == RenderBlockScreenEffectEvent.OverlayType.BLOCK
            && event.getPlayer() != null
            && PortalPhysics.isInsidePortalDoorway(event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        PortalManager.setClientPortals(List.of());
        ClientPortalState.reset();
        PortalPhysics.clearAllState();
        PortalCameraRenderer.destroyAll();
        prevPlayerCenter = null;
    }
}
