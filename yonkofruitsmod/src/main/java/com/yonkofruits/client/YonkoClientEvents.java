package com.yonkofruits.client;

import com.yonkofruits.YonkoFruitsMod;
import com.yonkofruits.capability.YonkoDataProvider;
import com.yonkofruits.client.render.AbilityVfxGeoRenderer;
import com.yonkofruits.client.render.TransformationAvatarGeoRenderer;
import com.yonkofruits.core.AbilityDefinition;
import com.yonkofruits.core.FormDefinition;
import com.yonkofruits.core.FruitCatalog;
import com.yonkofruits.core.FruitType;
import com.yonkofruits.network.CycleFormPacket;
import com.yonkofruits.network.ModNetwork;
import com.yonkofruits.network.ToggleFlightPacket;
import com.yonkofruits.network.TriggerAbilityPacket;
import com.yonkofruits.registry.ModEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = YonkoFruitsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class YonkoClientEvents {
    private static float cameraShake = 0f;
    private static String bannerText = "";
    private static int bannerColor = 0xFFFFFF;
    private static int bannerTicks = 0;

    private YonkoClientEvents() {}

    public static void addCameraShake(float amount) {
        cameraShake = Math.min(2.5f, cameraShake + amount);
    }

    public static void triggerCinematicBanner(String text, int color, int ticks) {
        bannerText = text == null ? "" : text;
        bannerColor = color;
        bannerTicks = Math.max(10, ticks);
        cameraShake = Math.min(2.2f, cameraShake + 0.65f);
    }

    public static String getBannerText() {
        return bannerText;
    }

    public static int getBannerColor() {
        return bannerColor;
    }

    public static int getBannerTicks() {
        return bannerTicks;
    }

    @Mod.EventBusSubscriber(modid = YonkoFruitsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBusEvents {
        private ModBusEvents() {}

        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(YonkoPlayerAnimator::init);
        }

        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntities.ABILITY_VFX.get(), AbilityVfxGeoRenderer::new);
            event.registerEntityRenderer(ModEntities.TRANSFORMATION_AVATAR.get(), TransformationAvatarGeoRenderer::new);
        }

        @SubscribeEvent
        public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("yonkofruits_hud", YonkoHudOverlay.HUD);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (bannerTicks > 0) bannerTicks--;
        if (cameraShake > 0.01f) cameraShake *= 0.86f;
        else cameraShake = 0f;

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null) return;

        while (YonkoKeybinds.CYCLE_FORM.consumeClick()) {
            ModNetwork.CHANNEL.sendToServer(new CycleFormPacket(player.isShiftKeyDown()));
            player.getCapability(YonkoDataProvider.CAPABILITY).ifPresent(cap -> {
                String anim = cap.state().getActiveForm().transformAnimId();
                if (!anim.isEmpty()) YonkoPlayerAnimator.playAnimation(player, anim, 4, true);
            });
        }

        while (YonkoKeybinds.TOGGLE_FLIGHT.consumeClick()) {
            ModNetwork.CHANNEL.sendToServer(new ToggleFlightPacket());
        }

        for (int i = 0; i < YonkoKeybinds.ABILITY_KEYS.length; i++) {
            while (YonkoKeybinds.ABILITY_KEYS[i].consumeClick()) {
                int slot = i;
                ModNetwork.CHANNEL.sendToServer(new TriggerAbilityPacket(slot));
                player.getCapability(YonkoDataProvider.CAPABILITY).ifPresent(cap -> {
                    AbilityDefinition ab = FruitCatalog.getAbility(cap.state().getFruit(), slot);
                    if (ab != null) {
                        YonkoPlayerAnimator.playAnimation(player, ab.playerAnimId(), 3, true);
                    }
                });
            }
        }

        // Ambient aura particles and movement animations
        player.getCapability(YonkoDataProvider.CAPABILITY).ifPresent(cap -> {
            var state = cap.state();
            if (state.getFruit() == FruitType.NONE) return;
            FormDefinition form = state.getActiveForm();
            if (state.getFormIndex() > 0 && player.tickCount % 3 == 0) {
                YonkoVfxClient.spawnAuraTick(
                        player.getX(), player.getY(), player.getZ(),
                        form.auraColor(),
                        state.getFruit() == FruitType.DRAGON,
                        state.getFruit() == FruitType.PHOENIX,
                        state.getFruit() == FruitType.MAGNET,
                        form.id().equals("nika_gear5")
                );
            }
            if (player.tickCount % 16 == 0) {
                boolean moving = player.getDeltaMovement().horizontalDistanceSqr() > 0.008 || !player.onGround();
                String anim = moving ? form.moveAnimId() : form.idleAnimId();
                if (!anim.isEmpty() && state.getFormIndex() > 0) {
                    YonkoPlayerAnimator.playAnimation(player, anim, 6, false);
                }
            }
        });
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (cameraShake > 0.02f) {
            float t = (float) System.nanoTime() * 0.00000004f;
            event.setPitch(event.getPitch() + (float) Math.sin(t * 2.1) * cameraShake);
            event.setYaw(event.getYaw() + (float) Math.cos(t * 2.7) * cameraShake);
        }
    }

    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        if (!(event.getEntity() instanceof AbstractClientPlayer player)) return;
        player.getCapability(YonkoDataProvider.CAPABILITY).ifPresent(cap -> {
            if (cap.state().getActiveForm().hidePlayerBody()) {
                event.setCanceled(true);
            }
        });
    }
}
