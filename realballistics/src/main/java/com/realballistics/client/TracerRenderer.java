package com.realballistics.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.realballistics.client.hud.GunHudOverlay;
import com.realballistics.client.shader.RBShaderLoader;
import com.realballistics.network.MuzzleFxPacket;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class TracerRenderer {
    private static final DustParticleOptions BLOOD_DUST =
            new DustParticleOptions(new Vector3f(0.68f, 0.04f, 0.04f), 0.9f);

    private static class Tracer {
        final Vec3 start;
        final Vec3 end;
        final boolean isEntityHit;
        int lifeTicks;

        Tracer(Vec3 start, Vec3 end, boolean isEntityHit, int lifeTicks) {
            this.start = start;
            this.end = end;
            this.isEntityHit = isEntityHit;
            this.lifeTicks = lifeTicks;
        }
    }

    private static final List<Tracer> TRACERS = new CopyOnWriteArrayList<>();

    private TracerRenderer() {}

    public static void onMuzzleFx(MuzzleFxPacket msg) {
        TRACERS.add(new Tracer(msg.start, msg.end, msg.hitEntity, 4));
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            if (msg.hitEntity) {
                if (!msg.hitZoneLabel.isEmpty()) {
                    GunHudOverlay.triggerHitMarker(msg.hitZoneLabel);
                }
                for (int i = 0; i < 6; i++) {
                    mc.level.addParticle(BLOOD_DUST,
                            msg.end.x + (mc.level.random.nextDouble() - 0.5) * 0.18,
                            msg.end.y + (mc.level.random.nextDouble() - 0.5) * 0.18,
                            msg.end.z + (mc.level.random.nextDouble() - 0.5) * 0.18,
                            0, 0.03, 0);
                }
            } else if (msg.hitBlock) {
                for (int i = 0; i < 5; i++) {
                    mc.level.addParticle(ParticleTypes.SMOKE,
                            msg.end.x + msg.face.getStepX() * 0.04,
                            msg.end.y + msg.face.getStepY() * 0.04,
                            msg.end.z + msg.face.getStepZ() * 0.04,
                            (mc.level.random.nextDouble() - 0.5) * 0.06,
                            0.04,
                            (mc.level.random.nextDouble() - 0.5) * 0.06);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            renderTracers(event);
            BlockDentRenderer.renderDents(event);
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            // Apply lightweight custom post-processing shader AFTER world, BEFORE 2D HUD!
            RBShaderLoader.renderPostEffect(event.getPartialTick());
        }
    }

    private static void renderTracers(RenderLevelStageEvent event) {
        if (TRACERS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        Camera cam = event.getCamera();
        Vec3 camPos = cam.getPosition();
        PoseStack pose = event.getPoseStack();
        var buffer = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffer.getBuffer(RenderType.lines());

        pose.pushPose();
        pose.translate(-camPos.x, -camPos.y, -camPos.z);
        Matrix4f m = pose.last().pose();

        Iterator<Tracer> it = TRACERS.iterator();
        while (it.hasNext()) {
            Tracer t = it.next();
            float alpha = Math.max(0.0f, t.lifeTicks / 4.0f);
            float r = t.isEntityHit ? 1.0f : 1.0f;
            float g = t.isEntityHit ? 0.35f : 0.86f;
            float b = t.isEntityHit ? 0.25f : 0.42f;
            Vec3 d = t.end.subtract(t.start).normalize();
            vc.vertex(m, (float) t.start.x, (float) t.start.y, (float) t.start.z)
                    .color(r, g, b, alpha * 0.9f)
                    .normal((float) d.x, (float) d.y, (float) d.z)
                    .endVertex();
            vc.vertex(m, (float) t.end.x, (float) t.end.y, (float) t.end.z)
                    .color(1.0f, 0.95f, 0.72f, alpha)
                    .normal((float) d.x, (float) d.y, (float) d.z)
                    .endVertex();
            t.lifeTicks--;
            if (t.lifeTicks <= 0) {
                TRACERS.remove(t);
            }
        }

        pose.popPose();
        buffer.endBatch(RenderType.lines());
    }
}
