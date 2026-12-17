package com.rigstudio.client;

import com.rigstudio.RigStudioMod;
import com.rigstudio.ai.GeminiConfig;
import com.rigstudio.data.AnimationClip;
import com.rigstudio.data.AnimationSerializer;
import com.rigstudio.data.RigState;
import com.rigstudio.network.RigNetwork;
import com.rigstudio.network.SyncClipPacket;
import com.rigstudio.network.UpdateRigStatePacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class RigStudioClient {
    private RigStudioClient() {
    }

    @Mod.EventBusSubscriber(modid = RigStudioMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBusEvents {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            RigClipStorage.ensureLoaded();
            GeminiConfig.load();
        }

        @SubscribeEvent
        public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
            RigStudioKeybinds.register(event);
        }
    }

    @Mod.EventBusSubscriber(modid = RigStudioMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class ForgeBusEvents {
        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }
            ClientRigManager.clientTick();

            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (player == null || mc.screen != null) {
                return;
            }
            while (RigStudioKeybinds.OPEN_STUDIO.consumeClick()) {
                LivingEntity target = raycastLiving(player, 16.0D);
                if (target == null) {
                    target = player;
                }
                openStudioLocally(target);
            }
            while (RigStudioKeybinds.OPEN_STUDIO_SELF.consumeClick()) {
                openStudioLocally(player);
            }
            while (RigStudioKeybinds.TOGGLE_PLAY.consumeClick()) {
                togglePlayback(player);
            }
            while (RigStudioKeybinds.SLOT_1.consumeClick()) {
                triggerQuickSlot(player, 0);
            }
            while (RigStudioKeybinds.SLOT_2.consumeClick()) {
                triggerQuickSlot(player, 1);
            }
            while (RigStudioKeybinds.SLOT_3.consumeClick()) {
                triggerQuickSlot(player, 2);
            }
        }

        @SubscribeEvent
        public static void onRenderLevel(RenderLevelStageEvent event) {
            StudioGizmoRenderer.render(event);
        }

        @SubscribeEvent
        public static void onRenderHand(RenderHandEvent event) {
            if (StudioCameraController.isActive()) {
                event.setCanceled(true);
            }
        }

        @SubscribeEvent
        public static void onRenderOverlay(RenderGuiOverlayEvent.Pre event) {
            if (Minecraft.getInstance().screen instanceof RigStudioScreen) {
                event.setCanceled(true);
            }
        }

        @SubscribeEvent
        public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
            StudioCameraController.exit();
            ClientRigManager.clearAll();
        }
    }

    public static void openStudioLocally(LivingEntity target) {
        if (target == null) {
            return;
        }
        RigState st = ClientRigManager.getState(target.getId());
        if (!st.rigged) {
            st.rigged = true;
            ClientRigManager.updateRemoteState(target.getId(), st);
            RigNetwork.sendToServer(new UpdateRigStatePacket(target.getId(), st));
        }
        Minecraft.getInstance().setScreen(new RigStudioScreen(target));
    }

    private static void togglePlayback(LocalPlayer player) {
        RigState st = ClientRigManager.getState(player.getId());
        if (st.activeClip == null || st.activeClip.isBlank()) {
            st.activeClip = "wave_hello";
        }
        st.rigged = true;
        st.playing = !st.playing;
        syncClipIfCustom(st.activeClip);
        ClientRigManager.updateRemoteState(player.getId(), st);
        RigNetwork.sendToServer(new UpdateRigStatePacket(player.getId(), st));
        player.displayClientMessage(Component.literal((st.playing ? "Playing " : "Stopped ") + st.activeClip)
                .withStyle(st.playing ? ChatFormatting.GOLD : ChatFormatting.GRAY), true);
    }

    private static void triggerQuickSlot(LocalPlayer player, int slotIndex) {
        String clipName = RigClipStorage.getQuickSlot(slotIndex);
        if (clipName == null || clipName.isBlank()) {
            player.displayClientMessage(Component.literal("Slot " + (slotIndex + 1) + " is empty.")
                    .withStyle(ChatFormatting.GRAY), true);
            return;
        }
        AnimationClip clip = RigClipStorage.getClip(clipName);
        if (clip == null) {
            player.displayClientMessage(Component.literal("Clip not found: " + clipName)
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        RigState st = ClientRigManager.getState(player.getId());
        st.rigged = true;
        st.activeClip = clip.name;
        st.loop = clip.loop;
        st.playing = true;
        st.blendMode = clip.blendMode;
        syncClipIfCustom(clip.name);
        ClientRigManager.updateRemoteState(player.getId(), st);
        RigNetwork.sendToServer(new UpdateRigStatePacket(player.getId(), st));
        player.displayClientMessage(Component.literal("Slot " + (slotIndex + 1) + ": " + clip.name)
                .withStyle(ChatFormatting.GOLD), true);
    }

    public static void syncClipIfCustom(String clipName) {
        if (!RigClipStorage.isSavedOnDisk(clipName)) {
            return;
        }
        AnimationClip clip = RigClipStorage.getClip(clipName);
        if (clip != null) {
            String json = AnimationSerializer.toJson(clip, false);
            RigNetwork.sendToServer(new SyncClipPacket(clip.name, json));
        }
    }

    public static LivingEntity raycastLiving(LocalPlayer player, double maxDist) {
        Vec3 eye = player.getEyePosition(1.0F);
        Vec3 look = player.getViewVector(1.0F);
        Vec3 end = eye.add(look.scale(maxDist));
        AABB box = player.getBoundingBox().expandTowards(look.scale(maxDist)).inflate(1.0D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, end, box,
                e -> e instanceof LivingEntity && !e.isSpectator() && e.isPickable(), maxDist * maxDist);
        if (hit != null && hit.getEntity() instanceof LivingEntity living) {
            return living;
        }
        return null;
    }

    public static LivingEntity findNearestMob(LocalPlayer player, double radius) {
        if (player == null || player.level() == null) {
            return null;
        }
        AABB box = player.getBoundingBox().inflate(radius);
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (Entity e : player.level().getEntities(player, box, ent -> ent instanceof LivingEntity && ent.isAlive())) {
            double d = e.distanceToSqr(player);
            if (d < bestDist) {
                bestDist = d;
                best = (LivingEntity) e;
            }
        }
        return best;
    }
}
