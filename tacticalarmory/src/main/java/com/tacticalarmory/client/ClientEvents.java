package com.tacticalarmory.client;

import com.tacticalarmory.client.anim.FirstPersonAnimController;
import com.tacticalarmory.client.anim.FirstPersonBodyRenderer;
import com.tacticalarmory.client.hud.TacticalHudOverlay;
import com.tacticalarmory.client.render.DentOverlayRenderer;
import com.tacticalarmory.client.render.GunItemRenderer;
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

    private long lastFrameNs = System.nanoTime();
    private float prevYaw = 0.0F;
    private float prevPitch = 0.0F;
    private boolean wasOnGround = true;
    private int clientFireCooldown = 0;
    private boolean prevAttackDown = false;
    private float screenFlash = 0.0F;
    private float elapsedSec = 0.0F;

    public static void onShotFx(int shooterId, GunSpec spec, Vec3 start, Vec3 end, boolean hitEntity, int hitZoneOrdinal) {
        TracerRenderer.addTracer(start, end);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getId() == shooterId) {
            ANIM.triggerRecoil(spec.dentPower * 2.2F, spec == GunSpec.M24 || spec == GunSpec.REMINGTON870);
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

        if (mc.screen != null) return;

        ItemStack held = player.getMainHandItem();
        if (!(held.getItem() instanceof GunItem gun)) {
            prevAttackDown = false;
            return;
        }

        if (ClientSetup.KEY_RELOAD.consumeClick()) {
            ModNetwork.CHANNEL.sendToServer(new GunActionPacket(GunActionPacket.ACTION_RELOAD, false));
        }

        boolean attackDown = mc.options.keyAttack.isDown();
        boolean aiming = mc.options.keyUse.isDown();
        boolean triggerPressed = gun.spec.fullAuto ? attackDown : (attackDown && !prevAttackDown);
        prevAttackDown = attackDown;

        if (triggerPressed && clientFireCooldown <= 0 && !gun.isReloading(held, player.level().getGameTime())) {
            ModNetwork.CHANNEL.sendToServer(new GunActionPacket(GunActionPacket.ACTION_SHOOT, aiming));
            clientFireCooldown = gun.spec.fireIntervalTicks;
            if (gun.getAmmo(held) > 0) {
                screenFlash = 1.0F;
            }
        }

        // Landing dip feedback for realistic player body physics
        if (!wasOnGround && player.onGround()) {
            ANIM.triggerLandDip(0.14F);
        }
        wasOnGround = player.onGround();
    }

    @SubscribeEvent
    public void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        float pt = (float) event.getPartialTick();
        float walkAmt = player.walkAnimation.speed(pt);
        float walkPos = player.walkAnimation.position(pt);
        float inten = ANIM.bodyMotionIntensity;

        // Realistic embodied head movements (breathing, stride sway, strafe banking, recoil kick)
        float strafe = player.input != null ? player.input.leftImpulse : 0.0F;
        float breathPitch = Mth.sin(elapsedSec * 1.15F) * 0.18F * inten;
        float strideRoll = Mth.sin(walkPos * 0.6662F) * 1.05F * walkAmt * inten;
        float stridePitch = Math.abs(Mth.cos(walkPos * 0.6662F)) * 0.55F * walkAmt * inten;
        float bankRoll = -strafe * 1.85F * inten;

        event.setPitch(event.getPitch() + breathPitch - stridePitch - ANIM.recoilPitchDeg * 0.55F + ANIM.landDip * 14.0F);
        event.setRoll(event.getRoll() + strideRoll + bankRoll + ANIM.recoilRollDeg * 0.45F);
    }

    @SubscribeEvent
    public void onFov(ComputeFovModifierEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;
        ItemStack held = player.getMainHandItem();
        if (held.getItem() instanceof GunItem gun) {
            float target = Mth.lerp(ANIM.adsProgress, 1.0F, gun.spec.adsFovMultiplier);
            event.setNewFovModifier(event.getFovModifier() * target);
        }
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

        boolean aiming = mc.options.keyUse.isDown() && mc.screen == null;
        boolean sprinting = player.isSprinting();
        boolean inspecting = ClientSetup.KEY_INSPECT.isDown() && mc.screen == null;
        float strafe = player.input != null ? player.input.leftImpulse : 0.0F;

        ANIM.step(dt, aiming, sprinting, inspecting, yawVel, pitchVel, strafe);

        float pt = event.getPartialTick();
        float walkAmt = player.walkAnimation.speed(pt);
        float walkPhase = player.walkAnimation.position(pt) * 0.6662F;
        float reloadProg = gun.getReloadProgress(stack, player.level().getGameTime(), pt);

        FirstPersonAnimController.Pose pose = ANIM.evaluate(elapsedSec, walkAmt, walkPhase, reloadProg, gun.spec.hasOptic);
        GunItemRenderer.getInstance().renderFirstPerson(gun.spec, event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), pose);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public void onRenderLevelStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            Vec3 cam = event.getCamera().getPosition();
            MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
            DentOverlayRenderer.renderDents(event.getPoseStack(), buf, cam);
            TracerRenderer.render(event.getPoseStack(), buf, cam);
            int light = mc.getEntityRenderDispatcher().getPackedLightCoords(mc.player, event.getPartialTick());
            FirstPersonBodyRenderer.renderOwnBody(event.getPoseStack(), buf, event.getPartialTick(), light);
            buf.endBatch();
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            TacticalShaderLoader.applyPostPass(screenFlash, elapsedSec);
        }
    }

    @SubscribeEvent
    public void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientInjuryCache.clear();
        ClientDentCache.clear();
    }
}
