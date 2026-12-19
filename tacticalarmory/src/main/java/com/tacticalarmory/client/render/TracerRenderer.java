package com.tacticalarmory.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

public final class TracerRenderer {
    private static class Tracer {
        final Vec3 start;
        final Vec3 end;
        int lifeTicks;

        Tracer(Vec3 start, Vec3 end, int lifeTicks) {
            this.start = start;
            this.end = end;
            this.lifeTicks = lifeTicks;
        }
    }

    private static final List<Tracer> TRACERS = new ArrayList<>();

    public static void addTracer(Vec3 start, Vec3 end) {
        synchronized (TRACERS) {
            if (TRACERS.size() > 64) TRACERS.remove(0);
            TRACERS.add(new Tracer(start, end, 4));
        }
    }

    public static void tick() {
        synchronized (TRACERS) {
            TRACERS.removeIf(t -> --t.lifeTicks <= 0);
        }
    }

    public static void render(PoseStack ps, MultiBufferSource buf, Vec3 camPos) {
        List<Tracer> snapshot;
        synchronized (TRACERS) {
            if (TRACERS.isEmpty()) return;
            snapshot = new ArrayList<>(TRACERS);
        }

        VertexConsumer vc = buf.getBuffer(RenderType.lines());
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();

        for (Tracer t : snapshot) {
            float alpha = Math.max(0.15F, t.lifeTicks / 4.0F);
            Vec3 s = t.start.subtract(camPos);
            Vec3 e = t.end.subtract(camPos);
            Vec3 dir = e.subtract(s).normalize();
            vc.vertex(m, (float) s.x, (float) s.y, (float) s.z)
                    .color(1.0F, 0.85F, 0.45F, alpha * 0.65F)
                    .normal(n, (float) dir.x, (float) dir.y, (float) dir.z).endVertex();
            vc.vertex(m, (float) e.x, (float) e.y, (float) e.z)
                    .color(1.0F, 0.96F, 0.72F, alpha)
                    .normal(n, (float) dir.x, (float) dir.y, (float) dir.z).endVertex();
        }
    }

    private TracerRenderer() {}
}
