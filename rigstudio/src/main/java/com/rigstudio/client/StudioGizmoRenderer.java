package com.rigstudio.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Draws a subtle 3D RGB axis triad and ground reference ring around the active entity in Studio Mode.
 */
public final class StudioGizmoRenderer {
    private StudioGizmoRenderer() {
    }

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        int id = ClientRigManager.getStudioEntityId();
        if (id < 0 || !StudioCameraController.isActive()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Entity entity = mc.level.getEntity(id);
        if (entity == null) {
            return;
        }

        Vec3 cam = event.getCamera().getPosition();
        Vec3 pos = entity.getPosition(event.getPartialTick());
        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        ps.translate(pos.x - cam.x, pos.y - cam.y + 0.02D, pos.z - cam.z);

        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buf.getBuffer(RenderType.lines());
        Matrix4f mat = ps.last().pose();
        Matrix3f norm = ps.last().normal();

        // Ground ring
        float radius = Math.max(0.55F, entity.getBbWidth() * 0.85F);
        int segs = 32;
        for (int i = 0; i < segs; i++) {
            double a0 = (Math.PI * 2.0 * i) / segs;
            double a1 = (Math.PI * 2.0 * (i + 1)) / segs;
            line(vc, mat, norm,
                    (float) Math.cos(a0) * radius, 0.0F, (float) Math.sin(a0) * radius,
                    (float) Math.cos(a1) * radius, 0.0F, (float) Math.sin(a1) * radius,
                    0.96F, 0.72F, 0.22F, 0.85F);
        }

        // RGB axis triad at entity pivot height
        float cy = Math.max(0.45F, entity.getBbHeight() * 0.52F);
        float len = Math.max(0.75F, entity.getBbWidth() * 1.1F);
        line(vc, mat, norm, 0, cy, 0, len, cy, 0, 0.94F, 0.27F, 0.27F, 0.95F); // X red
        line(vc, mat, norm, 0, cy, 0, 0, cy + len, 0, 0.22F, 0.80F, 0.45F, 0.95F); // Y green
        line(vc, mat, norm, 0, cy, 0, 0, cy, len, 0.28F, 0.58F, 0.96F, 0.95F); // Z blue

        buf.endBatch(RenderType.lines());
        ps.popPose();
    }

    private static void line(VertexConsumer vc, Matrix4f mat, Matrix3f norm,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float r, float g, float b, float a) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float dz = z1 - z0;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-5F) {
            len = 1.0F;
        }
        float nx = dx / len;
        float ny = dy / len;
        float nz = dz / len;
        vc.vertex(mat, x0, y0, z0).color(r, g, b, a).normal(norm, nx, ny, nz).endVertex();
        vc.vertex(mat, x1, y1, z1).color(r, g, b, a).normal(norm, nx, ny, nz).endVertex();
    }
}
