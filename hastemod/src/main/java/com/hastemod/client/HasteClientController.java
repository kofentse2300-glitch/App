package com.hastemod.client;

import com.hastemod.HasteMod;
import com.hastemod.core.HasteBiome;
import com.hastemod.core.HasteRunState;
import com.hastemod.network.HasteNetwork;
import com.hastemod.network.HastePositionSyncPacket;
import com.hastemod.world.HastePhysicsEngine;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = HasteMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class HasteClientController {
    public static final HasteRunState STATE = new HasteRunState();
    private static CameraType prevCameraType = null;
    private static int syncCounter = 0;
    private static boolean prevJumpDown = false;

    private static final HastePhysicsEngine.FeedbackListener FEEDBACK = new HastePhysicsEngine.FeedbackListener() {
        @Override
        public void onPerfectLanding(int combo) {
            playSound(SoundEvents.NOTE_BLOCK_CHIME.get(), 0.9f, Math.min(2.0f, 1.1f + combo * 0.08f));
            playSound(SoundEvents.PLAYER_LEVELUP, 0.35f, 1.55f);
        }

        @Override
        public void onGoodLanding() {
            playSound(SoundEvents.NOTE_BLOCK_PLING.get(), 0.6f, 1.15f);
        }

        @Override
        public void onBadLanding() {
            playSound(SoundEvents.ANVIL_LAND, 0.22f, 0.7f);
        }

        @Override
        public void onBoostRing(boolean isLoop) {
            playSound(SoundEvents.BEACON_ACTIVATE, 0.65f, isLoop ? 1.75f : 1.4f);
            playSound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.45f, 1.3f);
        }

        @Override
        public void onSparkPickup(int count) {
            playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.38f, 1.4f + Math.min(0.6f, count * 0.1f));
        }

        @Override
        public void onDamage() {
            playSound(SoundEvents.GENERIC_EXPLODE, 0.5f, 0.75f);
        }

        @Override
        public void onShardClear(int newShard) {
            playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.2f);
        }

        @Override
        public void onAbilityTrigger(String key) {
            switch (key) {
                case "R" -> playSound(SoundEvents.ELYTRA_FLYING, 0.38f, 1.6f);
                case "G" -> playSound(SoundEvents.TRIDENT_THROW, 0.75f, 1.35f);
                case "Z" -> playSound(SoundEvents.BEACON_DEACTIVATE, 0.75f, 0.65f);
                case "C" -> playSound(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 0.65f, 1.15f);
            }
        }
    };

    private static void playSound(SoundEvent event, float vol, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.playSound(event, vol, pitch);
        }
    }

    public static void handleAction(String action, String biomeName, long seed) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        switch (action) {
            case "TOGGLE" -> {
                if (STATE.active) stopRun();
                else startRun(HasteBiome.fromName(biomeName), seed);
            }
            case "START_BIOME" -> startRun(HasteBiome.fromName(biomeName), seed);
            case "STOP" -> stopRun();
            case "R" -> {
                if (!STATE.active) startRun(HasteBiome.MEADOW, seed);
                HastePhysicsEngine.triggerBoard(STATE, FEEDBACK);
            }
            case "G" -> {
                if (!STATE.active) startRun(HasteBiome.MEADOW, seed);
                HastePhysicsEngine.triggerGrapple(STATE, FEEDBACK);
            }
            case "Z" -> {
                if (!STATE.active) startRun(HasteBiome.MEADOW, seed);
                HastePhysicsEngine.triggerHourglass(STATE, FEEDBACK);
            }
            case "C" -> {
                if (!STATE.active) startRun(HasteBiome.MEADOW, seed);
                HastePhysicsEngine.triggerOverdrive(STATE, FEEDBACK);
            }
        }
    }

    public static void startRun(HasteBiome biome, long seed) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        if (!STATE.active) {
            prevCameraType = mc.options.getCameraType();
        }
        // High clear sky altitude guarantees ZERO vanilla blocks blocking the camera or clipping!
        double startY = Math.max(205.0, player.getY() + 72.0);
        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);

        STATE.resetRun(seed == 0 ? System.currentTimeMillis() : seed, biome, player.getX(), startY, player.getZ());
        player.setNoGravity(true);
        player.setYRot(0.0f);
        player.yRotO = 0.0f;
        player.setXRot(12.0f);
        player.xRotO = 12.0f;
        player.xo = STATE.posX;
        player.yo = STATE.posY;
        player.zo = STATE.posZ;
        player.setPos(STATE.posX, STATE.posY, STATE.posZ);
        if (HasteNetwork.CHANNEL != null) {
            HasteNetwork.CHANNEL.sendToServer(new HastePositionSyncPacket(STATE.posX, STATE.posY, STATE.posZ, true));
        }
        playSound(SoundEvents.BEACON_POWER_SELECT, 0.75f, 1.3f);
    }

    public static void stopRun() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        STATE.active = false;
        STATE.boardActive = false;
        STATE.grappleActive = false;
        STATE.grappleAnchor = null;
        if (prevCameraType != null) {
            mc.options.setCameraType(prevCameraType);
            prevCameraType = null;
        }
        if (player != null) {
            player.setNoGravity(false);
            player.fallDistance = 0.0f;
            if (HasteNetwork.CHANNEL != null) {
                HasteNetwork.CHANNEL.sendToServer(new HastePositionSyncPacket(player.getX(), player.getY(), player.getZ(), false));
            }
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null) return;

        while (HasteKeybinds.KEY_TOGGLE.consumeClick()) {
            if (STATE.active) stopRun();
            else startRun(HasteBiome.MEADOW, System.currentTimeMillis());
        }
        while (HasteKeybinds.KEY_BOARD.consumeClick()) {
            if (STATE.active) HastePhysicsEngine.triggerBoard(STATE, FEEDBACK);
        }
        while (HasteKeybinds.KEY_GRAPPLE.consumeClick()) {
            if (STATE.active) HastePhysicsEngine.triggerGrapple(STATE, FEEDBACK);
        }
        while (HasteKeybinds.KEY_HOURGLASS.consumeClick()) {
            if (STATE.active) HastePhysicsEngine.triggerHourglass(STATE, FEEDBACK);
        }
        while (HasteKeybinds.KEY_OVERDRIVE.consumeClick()) {
            if (STATE.active) HastePhysicsEngine.triggerOverdrive(STATE, FEEDBACK);
        }

        if (!STATE.active) return;

        // Smooth A/D steering + W/S pace control!
        float steer = 0.0f;
        if (mc.options.keyLeft.isDown()) steer += 1.0f;
        if (mc.options.keyRight.isDown()) steer -= 1.0f;

        float throttle = 0.0f;
        if (mc.options.keyUp.isDown()) throttle += 1.0f;
        if (mc.options.keyDown.isDown()) throttle -= 1.0f;

        boolean jumpDown = mc.options.keyJump.isDown();
        boolean jumpPressed = jumpDown && !prevJumpDown;
        prevJumpDown = jumpDown;
        boolean diveHeld = !STATE.grounded && (mc.options.keyShift.isDown() || (jumpDown && STATE.velY < -0.5));

        HastePhysicsEngine.step(STATE, 0.05, steer, throttle, jumpPressed, jumpDown, diveHeld, FEEDBACK);

        // Save previous tick position so Minecraft interpolates camera & player smoothly between ticks!
        player.xo = player.getX();
        player.yo = player.getY();
        player.zo = player.getZ();
        player.setNoGravity(true);
        player.fallDistance = 0.0f;
        player.setDeltaMovement(0.0, 0.0, 0.0);
        player.setOnGround(STATE.grounded);
        player.setPos(STATE.posX, STATE.posY, STATE.posZ);

        // Lock camera smoothly looking forward along the sweeping clay track (+Z) with crisp turn sway!
        float targetYaw = -steer * 9.0f - (float) (STATE.velX * 0.45);
        player.yRotO = player.getYRot();
        player.setYRot(player.getYRot() + (targetYaw - player.getYRot()) * 0.22f);

        float targetPitch = STATE.diving ? 20.0f : (STATE.grounded ? 11.0f + (float) (STATE.surfaceNormalZ * 18.0) : 8.0f);
        player.xRotO = player.getXRot();
        player.setXRot(player.getXRot() + (targetPitch - player.getXRot()) * 0.18f);

        syncCounter++;
        if (syncCounter >= 2 && HasteNetwork.CHANNEL != null) {
            syncCounter = 0;
            HasteNetwork.CHANNEL.sendToServer(new HastePositionSyncPacket(STATE.posX, STATE.posY, STATE.posZ, true));
        }
    }

    @SubscribeEvent
    public static void onFovUpdate(ComputeFovModifierEvent event) {
        if (!STATE.active) return;
        // Gentle, readable FOV expansion (never fish-eye blinding!)
        float speedFactor = (float) Math.min(0.24, Math.max(0.0, (STATE.speed - 45.0) / 360.0));
        float boostExtra = STATE.boostFlashTicks > 0 ? 0.06f * (STATE.boostFlashTicks / 14.0f) : 0.0f;
        event.setNewFovModifier(1.0f + speedFactor + boostExtra);
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (!STATE.active) return;
        float shake = STATE.cameraShake;
        float shakeX = shake > 0 ? (float) (Math.sin(STATE.animTime * 80.0) * shake * 1.1) : 0.0f;
        float shakeY = shake > 0 ? (float) (Math.cos(STATE.animTime * 96.0) * shake * 0.8) : 0.0f;
        event.setRoll(event.getRoll() + STATE.cameraRoll + shakeX * 0.45f);
        event.setPitch(event.getPitch() + shakeY * 0.35f);
    }
}
