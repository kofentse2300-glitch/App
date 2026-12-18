package com.godshand.client;

import com.godshand.GodsHandMod;
import com.godshand.client.cutscene.SpaceCutsceneRenderer;
import com.godshand.client.fx.ImpactFrameOverlay;
import com.godshand.client.fx.WorldFxManager;
import com.godshand.item.GodsHandItem;
import com.godshand.network.CastAbilityPacket;
import com.godshand.network.ModNetwork;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GodsHandMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientForgeEvents {
    private static long lastFrameNanos = System.nanoTime();

    private ClientForgeEvents() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        WorldFxManager.tick();
        ClientState.tick(1.0f);
        ImpactFrameOverlay.tick(1.0f);

        while (ClientModEvents.KEY_ASTEROID.consumeClick()) {
            if (GodsHandItem.isInOffHand(mc.player) && !ClientState.isCutsceneActive()) {
                ModNetwork.sendToServer(new CastAbilityPacket(CastAbilityPacket.ABILITY_ASTEROID));
            }
        }
        while (ClientModEvents.KEY_BLOOD_VORTEX.consumeClick()) {
            if (GodsHandItem.isInOffHand(mc.player) && !ClientState.isCutsceneActive()) {
                ModNetwork.sendToServer(new CastAbilityPacket(CastAbilityPacket.ABILITY_BLOOD_VORTEX));
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        WorldFxManager.clear();
        ClientState.reset();
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            WorldFxManager.render(event.getPoseStack(), event.getCamera(), event.getPartialTick());
        }
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (event.getHand() != InteractionHand.OFF_HAND) return;
        if (!(event.getItemStack().getItem() instanceof GodsHandItem)) return;

        float astAmt = ClientState.getAsteroidAnimWeight();
        float bldAmt = ClientState.getBloodAnimWeight();
        if (astAmt > 0.01f) {
            float p = ClientState.getAsteroidAnimPhase();
            float lift = p < 0.35f ? p / 0.35f : 1.0f - Math.min(1.0f, (p - 0.35f) / 0.2f) * 0.65f;
            event.getPoseStack().translate(-0.08f * astAmt, 0.24f * lift * astAmt, -0.14f * astAmt);
            event.getPoseStack().mulPose(Axis.XP.rotationDegrees(-28.0f * lift * astAmt));
            event.getPoseStack().mulPose(Axis.ZP.rotationDegrees(16.0f * astAmt));
        } else if (bldAmt > 0.01f) {
            float p = ClientState.getBloodAnimPhase();
            float clench = p > 0.85f ? (p - 0.85f) / 0.15f : 0.0f;
            event.getPoseStack().translate(-0.06f * bldAmt, 0.18f * bldAmt - 0.12f * clench, -0.12f * bldAmt);
            event.getPoseStack().mulPose(Axis.XP.rotationDegrees(-18.0f * bldAmt + 32.0f * clench));
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        float shake = ImpactFrameOverlay.getShakeAmount();
        if (shake > 0.01f) {
            float t = (float) (System.nanoTime() * 1e-9 * 52.0);
            event.setYaw(event.getYaw() + Mth.sin(t * 1.13f) * shake * 2.2f);
            event.setPitch(event.getPitch() + Mth.cos(t * 1.47f) * shake * 1.8f);
            event.setRoll(event.getRoll() + Mth.sin(t * 0.91f) * shake * 1.5f);
        }
    }

    @SubscribeEvent
    public static void onPreOverlay(RenderGuiOverlayEvent.Pre event) {
        if (!ClientState.isCutsceneActive()) return;
        if (event.getOverlay() == VanillaGuiOverlay.CROSSHAIR.type()
                || event.getOverlay() == VanillaGuiOverlay.HOTBAR.type()
                || event.getOverlay() == VanillaGuiOverlay.PLAYER_HEALTH.type()
                || event.getOverlay() == VanillaGuiOverlay.FOOD_LEVEL.type()
                || event.getOverlay() == VanillaGuiOverlay.EXPERIENCE_BAR.type()
                || event.getOverlay() == VanillaGuiOverlay.ARMOR_LEVEL.type()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRenderGuiPost(RenderGuiEvent.Post event) {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - lastFrameNanos) * 1e-9f);
        lastFrameNanos = now;
        int w = event.getWindow().getGuiScaledWidth();
        int h = event.getWindow().getGuiScaledHeight();

        if (ClientState.isCutsceneActive()) {
            SpaceCutsceneRenderer.render(w, h,
                    ClientState.getCutsceneElapsed() + dt * 20.0f * 0.5f,
                    ClientState.getCutsceneSeed());
        } else {
            GodsHandHud.render(event.getGuiGraphics(), w, h);
        }
        ImpactFrameOverlay.render(w, h);
    }
}
