package com.grandlinefruits.client;

import com.grandlinefruits.ability.AbilitySlot;
import com.grandlinefruits.ability.GearForm;
import com.grandlinefruits.item.StrawHatItem;
import com.grandlinefruits.network.ComboAttackPacket;
import com.grandlinefruits.network.NetworkHandler;
import com.grandlinefruits.network.TransformGearPacket;
import com.grandlinefruits.network.UseAbilityPacket;
import com.grandlinefruits.registry.ModEntities;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class ClientEvents {
    private ClientEvents() {}

    public static void initModBus(IEventBus modBus) {
        modBus.addListener(ClientEvents::onClientSetup);
        modBus.addListener(ClientEvents::onRegisterRenderers);
        modBus.addListener(ClientEvents::onRegisterKeybinds);
        modBus.addListener(ClientEvents::onRegisterOverlays);
        MinecraftForge.EVENT_BUS.register(new ClientEvents());
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        PlayerAnimationController.registerLayers();
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.RUBBER_ATTACK.get(), RubberAttackRenderer::new);
    }

    private static void onRegisterKeybinds(RegisterKeyMappingsEvent event) {
        event.register(ModKeybinds.TRANSFORM);
        event.register(ModKeybinds.ABILITY_R);
        event.register(ModKeybinds.ABILITY_G);
        event.register(ModKeybinds.ABILITY_Z);
        event.register(ModKeybinds.ABILITY_C);
        event.register(ModKeybinds.ABILITY_X);
    }

    private static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("rubber_hud", new RubberHudOverlay());
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null) return;

        CinematicsManager.tick();

        // Keybinds
        boolean shift = player.isShiftKeyDown();
        if (ModKeybinds.TRANSFORM.consumeClick()) {
            NetworkHandler.CHANNEL.sendToServer(new TransformGearPacket(shift));
        }
        if (ModKeybinds.ABILITY_R.consumeClick()) {
            NetworkHandler.CHANNEL.sendToServer(new UseAbilityPacket(AbilitySlot.R.ordinal(), shift));
        }
        if (ModKeybinds.ABILITY_G.consumeClick()) {
            NetworkHandler.CHANNEL.sendToServer(new UseAbilityPacket(AbilitySlot.G.ordinal(), shift));
        }
        if (ModKeybinds.ABILITY_Z.consumeClick()) {
            NetworkHandler.CHANNEL.sendToServer(new UseAbilityPacket(AbilitySlot.Z.ordinal(), shift));
        }
        if (ModKeybinds.ABILITY_C.consumeClick()) {
            NetworkHandler.CHANNEL.sendToServer(new UseAbilityPacket(AbilitySlot.C.ordinal(), shift));
        }
        if (ModKeybinds.ABILITY_X.consumeClick()) {
            NetworkHandler.CHANNEL.sendToServer(new UseAbilityPacket(AbilitySlot.X.ordinal(), shift));
        }

        // Luffy Locomotion & Iconic Straw Hat Idle
        boolean hasFruit = ClientFruitState.get().hasGumGumFruit();
        boolean wearingHat = StrawHatItem.isWearing(player);
        double horizSpeed = Math.hypot(player.getDeltaMovement().x, player.getDeltaMovement().z);
        boolean moving = horizSpeed > 0.035;

        if (!moving && player.onGround()) {
            ClientFruitState.setIdleStandTicks(ClientFruitState.getIdleStandTicks() + 1);
        } else {
            ClientFruitState.setIdleStandTicks(0);
        }

        boolean hatIdle = wearingHat && ClientFruitState.getIdleStandTicks() >= 24 && !CinematicsManager.isInCutscene();
        ClientFruitState.setHatIdleActive(hatIdle);

        String targetLoco = "";
        if (!CinematicsManager.isInCutscene() && (hasFruit || wearingHat)) {
            if (!player.onGround() && player.getDeltaMovement().y > 0.08 && hasFruit) {
                targetLoco = "luffy_jump";
            } else if (moving && hasFruit) {
                if (player.isSprinting()) {
                    targetLoco = ClientFruitState.get().getCurrentForm() == GearForm.GEAR_5
                            ? "luffy_run_g5" : "luffy_run";
                } else {
                    targetLoco = "luffy_walk";
                }
            } else if (hatIdle) {
                targetLoco = "luffy_idle_strawhat";
            }
        }
        PlayerAnimationController.updateLocomotion(player, targetLoco);

        // Subtle restrained Gear 2 steam / Gear 5 cloud aura (never particle spam!)
        if (hasFruit && player.tickCount % 5 == 0) {
            GearForm form = ClientFruitState.get().getCurrentForm();
            if (form == GearForm.GEAR_2) {
                player.level().addParticle(ParticleTypes.CLOUD,
                        player.getX() + (player.getRandom().nextDouble() - 0.5) * 0.7,
                        player.getY() + 0.9,
                        player.getZ() + (player.getRandom().nextDouble() - 0.5) * 0.7,
                        0, 0.04, 0);
            }
        }
    }

    @SubscribeEvent
    public void onLeftClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;
        if (event.isAttack() && ClientFruitState.get().hasGumGumFruit()) {
            // Trigger form-specific left-click combo whenever bare-handed or holding Fruit/Hat
            NetworkHandler.CHANNEL.sendToServer(new ComboAttackPacket());
        }
    }

    @SubscribeEvent
    public void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        var player = event.getEntity();
        Minecraft mc = Minecraft.getInstance();
        if (player != mc.player) return;

        var data = ClientFruitState.get();
        if (!data.hasGumGumFruit()) return;

        PoseStack ps = event.getPoseStack();
        float timeSec = (player.tickCount + event.getPartialTick()) / 20.0f;
        GearForm form = data.getCurrentForm();

        // Gear 5 floating white Hagoromo cloud scarf!
        if (form == GearForm.GEAR_5) {
            ps.pushPose();
            SmoothMeshRenderer.drawHagoromoCloud(ps, timeSec, 1.32f, 1.0f);
            ps.popPose();
        }

        // Clean anime transformation rim ring during cutscene
        if (CinematicsManager.isInCutscene()) {
            float p = CinematicsManager.getCutsceneProgress(event.getPartialTick());
            int col = form.getPrimaryColor();
            int cr = (col >> 16) & 0xFF, cg = (col >> 8) & 0xFF, cb = col & 0xFF;
            ps.pushPose();
            SmoothMeshRenderer.drawSweepingRibbon(ps, new Vec3(0, 0.95, 0), new Vec3(0, 0, 1),
                    1.1f + p * 0.8f, 0.28f, 20, cr, cg, cb, (int) (200 * Math.sin(p * Math.PI)));
            ps.popPose();
        }
    }

    @SubscribeEvent
    public void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        float pt = (float) event.getPartialTick();
        event.setYaw(event.getYaw() + CinematicsManager.getYawOffset(pt));
        event.setPitch(event.getPitch() + CinematicsManager.getPitchOffset(pt));
        event.setRoll(event.getRoll() + CinematicsManager.getRollOffset(pt));
    }

    @SubscribeEvent
    public void onComputeFov(ViewportEvent.ComputeFov event) {
        double delta = CinematicsManager.getFovDelta((float) event.getPartialTick());
        if (Math.abs(delta) > 0.01) {
            event.setFOV(event.getFOV() + delta);
        }
    }

    @SubscribeEvent
    public void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        CinematicsManager.restoreCamera();
        ClientFruitState.reset();
    }
}
