package com.manhuntmod.client;

import com.manhuntmod.ManhuntMod;
import com.manhuntmod.item.MachineGunItem;
import com.manhuntmod.item.RiotShieldItem;
import com.manhuntmod.network.GunFirePacket;
import com.manhuntmod.network.GunReloadPacket;
import com.manhuntmod.network.ModNetwork;
import com.manhuntmod.network.ShieldBashPacket;
import com.manhuntmod.network.ShieldTogglePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ManhuntMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class ClientForgeEvents {
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        ClientManhuntState.tickClient();

        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        if (p == null || mc.screen != null) return;

        ItemStack main = p.getMainHandItem();
        ItemStack off = p.getOffhandItem();

        // Full-auto high-RPM hold right-click firing (every tick = 20 rounds/sec!)
        if (mc.options.keyUse.isDown() && !p.isUsingItem()) {
            boolean gunMain = main.getItem() instanceof MachineGunItem;
            boolean gunOff = !gunMain && off.getItem() instanceof MachineGunItem;
            if (gunMain || gunOff) {
                ModNetwork.CHANNEL.sendToServer(new GunFirePacket(gunMain));
            }
        }

        while (ClientModEvents.KEY_RELOAD.consumeClick()) {
            if (main.getItem() instanceof MachineGunItem) {
                ModNetwork.CHANNEL.sendToServer(new GunReloadPacket(true));
            } else if (off.getItem() instanceof MachineGunItem) {
                ModNetwork.CHANNEL.sendToServer(new GunReloadPacket(false));
            }
        }

        while (ClientModEvents.KEY_SHIELD_TOGGLE.consumeClick()) {
            if (off.getItem() instanceof RiotShieldItem || main.getItem() instanceof RiotShieldItem) {
                ModNetwork.CHANNEL.sendToServer(new ShieldTogglePacket());
            }
        }

        while (ClientModEvents.KEY_SHIELD_KNOCKBACK.consumeClick()) {
            if (off.getItem() instanceof RiotShieldItem) {
                ModNetwork.CHANNEL.sendToServer(new ShieldBashPacket(false));
            } else if (main.getItem() instanceof RiotShieldItem) {
                ModNetwork.CHANNEL.sendToServer(new ShieldBashPacket(true));
            }
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles e) {
        if (ClientManhuntState.screenShake > 0.01F) {
            float s = ClientManhuntState.screenShake;
            double t = System.nanoTime() * 0.00000004;
            e.setPitch((float) (e.getPitch() - s * 0.85F + Math.sin(t * 2.1) * s * 0.4F));
            e.setYaw((float) (e.getYaw() + Math.cos(t * 1.7) * s * 0.5F));
        }
    }
}
