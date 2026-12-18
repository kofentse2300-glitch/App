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
    private static long lastFrameNanos = 0L;

    private static final HastePhysicsEngine.FeedbackListener FEEDBACK = new HastePhysicsEngine.FeedbackListener() {
        @Override
        public void onPerfectLanding(int combo) {
            playSound(SoundEvents.NOTE_BLOCK_CHIME.get(), 1.0f, Math.min(2.0f, 1.1f + combo * 0.08f));
            playSound(SoundEvents.PLAYER_LEVELUP, 0.45f, 1.6f);
        }

        @Override
        public void onGoodLanding() {
            playSound(SoundEvents.NOTE_BLOCK_PLING.get(), 0.7f, 1.15f);
        }

        @Override
        public void onBadLanding() {
            playSound(SoundEvents.ANVIL_LAND, 0.28f, 0.65f);
        }

        @Override
        public void onBoostRing(boolean isLoop) {
            playSound(SoundEvents.BEACON_ACTIVATE, 0.75f, isLoop ? 1.8f : 1.45f);
            playSound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.55f, 1.35f);
        }

        @Override
        public void onSparkPickup(int count) {
            playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.42f, 1.4f + Math.min(0.6f, count * 0.1f));
        }

        @Override
        public void onDamage() {
            playSound(SoundEvents.GENERIC_EXPLODE, 0.65f, 0.75f);
        }

        @Override
        public void onShardClear(int newShard) {
            playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.25f);
        }

        @Override
        public void onAbilityTrigger(String key) {
            switch (key) {
                case "R" -> playSound(SoundEvents.ELYTRA_FLYING, 0.45f, 1.65f);
                case "G" -> playSound(SoundEvents.TRIDENT_THROW, 0.85f, 1.35f);
                case "Z" -> playSound(SoundEvents.BEACON_DEACTIVATE, 0.85f, 0.65f);
                case "C" -> playSound(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 0.8f, 1.15f);
            }
        }
    };

    private static void playSound(net.minecraft.sounds.SoundEvent event, float vol, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.playSound(event, vol, pitch);
        }
    }

    public static void handleAction(String action, String biomeName, long seed) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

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
        // Switch cleanly to third-person back camera so player sees smooth clay terrain, animations & hoverboard!
        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);

        double startY = Math.max(140.0, player.getY() + 36.0);
        STATE.resetRun(seed == 0 ? System.currentTimeMillis() : seed, biome, player.getX(), startY, player.getZ());
        player.setNoGravity(true);
        player.setYRot(0.0f); // Face +Z down the procedural shard!
        player.yRotO = 0.0f;
        player.setXRot(8.0f);
        player.xRotO = 8.0f;
        player.setPos(STATE.posX, STATE.posY, STATE.posZ);
        if (HasteNetwork.CHANNEL != null) {
            HasteNetwork.CHANNEL.sendToServer(new HastePositionSyncPacket(STATE.posX, STATE.posY, STATE.posZ, true));
        }
        playSound(SoundEvents.BEACON_POWER_SELECT, 0.85f, 1.35f);
        lastFrameNanos = System.nanoTime();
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

        // Read smooth steering input (A/D or Left/Right)
        float steer = 0.0f;
        if (mc.options.keyLeft.isDown()) steer += 1.0f;  // Facing +Z, +X is LEFT!
        if (mc.options.keyRight.isDown()) steer -= 1.0f; // Facing +Z, -X is RIGHT!

        boolean jumpDown = mc.options.keyJump.isDown();
        boolean jumpPressed = jumpDown && !prevJumpDown;
        prevJumpDown = jumpDown;
        boolean diveHeld = (!STATE.grounded && (mc.options.keyShift.isDown() || (jumpDown && STATE.velY < -1.0)))
                || mc.options.keySprint.isDown() && !STATE.grounded;

        // Step physics at steady fixed timestep for rock-solid momentum curves
        HastePhysicsEngine.step(STATE, 0.05, steer, jumpPressed, jumpDown, diveHeld, FEEDBACK);

        // Apply crisp position + zero vanilla gravity + facing down the track
        player.setNoGravity(true);
        player.fallDistance = 0.0f;
        player.setDeltaMovement(0.0, 0.0, 0.0);
        player.setOnGround(STATE.grounded);
        player.xo = player.getX();
        player.yo = player.getY();
        player.zo = player.getZ();
        player.setPos(STATE.posX, STATE.posY, STATE.posZ);

        // Subtle auto-yaw following track direction + steering turn feel
        float targetYaw = -steer * 14.0f - (float) (STATE.velX * 0.42);
        player.yRotO = player.getYRot();
        player.setYRot(player.getYRot() + (targetYaw - player.getYRot()) * 0.25f);
        float targetPitch = STATE.diving ? 26.0f : (STATE.grounded ? (float) (STATE.surfaceNormalZ * 28.0) : -8.0f);
        player.xRotO = player.getXRot();
        player.setXRot(player.getXRot() + (targetPitch - player.getXRot()) * 0.22f);

        syncCounter++;
        if (syncCounter >= 2 && HasteNetwork.CHANNEL != null) {
            syncCounter = 0;
            HasteNetwork.CHANNEL.sendToServer(new HastePositionSyncPacket(STATE.posX, STATE.posY, STATE.posZ, true));
        }
    }

    @SubscribeEvent
    public static void onFovUpdate(ComputeFovModifierEvent event) {
        if (!STATE.active) return;
        float speedFactor = (float) Math.min(0.68, Math.max(0.0, (STATE.speed - 32.0) / 175.0));
        float boostExtra = STATE.boostFlashTicks > 0 ? 0.14f * (STATE.boostFlashTicks / 18.0f) : 0.0f;
        float hourglassExtra = STATE.hourglassTicks > 0 ? -0.08f : 0.0f;
        event.setNewFovModifier(1.0f + speedFactor + boostExtra + hourglassExtra);
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (!STATE.active) return;
        float shake = STATE.cameraShake;
        float shakeX = shake > 0 ? (float) (Math.sin(STATE.animTime * 95.0) * shake * 2.2) : 0.0f;
        float shakeY = shake > 0 ? (float) (Math.cos(STATE.animTime * 112.0) * shake * 1.8) : 0.0f;
        event.setRoll(event.getRoll() + STATE.cameraRoll + shakeX * 0.8f);
        event.setPitch(event.getPitch() + shakeY * 0.5f);
    }
}
