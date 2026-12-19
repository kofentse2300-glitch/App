package com.mythicfruits.client;

import com.mythicfruits.MythicFruitsMod;
import com.mythicfruits.core.FormType;
import com.mythicfruits.core.FruitRules;
import com.mythicfruits.core.FruitType;
import com.mythicfruits.network.CastAbilityPacket;
import com.mythicfruits.network.CycleFormPacket;
import com.mythicfruits.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MythicFruitsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class ClientForgeEvents {
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        ClientState.clientTick();

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null) return;

        while (KeyBindings.ABILITY_1.consumeClick()) ModNetwork.CHANNEL.sendToServer(new CastAbilityPacket(0));
        while (KeyBindings.ABILITY_2.consumeClick()) ModNetwork.CHANNEL.sendToServer(new CastAbilityPacket(1));
        while (KeyBindings.ABILITY_3.consumeClick()) ModNetwork.CHANNEL.sendToServer(new CastAbilityPacket(2));
        while (KeyBindings.ABILITY_4.consumeClick()) ModNetwork.CHANNEL.sendToServer(new CastAbilityPacket(3));
        while (KeyBindings.ABILITY_5.consumeClick()) ModNetwork.CHANNEL.sendToServer(new CastAbilityPacket(4));
        while (KeyBindings.FORM_NEXT.consumeClick()) ModNetwork.CHANNEL.sendToServer(new CycleFormPacket(1));
        while (KeyBindings.FORM_PREV.consumeClick()) ModNetwork.CHANNEL.sendToServer(new CycleFormPacket(-1));
        while (KeyBindings.AURA_TOGGLE.consumeClick()) ModNetwork.CHANNEL.sendToServer(new CycleFormPacket(0));

        // Update animated locomotion stance via PlayerAnimator 1.0.1+
        FruitType fruit = ClientState.getFruit();
        if (fruit == FruitType.NONE) {
            MythicPlayerAnimator.updateLocomotion(player, null);
        } else {
            FormType form = FruitRules.getFormByIndex(fruit, ClientState.getFormIndex());
            if (form != null) {
                boolean moving = player.getDeltaMovement().horizontalDistanceSqr() > 0.004 || player.isSprinting();
                boolean flying = player.getAbilities().flying;
                String anim = (flying || moving) ? form.getMoveAnim() : (form.getIndex() > 0 ? form.getIdleAnim() : null);
                MythicPlayerAnimator.updateLocomotion(player, anim);
            }
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        float shake = ClientState.getShakeIntensity();
        if (shake > 0.02f) {
            long t = System.currentTimeMillis();
            event.setPitch(event.getPitch() + (float) Math.sin(t * 0.08) * shake * 1.9f);
            event.setYaw(event.getYaw() + (float) Math.cos(t * 0.07) * shake * 1.6f);
        }
    }
}
