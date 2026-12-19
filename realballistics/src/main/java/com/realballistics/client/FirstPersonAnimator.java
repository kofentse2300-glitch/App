package com.realballistics.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.realballistics.client.shader.RBShaderLoader;
import com.realballistics.item.GunItem;
import com.realballistics.item.GunType;
import com.realballistics.network.FireGunPacket;
import com.realballistics.network.NetworkHandler;
import com.realballistics.network.ReloadGunPacket;
import com.realballistics.network.ToggleAdsPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Handles realistic first-person player body/head movement, idle breathing, walk/sprint bob,
 * strafe banking, turning inertia lag, smooth ADS, recoil kick & recovery, and multi-stage reload animations.
 */
public final class FirstPersonAnimator {
    public static boolean isAds = false;
    private static float adsBlend = 0.0f;

    // Input & firing state
    private static boolean fireHeld = false;
    private static int localFireCooldown = 0;

    // Reload timeline
    private static boolean reloading = false;
    private static int reloadTimer = 0;
    private static int reloadDuration = 40;

    // Spring-based recoil & inertia
    private static float recoilKick = 0.0f;
    private static float recoilPitch = 0.0f;
    private static float recoilYaw = 0.0f;
    private static float camRecoilPitch = 0.0f;
    private static float camRecoilYaw = 0.0f;
    private static float muzzleFlash = 0.0f;
    private static float pumpCycle = 0.0f;

    // Head/body movement state
    private static float walkPhase = 0.0f;
    private static float breathPhase = 0.0f;
    private static float prevYaw = 0.0f;
    private static float prevPitch = 0.0f;
    private static float swayYaw = 0.0f;
    private static float swayPitch = 0.0f;
    private static float strafeRoll = 0.0f;
    private static float landDip = 0.0f;
    private static boolean wasOnGround = true;

    private FirstPersonAnimator() {}

    public static float getAdsBlend() {
        return adsBlend;
    }

    public static boolean isReloading() {
        return reloading;
    }

    public static float getReloadProgress() {
        return reloading ? Mth.clamp((float) reloadTimer / Math.max(1, reloadDuration), 0.0f, 1.0f) : 0.0f;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;

        // Open shader settings screen
        while (KeyBindings.SHADER_MENU.consumeClick()) {
            mc.setScreen(new com.realballistics.client.shader.ShaderSettingsScreen());
        }

        ItemStack mainHand = player.getMainHandItem();
        boolean holdingGun = mainHand.getItem() instanceof GunItem;

        // Smooth breathing & walk cadence (even without gun for embodied head feel!)
        breathPhase += 0.065f;
        float horizSpeed = (float) Math.hypot(player.getDeltaMovement().x, player.getDeltaMovement().z);
        boolean moving = horizSpeed > 0.015f && player.onGround();
        if (moving) {
            walkPhase += player.isSprinting() ? 0.56f : 0.36f;
        } else {
            walkPhase *= 0.94f;
        }

        // Landing impact dip
        if (!wasOnGround && player.onGround()) {
            landDip = Math.min(1.0f, (float) Math.abs(player.getDeltaMovement().y) * 2.2f + 0.32f);
        }
        wasOnGround = player.onGround();
        landDip *= 0.72f;

        // Strafe roll leaning (A/D body tilt)
        float strafeTarget = 0.0f;
        if (player.input != null) {
            strafeTarget = -player.input.leftImpulse * (player.isSprinting() ? 2.4f : 1.5f);
        }
        strafeRoll = Mth.lerp(0.18f, strafeRoll, strafeTarget);

        // Turning inertia lag
        float dYaw = Mth.wrapDegrees(player.getYRot() - prevYaw);
        float dPitch = player.getXRot() - prevPitch;
        prevYaw = player.getYRot();
        prevPitch = player.getXRot();
        swayYaw = Mth.clamp(swayYaw * 0.72f + dYaw * 0.14f, -4.5f, 4.5f);
        swayPitch = Mth.clamp(swayPitch * 0.72f + dPitch * 0.14f, -3.5f, 3.5f);

        // Decay recoil & FX
        recoilKick *= 0.62f;
        recoilPitch *= 0.65f;
        recoilYaw *= 0.62f;
        camRecoilPitch *= 0.58f;
        camRecoilYaw *= 0.55f;
        muzzleFlash = Math.max(0.0f, muzzleFlash - 0.55f);
        if (pumpCycle > 0.0f) pumpCycle = Math.max(0.0f, pumpCycle - 0.11f);
        if (localFireCooldown > 0) localFireCooldown--;

        if (!holdingGun) {
            isAds = false;
            adsBlend = Mth.lerp(0.25f, adsBlend, 0.0f);
            reloading = false;
            fireHeld = false;
            return;
        }

        GunItem gun = (GunItem) mainHand.getItem();
        GunType type = gun.getGunType();

        // Fire mode toggle (G)
        while (KeyBindings.FIRE_MODE.consumeClick()) {
            NetworkHandler.CHANNEL.sendToServer(new ToggleAdsPacket(true));
        }

        // Reload key (R)
        while (KeyBindings.RELOAD.consumeClick()) {
            startReloadClient(player, mainHand, gun);
        }

        // Advance reload animation
        if (reloading) {
            reloadTimer++;
            if (reloadTimer >= reloadDuration) {
                reloading = false;
                NetworkHandler.CHANNEL.sendToServer(new ReloadGunPacket(true));
            }
        }

        // Track ADS (Right Click held) & Fire (Left Click held) cleanly without interrupting GUIs
        if (mc.screen == null) {
            isAds = mc.options.keyUse.isDown() && !reloading;
            fireHeld = mc.options.keyAttack.isDown();
        } else {
            isAds = false;
            fireHeld = false;
        }
        adsBlend = Mth.lerp(0.26f, adsBlend, isAds ? 1.0f : 0.0f);

        // Continuous auto-fire when holding LMB on automatic weapon
        if (fireHeld && !reloading && localFireCooldown <= 0 && gun.isAutoMode(mainHand)) {
            attemptFireClient(player, mainHand, gun, type);
        }

        // Smooth camera recoil recovery on player pitch/yaw
        if (Math.abs(camRecoilPitch) > 0.01f || Math.abs(camRecoilYaw) > 0.01f) {
            player.setXRot(Mth.clamp(player.getXRot() - camRecoilPitch * 0.35f, -90.0f, 90.0f));
            player.setYRot(player.getYRot() + camRecoilYaw * 0.25f);
        }
    }

    @SubscribeEvent
    public static void onMouseInput(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null) return;
        ItemStack mainHand = player.getMainHandItem();
        if (!(mainHand.getItem() instanceof GunItem gun)) return;

        if (event.isAttack()) {
            event.setCanceled(true);
            event.setSwingHand(false);
            attemptFireClient(player, mainHand, gun, gun.getGunType());
        } else if (event.isUseItem()) {
            // Right click zooms ADS instead of placing/interacting awkwardly while aiming
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    private static void attemptFireClient(LocalPlayer player, ItemStack stack, GunItem gun, GunType type) {
        if (reloading || localFireCooldown > 0) return;
        int ammo = gun.getAmmo(stack);
        if (ammo <= 0) {
            startReloadClient(player, stack, gun);
            return;
        }

        localFireCooldown = type.fireIntervalTicks;
        NetworkHandler.CHANNEL.sendToServer(new FireGunPacket(isAds));

        // Tactile recoil & muzzle flash burst
        float adsMult = isAds ? 0.55f : 1.0f;
        recoilKick = Math.min(1.5f, recoilKick + 0.95f * adsMult);
        recoilPitch = Math.min(1.6f, recoilPitch + (type.recoilPitch * 0.28f) * adsMult);
        recoilYaw = (player.getRandom().nextFloat() - 0.5f) * type.recoilYaw * 0.4f;
        camRecoilPitch = type.recoilPitch * 0.65f * adsMult;
        camRecoilYaw = (player.getRandom().nextFloat() - 0.5f) * type.recoilYaw * adsMult;
        muzzleFlash = 1.0f;
        RBShaderLoader.triggerMuzzleFlash(type == GunType.M870 ? 0.95f : 0.55f);

        if (type == GunType.M870) {
            pumpCycle = 1.0f;
        }
    }

    private static void startReloadClient(LocalPlayer player, ItemStack stack, GunItem gun) {
        if (reloading) return;
        if (gun.getAmmo(stack) >= gun.getGunType().magSize) return;
        if (!gun.hasReserveAmmo(player)) return;
        reloading = true;
        reloadTimer = 0;
        reloadDuration = gun.getGunType().reloadTicks;
        isAds = false;
        NetworkHandler.CHANNEL.sendToServer(new ReloadGunPacket(false));
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            // Hide off-hand clutter cleanly when aiming/holding a gun
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.player.getMainHandItem().getItem() instanceof GunItem) {
                event.setCanceled(true);
            }
            return;
        }

        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof GunItem gun)) return;

        event.setCanceled(true);
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        PoseStack pose = event.getPoseStack();
        float pt = event.getPartialTick();
        GunType type = gun.getGunType();

        // Update animated moving gun sub-parts
        float prog = getReloadProgress();
        float magDrop = 0.0f;
        float magTilt = 0.0f;
        float bolt = recoilKick * 0.85f;
        float pump = 0.0f;

        if (reloading) {
            if (prog < 0.28f) {
                magDrop = prog / 0.28f;
                magTilt = magDrop * 22.0f;
            } else if (prog < 0.52f) {
                magDrop = 1.0f;
                magTilt = 22.0f;
            } else if (prog < 0.78f) {
                magDrop = 1.0f - (prog - 0.52f) / 0.26f;
                magTilt = magDrop * 22.0f;
            } else {
                // Bolt rack / slide slap at end of reload
                float r = (prog - 0.78f) / 0.22f;
                bolt = Mth.sin(r * (float) Math.PI);
            }
        } else if (pumpCycle > 0.0f) {
            pump = Mth.sin(pumpCycle * (float) Math.PI);
        }

        GunModelRenderer.animBoltSlide = bolt;
        GunModelRenderer.animPumpOffset = pump;
        GunModelRenderer.animMagDrop = magDrop;
        GunModelRenderer.animMagTilt = magTilt;
        GunModelRenderer.animMuzzleFlash = muzzleFlash;

        pose.pushPose();

        // Base hipfire vs ADS centered sight position
        float hipX = type == GunType.M9A3 ? 0.26f : 0.29f;
        float hipY = type == GunType.M9A3 ? -0.20f : -0.24f;
        float hipZ = type == GunType.M9A3 ? -0.44f : -0.48f;

        float adsX = 0.0f;
        float adsY = switch (type) {
            case M4A1 -> -0.145f; // aligns glowing red-dot optic right on crosshair!
            case M9A3 -> -0.095f;
            case M870 -> -0.088f;
        };
        float adsZ = switch (type) {
            case M4A1 -> -0.34f;
            case M9A3 -> -0.36f;
            case M870 -> -0.38f;
        };

        float x = Mth.lerp(adsBlend, hipX, adsX);
        float y = Mth.lerp(adsBlend, hipY, adsY);
        float z = Mth.lerp(adsBlend, hipZ, adsZ);

        // Embodied idle breathing figure-8 + walk/sprint bob
        float speedNorm = Mth.clamp((float) Math.hypot(player.getDeltaMovement().x, player.getDeltaMovement().z) * 5.0f, 0.0f, 1.0f);
        float bobScale = Mth.lerp(adsBlend, 1.0f, 0.16f);
        float breathX = Mth.sin(breathPhase * 0.5f) * 0.004f * bobScale;
        float breathY = Mth.sin(breathPhase) * 0.0055f * bobScale;
        float walkX = Mth.cos(walkPhase) * 0.014f * speedNorm * bobScale;
        float walkY = Math.abs(Mth.sin(walkPhase)) * -0.018f * speedNorm * bobScale;

        // Apply landing dip & sprint lower tilt
        float sprintAmt = player.isSprinting() && !isAds && !reloading ? 1.0f : 0.0f;

        pose.translate(x + breathX + walkX - swayYaw * 0.006f,
                y + breathY + walkY - landDip * 0.035f + swayPitch * 0.004f,
                z + recoilKick * 0.075f);

        // Turn inertia & strafe roll bank
        pose.mulPose(Axis.YP.rotationDegrees(-swayYaw * 1.15f * bobScale));
        pose.mulPose(Axis.XP.rotationDegrees(swayPitch * 0.85f * bobScale + recoilPitch * 7.2f));
        pose.mulPose(Axis.ZP.rotationDegrees(strafeRoll * 1.6f * bobScale + recoilYaw * 9.0f));

        // Sprint tactical low-ready carry angle
        if (sprintAmt > 0.01f) {
            pose.mulPose(Axis.YP.rotationDegrees(26.0f * sprintAmt));
            pose.mulPose(Axis.XP.rotationDegrees(-14.0f * sprintAmt));
            pose.translate(-0.08f * sprintAmt, -0.03f * sprintAmt, 0.0f);
        }

        // Reload cant/roll presentation so player sees magazine eject & insert cleanly!
        if (reloading) {
            float env = Mth.sin(prog * (float) Math.PI);
            pose.translate(-0.05f * env, -0.06f * env, 0.04f * env);
            pose.mulPose(Axis.ZP.rotationDegrees(26.0f * env));
            pose.mulPose(Axis.YP.rotationDegrees(-16.0f * env));
            pose.mulPose(Axis.XP.rotationDegrees(14.0f * env));
        }

        // Pump tilt for shotgun realism
        if (pump > 0.01f) {
            pose.mulPose(Axis.XP.rotationDegrees(pump * 8.0f));
            pose.mulPose(Axis.ZP.rotationDegrees(pump * -5.0f));
        }

        // Align model center (GunModelRenderer translates +0.5, +0.5, +0.5)
        pose.translate(-0.5, -0.5, -0.5);
        GunModelRenderer.renderGun(type, pose, event.getMultiBufferSource(),
                event.getPackedLight(), 0, bolt, pump, magDrop, magTilt, muzzleFlash);

        pose.popPose();
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        float pt = (float) event.getPartialTick();
        float speedNorm = Mth.clamp((float) Math.hypot(player.getDeltaMovement().x, player.getDeltaMovement().z) * 4.5f, 0.0f, 1.0f);
        float adsCalm = Mth.lerp(adsBlend, 1.0f, 0.25f);

        // Realistic embodied player head/body movement: subtle breathing, footstep bob, strafe roll banking, landing dip
        float breathPitch = Mth.sin(breathPhase + pt * 0.05f) * 0.22f * adsCalm;
        float stepPitch = Math.abs(Mth.sin(walkPhase)) * 0.55f * speedNorm * adsCalm;
        float stepRoll = Mth.cos(walkPhase) * 0.42f * speedNorm * adsCalm;

        event.setPitch(event.getPitch() + breathPitch + stepPitch + landDip * 1.8f - camRecoilPitch * 0.5f);
        event.setRoll(event.getRoll() + strafeRoll * 0.72f + stepRoll);
        event.setYaw(event.getYaw() + camRecoilYaw * 0.4f);
    }

    @SubscribeEvent
    public static void onComputeFov(ComputeFovModifierEvent event) {
        if (adsBlend > 0.01f) {
            ItemStack main = event.getPlayer().getMainHandItem();
            float zoom = main.getItem() instanceof GunItem g ? switch (g.getGunType()) {
                case M4A1 -> 0.72f;
                case M9A3 -> 0.84f;
                case M870 -> 0.86f;
            } : 1.0f;
            event.setNewFovModifier(Mth.lerp(adsBlend, event.getFovModifier(), zoom));
        }
    }
}
