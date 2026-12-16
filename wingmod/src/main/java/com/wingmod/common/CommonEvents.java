package com.wingmod.common;

import com.wingmod.ModItems;
import com.wingmod.WingMod;
import com.wingmod.network.ModNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid = WingMod.MODID)
public class CommonEvents {

    private static boolean hasGlider(ServerPlayer sp) {
        for (ItemStack s : sp.getInventory().items) {
            if (s.is(ModItems.GLIDER.get())) return true;
        }
        for (ItemStack s : sp.getInventory().offhand) {
            if (s.is(ModItems.GLIDER.get())) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer sp)) return;
        ServerState.Data d = ServerState.get(sp);
        if (d.protect > 0) d.protect--;
        if (d.deployed && sp.tickCount % 10 == 0) {
            if (!hasGlider(sp) || sp.isSpectator() || sp.isUnderWater()) {
                ServerState.setDeployed(sp, false);
            }
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && ServerState.get(sp).protect > 0) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking e) {
        if (e.getTarget() instanceof ServerPlayer target && e.getEntity() instanceof ServerPlayer viewer) {
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer), ServerState.packetFor(target));
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        ServerState.remove(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        ServerState.remove(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            ServerState.setDeployed(sp, false);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent e) {
        ServerState.clear();
    }
}
