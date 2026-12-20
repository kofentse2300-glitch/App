package com.jujutsukaisen.client.input;

import com.jujutsukaisen.network.ModNetwork;
import com.jujutsukaisen.network.packet.AbilityInputC2SPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class ClientInputHandler {
    private static int rightClickThrottle = 0;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (rightClickThrottle > 0) {
            rightClickThrottle--;
        }

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null) {
            return;
        }

        byte forward = (byte) ((mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0));
        byte strafe = (byte) ((mc.options.keyLeft.isDown() ? 1 : 0) - (mc.options.keyRight.isDown() ? 1 : 0));

        while (ModKeyMappings.ABILITY_R.consumeClick()) {
            ModNetwork.sendToServer(new AbilityInputC2SPacket(AbilityInputC2SPacket.Action.ABILITY_R, forward, strafe));
        }
        while (ModKeyMappings.ABILITY_Z.consumeClick()) {
            ModNetwork.sendToServer(new AbilityInputC2SPacket(AbilityInputC2SPacket.Action.ABILITY_Z, forward, strafe));
        }
        while (ModKeyMappings.ABILITY_G.consumeClick()) {
            ModNetwork.sendToServer(new AbilityInputC2SPacket(AbilityInputC2SPacket.Action.ABILITY_G, forward, strafe));
        }
        while (ModKeyMappings.ABILITY_X.consumeClick()) {
            ModNetwork.sendToServer(new AbilityInputC2SPacket(AbilityInputC2SPacket.Action.ABILITY_X, forward, strafe));
        }
        while (ModKeyMappings.STATE_O.consumeClick()) {
            ModNetwork.sendToServer(new AbilityInputC2SPacket(AbilityInputC2SPacket.Action.STATE_O, forward, strafe));
        }
        while (ModKeyMappings.DOMAIN_C.consumeClick()) {
            ModNetwork.sendToServer(new AbilityInputC2SPacket(AbilityInputC2SPacket.Action.DOMAIN_C, forward, strafe));
        }
    }

    @SubscribeEvent
    public static void onRightClickEmpty(PlayerInteractEvent.RightClickEmpty event) {
        if (!event.getLevel().isClientSide || rightClickThrottle > 0) {
            return;
        }
        if (!event.getEntity().getMainHandItem().isEmpty()) {
            return;
        }
        triggerComboInput();
    }

    private static void triggerComboInput() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) {
            return;
        }
        byte forward = (byte) ((mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0));
        byte strafe = (byte) ((mc.options.keyLeft.isDown() ? 1 : 0) - (mc.options.keyRight.isDown() ? 1 : 0));
        boolean sneakDash = mc.player.isShiftKeyDown() && (forward != 0 || strafe != 0);
        rightClickThrottle = sneakDash ? 8 : 5;
        AbilityInputC2SPacket.Action action = sneakDash
                ? AbilityInputC2SPacket.Action.DASH
                : AbilityInputC2SPacket.Action.COMBO_RIGHT_CLICK;
        ModNetwork.sendToServer(new AbilityInputC2SPacket(action, forward, strafe));
    }

    private ClientInputHandler() {}
}
