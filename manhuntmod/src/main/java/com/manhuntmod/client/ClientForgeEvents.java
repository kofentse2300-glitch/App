package com.manhuntmod.client;

import com.manhuntmod.ManhuntMod;
import com.manhuntmod.item.MachineGunItem;
import com.manhuntmod.item.RiotShieldItem;
import com.manhuntmod.network.GunFirePacket;
import com.manhuntmod.network.GunReloadPacket;
import com.manhuntmod.network.ModNetwork;
import com.manhuntmod.network.ShieldBashPacket;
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
    private static int fireHoldTick = 0;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        ClientManhuntState.tickClient();

        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        if (p == null || mc.screen != null) return;

        ItemStack main = p.getMainHandItem();
        ItemStack off = p.getOffhandItem();

        // Full-auto hold right-click firing for Machine Gun
        if (mc.options.keyUse.isDown() && !p.isUsingItem()) {
            boolean gunMain = main.getItem() instanceof MachineGunItem;
            boolean gunOff = !gunMain && off.getItem() instanceof MachineGunItem;
            if (gunMain || gunOff) {
                if (fireHoldTick % 2 == 0) {
                    ModNetwork.CHANNEL.sendToServer(new GunFirePacket(gunMain));
                }
                fireHoldTick++;
            } else {
                fireHoldTick = 0;
            }
        } else {
            fireHoldTick = 0;
        }

        // Smart [R] key: Riot Shield 10-block knockback OR Machine Gun animated reload
        while (ClientModEvents.KEY_TACTICAL_R.consumeClick()) {
            boolean gunMain = main.getItem() instanceof MachineGunItem;
            boolean gunOff = off.getItem() instanceof MachineGunItem;
            boolean shieldMain = main.getItem() instanceof RiotShieldItem;
            boolean shieldOff = off.getItem() instanceof RiotShieldItem;

            if (shieldMain) {
                ModNetwork.CHANNEL.sendToServer(new ShieldBashPacket(true));
            } else if (gunMain && shieldOff) {
                if (p.isShiftKeyDown() || MachineGunItem.getAmmo(main) >= MachineGunItem.MAX_AMMO) {
                    ModNetwork.CHANNEL.sendToServer(new ShieldBashPacket(false));
                } else {
                    ModNetwork.CHANNEL.sendToServer(new GunReloadPacket(true));
                }
            } else if (shieldOff) {
                ModNetwork.CHANNEL.sendToServer(new ShieldBashPacket(false));
            } else if (gunMain) {
                ModNetwork.CHANNEL.sendToServer(new GunReloadPacket(true));
            } else if (gunOff) {
                ModNetwork.CHANNEL.sendToServer(new GunReloadPacket(false));
            }
        }

        while (ClientModEvents.KEY_RELOAD_ALT.consumeClick()) {
            if (main.getItem() instanceof MachineGunItem) {
                ModNetwork.CHANNEL.sendToServer(new GunReloadPacket(true));
            } else if (off.getItem() instanceof MachineGunItem) {
                ModNetwork.CHANNEL.sendToServer(new GunReloadPacket(false));
            }
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles e) {
        if (ClientManhuntState.screenShake > 0.01F) {
            float s = ClientManhuntState.screenShake;
            double t = System.nanoTime() * 0.00000004;
            e.setPitch((float) (e.getPitch() - s * 1.15F + Math.sin(t * 2.1) * s * 0.5F));
            e.setYaw((float) (e.getYaw() + Math.cos(t * 1.7) * s * 0.65F));
        }
    }
}
