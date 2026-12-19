package com.tacticalarmory.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tacticalarmory.client.anim.BodyCamController;
import com.tacticalarmory.client.anim.FirstPersonAnimController;
import com.tacticalarmory.client.anim.TacticalPlayerAnimator;
import com.tacticalarmory.client.hud.TacticalHudOverlay;
import com.tacticalarmory.client.render.DentOverlayRenderer;
import com.tacticalarmory.client.render.TracerRenderer;
import com.tacticalarmory.client.shader.ShaderSettingsScreen;
import com.tacticalarmory.client.shader.TacticalShaderLoader;
import com.tacticalarmory.destruction.ClientDentCache;
import com.tacticalarmory.gun.GunItem;
import com.tacticalarmory.gun.GunSpec;
import com.tacticalarmory.injury.ClientInjuryCache;
import com.tacticalarmory.network.GunActionPacket;
import com.tacticalarmory.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class ClientEvents {
    public static final FirstPersonAnimController ANIM = new FirstPersonAnimController();
    public static final BodyCamController BODYCAM = new BodyCamController();

    private long lastFrameNs = System.nanoTime();
    private float prevYaw = 0.0F;
    private float prevPitch = 0.0F;
    private boolean wasOnGround = true;
    private float maxAirFall = 0.0F;
    private int clientFireCooldown = 0;
    private boolean prevAttackDown = false;
    private float screenFlash = 0.0F;
    private float elapsedSec = 0.0F;

    public static void onShotFx(int shooterId, GunSpec spec, Vec3 start, Vec3 end, boolean hitEntity, int hitZoneOrdinal) {
        TracerRenderer.addTracer(start, end);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getId() == shooterId) {
            ANIM.triggerRecoil(spec.dentPower * 1.4F, spec == GunSpec.M24 || spec == GunSpec.REMINGTON870);
            float yawKick = (float) ((Math.random() - 0.5) * spec.recoilYaw * 1.8F);
            BODYCAM.addRecoil(spec.recoilPitch * 0.85F, yawKick);
            TacticalPlayerAnimator.playAction(mc.player, spec.isPistol ? "rifle_shoot" : "rifle_shoot");
            if (hitEntity) {
                TacticalHudOverlay.hitmarkerTicks = 6;
                TacticalHudOverlay.lastHitZoneOrdinal = hitZoneOrdinal;
            }
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        TracerRenderer.tick();
        ClientInjuryCache.tickClient();
        if (TacticalHudOverlay.hitmarkerTicks > 0) TacticalHudOverlay.hitmarkerTicks--;
        if (clientFireCooldown > 0) clientFireCooldown--;
        screenFlash = Math.max(0.0F, screenFlash - 0.35F);

        if (ClientSetup.KEY_SHADER_MENU.consumeClick() && mc.screen == null) {
            mc.setScreen(new ShaderSettingsScreen());
        }

        // Track landing impact scaled by real fall height!
        if (!player.onGround()) {
            maxAirFall = Math.max(maxAirFall, player.fallDistance);
        } else if (!wasOnGround) {
            BODYCAM.triggerLanding(Math.max(0.6F, maxAirFall));
            ANIM.triggerLandDip(Math.min(0.22F, 0.08F + maxAirFall * 0.03F));
            maxAirFall = 0.0F;
        }
        wasOnGround = player.onGround();

        ItemStack held = player.getMainHandItem();
        if (!(held.getItem() instanceof GunItem gun)) {
            prevAttackDown = false;
            TacticalPlayerAnimator.updateLocomotion(player, null);
            return;
        }

        // Drive third-person playerAnimator locomotion cleanly
        String loco = gun.spec.isPistol ? "pistol_idle" : (player.isSprinting() ? "rifle_sprint" : "rifle_idle");
        TacticalPlayerAnimator.updateLocomotion(player, loco);

        if (mc.screen != null) return;

        if (ClientSetup.KEY_RELOAD.consumeClick()) {
            ModNetwork.CHANNEL.sendToServer(new GunActionPacket(GunActionPacket.ACTION_RELOAD, false));
            TacticalPlayerAnimator.playAction(player, gun.spec.isPistol ? "pistol_reload" : "rifle_reload");
        }
        if (ClientSetup.KEY_INSPECT.consumeClick()) {
            ModNetwork.CHANNEL.sendToServer(new GunActionPacket(GunActionPacket.ACTION_INSPECT, false));
        }

        boolean attackDown = mc.options.keyAttack.isDown();
        boolean aiming = mc.options.keyUse.isDown();
        boolean triggerPressed = gun.spec.fullAuto ? attackDown : (attackDown && !prevAttackDown);
        prevAttackDown = attackDown;

        if (triggerPressed && clientFireCooldown <= 0 && !gun.isReloading(held, player.level().getGameTime())) {
            ModNetwork.CHANNEL.sendToServer(new GunActionPacket(GunActionPacket.ACTION_SHOOT, aiming));
            clientFireCooldown = gun.spec.fireIntervalTicks;
            if (gun.getAmmo(held) > 0) screenFlash = 1.0F;
        }
    }

    @SubscribeEvent
    public void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        event.setPitch(event.getPitch() + BODYCAM.getPitchOffset());
        event.setYaw(event.getYaw() + BODYCAM.getYawOffset());
        event.setRoll(event.getRoll() + BODYCAM.getRollOffset());
    }

    @SubscribeEvent
    public void onFov(ComputeFovModifierEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;
        ItemStack held = player.getMainHandItem();
        float mod = event.getFovModifier() + BODYCAM.getFovKick();
        if (held.getItem() instanceof GunItem gun) {
            float target = Mth.lerp(ANIM.adsProgress, 1.0F, gun.spec.adsFovMultiplier);
            mod *= target;
        }
        event.setNewFovModifier(mod);
    }

    @SubscribeEvent
    public void onRenderHand(RenderHandEvent event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof GunItem gun)) return;

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        long nowNs = System.nanoTime();
        float dt = Math.max(0.001F, Math.min(0.05F, (nowNs - lastFrameNs) / 1_000_000_000.0F));
        lastFrameNs = nowNs;
        elapsedSec += dt;

        float curYaw = player.getYRot();
        float curPitch = player.getXRot();
        float yawVel = (curYaw - prevYaw) / dt;
        float pitchVel = (curPitch - prevPitch) / dt;
        prevYaw = curYaw;
        prevPitch = curPitch;

        float pt = event.getPartialTick();
        float walkAmt = player.walkAnimation.speed(pt);
        float walkPhase = player.walkAnimation.position(pt) * 0.6662F;
        boolean aiming = mc.options.keyUse.isDown() && mc.screen == null;
        boolean sprinting = player.isSprinting();
        boolean inspecting = ClientSetup.KEY_INSPECT.isDown() && mc.screen == null;
        float strafe = player.input != null ? player.input.leftImpulse : 0.0F;

        BODYCAM.intensity = ANIM.bodyMotionIntensity;
        BODYCAM.step(dt, elapsedSec, walkAmt, walkPhase, sprinting, player.onGround(),
                (float) player.getDeltaMovement().y, strafe);
        ANIM.step(dt, aiming, sprinting, inspecting, yawVel, pitchVel, strafe);

        // Hide 3D sniper model when looking cleanly through the circular telescopic scope lens!
        if (gun.spec.usesScopeOverlay() && ANIM.adsProgress > 0.65F) {
            event.setCanceled(true);
            return;
        }

        // Exact per-gun calibrated hipfire, ADS optic center & scale measured from each .geo.json
        float hipX, hipY, hipZ, adsX, adsY, adsZ, sc;
        switch (gun.spec) {
            case GLOCK19 -> {
                sc = 0.85F;
                hipX = 0.28F; hipY = -0.30F; hipZ = -0.62F;
                adsX = 0.00F; adsY = -0.226F; adsZ = -0.52F;
            }
            case REMINGTON870 -> {
                sc = 0.74F;
                hipX = 0.35F; hipY = -0.32F; hipZ = -0.84F;
                adsX = 0.00F; adsY = -0.171F; adsZ = -0.68F;
            }
            case M24 -> {
                sc = 0.70F;
                hipX = 0.38F; hipY = -0.36F; hipZ = -0.96F;
                adsX = 0.00F; adsY = -0.257F; adsZ = -0.76F;
            }
            default -> { // M4A1
                sc = 0.78F;
                hipX = 0.34F; hipY = -0.34F; hipZ = -0.78F;
                adsX = 0.00F; adsY = -0.241F; adsZ = -0.58F;
            }
        }

        FirstPersonAnimController.Pose pose = ANIM.evaluateCalibrated(
                elapsedSec, walkAmt, walkPhase, 0.0F, hipX, hipY, hipZ, adsX, adsY, adsZ);
        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        ps.translate(pose.tx, pose.ty, pose.tz);
        ps.mulPose(Axis.YP.rotationDegrees(pose.ry));
        ps.mulPose(Axis.XP.rotationDegrees(pose.rx));
        ps.mulPose(Axis.ZP.rotationDegrees(pose.rz));
        ps.scale(sc, sc, sc);

        // Delegate directly to GeckoLib's GeoGunRenderer for true keyframe arms/hands/mag/bolt animations!
        mc.getItemRenderer().renderStatic(
                stack, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,
                event.getPackedLight(), net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,
                ps, event.getMultiBufferSource(), player.level(), 0
        );
        ps.popPose();
        event.setCanceled(true);
    }

    @SubscribeEvent
    public void onRenderLevelStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS) {
            Vec3 cam = event.getCamera().getPosition();
            MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
            DentOverlayRenderer.renderDents(event.getPoseStack(), buf, cam);
            TracerRenderer.render(event.getPoseStack(), buf, cam);
            buf.endBatch();
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            TacticalShaderLoader.applyPostPass(screenFlash, elapsedSec);
        }
    }

    @SubscribeEvent
    public void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientInjuryCache.clear();
        ClientDentCache.clear();
        TacticalPlayerAnimator.clearCache();
    }
}
