package com.abyssalvoyage.client;

import com.abyssalvoyage.AbyssalVoyageMod;
import com.abyssalvoyage.entity.CustomShipEntity;
import com.abyssalvoyage.item.ShipwrightWrenchItem;
import com.abyssalvoyage.network.ModNetwork;
import com.abyssalvoyage.network.ShipInteractPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Ships are not pickable entities (their box is huge and mostly empty), so the use key is raycast
 * against the hull blocks here. Right-clicking the steering wheel takes the helm, or packs the ship when
 * the wrench is held.
 */
@Mod.EventBusSubscriber(modid = AbyssalVoyageMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ShipInteractionClient {
    private static final double REACH = 5.0;

    private ShipInteractionClient() {}

    private record Hit(CustomShipEntity ship, int cell, double dist) {}

    private static Hit raycast(Minecraft mc, LocalPlayer p) {
        Vec3 eye = p.getEyePosition();
        Vec3 end = eye.add(p.getViewVector(1.0f).scale(REACH));
        Hit best = null;
        double[] d = new double[1];
        for (CustomShipEntity s : mc.level.getEntitiesOfClass(CustomShipEntity.class, p.getBoundingBox().inflate(REACH + 2))) {
            int c = s.rayCell(eye, end, d);
            if (c >= 0 && (best == null || d[0] < best.dist)) best = new Hit(s, c, d[0]);
        }
        return best;
    }

    @SubscribeEvent
    public static void onUse(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem()) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.screen != null) return;
        Hit hit = raycast(mc, p);
        if (hit == null) return;
        if (mc.hitResult != null && mc.hitResult.getType() != HitResult.Type.MISS
                && mc.hitResult.getLocation().distanceTo(p.getEyePosition()) + 0.02 < hit.dist) return;
        boolean wheel = hit.cell == hit.ship.getBlueprint().helmIndex();
        boolean wrench = p.getMainHandItem().getItem() instanceof ShipwrightWrenchItem
                || p.getOffhandItem().getItem() instanceof ShipwrightWrenchItem;
        if (wheel) {
            ModNetwork.sendToServer(new ShipInteractPacket(hit.ship.getId(), hit.cell));
            event.setCanceled(true);
            event.setSwingHand(true);
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.screen != null || mc.level.getGameTime() % 5 != 0) return;
        Hit hit = raycast(mc, p);
        if (hit != null && hit.cell == hit.ship.getBlueprint().helmIndex()) {
            boolean wrench = p.getMainHandItem().getItem() instanceof ShipwrightWrenchItem;
            mc.gui.setOverlayMessage(Component.literal(wrench ? "§eRight-click: pack ship into inventory" : "§bRight-click: take the helm"), false);
        }
    }
}
