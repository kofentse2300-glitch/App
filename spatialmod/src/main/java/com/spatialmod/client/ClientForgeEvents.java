package com.spatialmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.spatialmod.SpatialMod;
import com.spatialmod.ability.Ability;
import com.spatialmod.client.fx.FxManager;
import com.spatialmod.item.SpatialGauntletItem;
import com.spatialmod.network.CastPacket;
import com.spatialmod.network.ModNetwork;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

@Mod.EventBusSubscriber(modid = SpatialMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class ClientForgeEvents {

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            FxManager.clear();
            return;
        }
        if (mc.isPaused()) return;
        FxManager.tick();
        ClientState.tick();
        while (ClientModEvents.KEY_RIFT.consumeClick()) send(Ability.RIFT);
        while (ClientModEvents.KEY_SINGULARITY.consumeClick()) send(Ability.SINGULARITY);
        while (ClientModEvents.KEY_PRISON.consumeClick()) send(Ability.PRISON);
        while (ClientModEvents.KEY_SHATTER.consumeClick()) send(Ability.SHATTER);
    }

    private static void send(Ability a) {
        ModNetwork.CHANNEL.sendToServer(new CastPacket(a.ordinal()));
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        Camera camera = e.getCamera();
        Vec3 cam = camera.getPosition();
        PoseStack ps = e.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f m = ps.last().pose();
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        FxManager.render(vc, m, cam, e.getPartialTick());
        ps.popPose();
        buffers.endBatch(RenderType.lightning());
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles e) {
        float s = ClientState.shake;
        if (s <= 0.001F) return;
        double t = (System.nanoTime() / 1.0E9) * 38.0;
        e.setRoll(e.getRoll() + (float) (Math.sin(t * 1.7) * s * 2.4));
        e.setPitch(e.getPitch() + (float) (Math.cos(t * 2.3) * s * 1.6));
        e.setYaw(e.getYaw() + (float) (Math.sin(t * 1.3 + 1.0) * s * 1.2));
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !e.usedConfiguredFov()) return;
        float kick = ClientAnims.fovKick(mc.player);
        if (kick != 0) e.setFOV(e.getFOV() + kick);
    }

    @SubscribeEvent
    public static void onPlayerPre(RenderPlayerEvent.Pre e) {
        Player pl = e.getEntity();
        float[] p = ClientAnims.current(pl);
        if (p == null) return;
        PoseStack ps = e.getPoseStack();
        ps.translate(0, p[8], 0);
        float yaw = Mth.rotLerp(e.getPartialTick(), pl.yBodyRotO, pl.yBodyRot);
        ps.mulPose(Axis.YP.rotationDegrees(p[7]));
        if (p[6] != 0) {
            ps.translate(0, 0.9, 0);
            ps.mulPose(Axis.YP.rotationDegrees(-yaw));
            ps.mulPose(Axis.XP.rotationDegrees(p[6]));
            ps.mulPose(Axis.YP.rotationDegrees(yaw));
            ps.translate(0, -0.9, 0);
        }
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (!(mc.player.getItemInHand(e.getHand()).getItem() instanceof SpatialGauntletItem)) return;
        float[] p = ClientAnims.current(mc.player);
        if (p == null) return;
        PoseStack ps = e.getPoseStack();
        float raise = -(p[0] + 0.5F);
        float side = e.getHand() == InteractionHand.MAIN_HAND ? 1F : -1F;
        ps.translate(-p[1] * 0.3F * side, raise * 0.2F, -Math.abs(raise) * 0.2F);
        ps.mulPose(Axis.XP.rotationDegrees(-raise * 16F));
        ps.mulPose(Axis.ZP.rotationDegrees(-p[2] * 14F * side));
        ps.mulPose(Axis.YP.rotationDegrees(p[1] * 22F * side));
    }
}
