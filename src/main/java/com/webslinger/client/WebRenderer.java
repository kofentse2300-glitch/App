package com.webslinger.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.webslinger.WebSlingerMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;

/**
 * Draws the web lines with vanilla line rendering (one batched draw call, a few dozen vertices):
 * a bright main line, optional twisting silk strands, and a little web splat at the anchor.
 */
@Mod.EventBusSubscriber(modid = WebSlingerMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class WebRenderer {
    private WebRenderer() {}

    private static final int STRAND_SEGMENTS = 12;

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        boolean swinging = ClientSwingHandler.isSwinging();
        boolean zipping = ClientSwingHandler.isZipping();
        Map<Integer, Vec3> others = ClientSwingData.others();
        if (!swinging && !zipping && others.isEmpty()) return;

        float pt = e.getPartialTick();
        Vec3 cam = e.getCamera().getPosition();
        PoseStack ps = e.getPoseStack();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buf.getBuffer(RenderType.lines());
        boolean fancy = ClientConfig.fancyWebs();
        double maxD = ClientConfig.WEB_RENDER_DISTANCE.get();

        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        PoseStack.Pose pose = ps.last();
        boolean first = mc.options.getCameraType().isFirstPerson();
        float time = mc.player.tickCount + pt;

        if (swinging) {
            drawWeb(vc, pose, handPos(mc.player, pt, first), ClientSwingHandler.anchor(), time, fancy);
        } else if (zipping) {
            drawWeb(vc, pose, handPos(mc.player, pt, first), ClientSwingHandler.zipTarget(), time, false);
        }

        for (Map.Entry<Integer, Vec3> en : others.entrySet()) {
            Entity ent = mc.level.getEntity(en.getKey());
            if (!(ent instanceof Player pl) || pl == mc.player) continue;
            if (pl.distanceToSqr(cam) > maxD * maxD) continue;
            drawWeb(vc, pose, handPos(pl, pt, false), en.getValue(), pl.tickCount + pt, fancy);
        }

        ps.popPose();
        buf.endBatch(RenderType.lines());
    }

    private static Vec3 handPos(Player p, float pt, boolean firstPerson) {
        if (firstPerson) {
            Vec3 eye = p.getEyePosition(pt);
            Vec3 look = p.getViewVector(pt);
            Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize();
            return eye.add(look.scale(0.55)).add(right.scale(0.28)).add(0, -0.28, 0);
        }
        double yaw = Math.toRadians(Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot));
        return p.getPosition(pt).add(-Math.cos(yaw) * 0.35, 1.95, -Math.sin(yaw) * 0.35);
    }

    private static void drawWeb(VertexConsumer vc, PoseStack.Pose pose, Vec3 a, Vec3 b, float time, boolean fancy) {
        line(vc, pose, a, b, 0.97F, 0.97F, 1.0F, 0.95F);

        Vec3 d = b.subtract(a);
        double len = d.length();
        if (fancy && len > 1.0) {
            Vec3 dn = d.scale(1.0 / len);
            Vec3 u = dn.cross(new Vec3(0, 1, 0));
            if (u.lengthSqr() < 1.0E-4) u = new Vec3(1, 0, 0);
            u = u.normalize();
            Vec3 w = dn.cross(u);
            for (int s = 0; s < 2; s++) {
                double phase = s * Math.PI + time * 0.15;
                Vec3 prev = a;
                for (int i = 1; i <= STRAND_SEGMENTS; i++) {
                    double t = i / (double) STRAND_SEGMENTS;
                    double amp = 0.07 * Math.sin(Math.PI * t);
                    double ang = t * len * 0.9 + phase;
                    Vec3 pt = a.add(d.scale(t)).add(u.scale(Math.cos(ang) * amp)).add(w.scale(Math.sin(ang) * amp));
                    line(vc, pose, prev, pt, 0.85F, 0.87F, 0.95F, 0.7F);
                    prev = pt;
                }
            }
        }

        // little web splat on the surface we are attached to
        double r = 0.32;
        line(vc, pose, b.add(-r, 0, 0), b.add(r, 0, 0), 0.97F, 0.97F, 1.0F, 0.8F);
        line(vc, pose, b.add(0, -r, 0), b.add(0, r, 0), 0.97F, 0.97F, 1.0F, 0.8F);
        line(vc, pose, b.add(0, 0, -r), b.add(0, 0, r), 0.97F, 0.97F, 1.0F, 0.8F);
    }

    private static void line(VertexConsumer vc, PoseStack.Pose pose, Vec3 p1, Vec3 p2,
                             float r, float g, float b, float a) {
        float nx = (float) (p2.x - p1.x), ny = (float) (p2.y - p1.y), nz = (float) (p2.z - p1.z);
        float l = Mth.sqrt(nx * nx + ny * ny + nz * nz);
        if (l < 1.0E-4F) return;
        nx /= l; ny /= l; nz /= l;
        vc.vertex(pose.pose(), (float) p1.x, (float) p1.y, (float) p1.z)
                .color(r, g, b, a).normal(pose.normal(), nx, ny, nz).endVertex();
        vc.vertex(pose.pose(), (float) p2.x, (float) p2.y, (float) p2.z)
                .color(r, g, b, a).normal(pose.normal(), nx, ny, nz).endVertex();
    }
}
