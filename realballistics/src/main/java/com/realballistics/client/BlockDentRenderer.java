package com.realballistics.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.realballistics.RealBallistics;
import com.realballistics.physics.BlockDentData;
import com.realballistics.physics.BlockDentManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.Map;

/**
 * Renders bullet dent craters and fracture cracks on dented block faces in a single batched pass.
 */
public final class BlockDentRenderer {
    private static final ResourceLocation DENT_TEX =
            new ResourceLocation(RealBallistics.MOD_ID, "textures/misc/bullet_dent.png");
    private static final float OFFSET = 0.006f;

    private BlockDentRenderer() {}

    public static void renderDents(RenderLevelStageEvent event) {
        Map<BlockPos, BlockDentData> dents = BlockDentManager.getClientDents();
        if (dents.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        Vec3 camPos = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        var buffer = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucent(DENT_TEX));

        pose.pushPose();
        pose.translate(-camPos.x, -camPos.y, -camPos.z);

        for (Map.Entry<BlockPos, BlockDentData> entry : dents.entrySet()) {
            BlockPos pos = entry.getKey();
            if (pos.distToCenterSqr(camPos.x, camPos.y, camPos.z) > 64.0 * 64.0) continue;

            BlockDentData data = entry.getValue();
            int bx = pos.getX(), by = pos.getY(), bz = pos.getZ();
            int alpha = Math.min(255, 165 + (100 - data.integrity));

            pose.pushPose();
            pose.translate(bx, by, bz);
            Matrix4f m = pose.last().pose();
            Matrix3f n = pose.last().normal();

            for (BlockDentData.Crater c : data.craters) {
                float u = c.u();
                float v = c.v();
                float s = c.scale();
                float minU = u - s, maxU = u + s;
                float minV = v - s, maxV = v + s;

                switch (c.face()) {
                    case NORTH -> quad(vc, m, n,
                            minU, maxV, -OFFSET, maxU, maxV, -OFFSET,
                            maxU, minV, -OFFSET, minU, minV, -OFFSET,
                            0, 0, -1, alpha);
                    case SOUTH -> quad(vc, m, n,
                            maxU, maxV, 1 + OFFSET, minU, maxV, 1 + OFFSET,
                            minU, minV, 1 + OFFSET, maxU, minV, 1 + OFFSET,
                            0, 0, 1, alpha);
                    case WEST -> quad(vc, m, n,
                            -OFFSET, maxV, maxU, -OFFSET, maxV, minU,
                            -OFFSET, minV, minU, -OFFSET, minV, maxU,
                            -1, 0, 0, alpha);
                    case EAST -> quad(vc, m, n,
                            1 + OFFSET, maxV, minU, 1 + OFFSET, maxV, maxU,
                            1 + OFFSET, minV, maxU, 1 + OFFSET, minV, minU,
                            1, 0, 0, alpha);
                    case UP -> quad(vc, m, n,
                            minU, 1 + OFFSET, minV, minU, 1 + OFFSET, maxV,
                            maxU, 1 + OFFSET, maxV, maxU, 1 + OFFSET, minV,
                            0, 1, 0, alpha);
                    case DOWN -> quad(vc, m, n,
                            minU, -OFFSET, maxV, minU, -OFFSET, minV,
                            maxU, -OFFSET, minV, maxU, -OFFSET, maxV,
                            0, -1, 0, alpha);
                }
            }
            pose.popPose();
        }

        pose.popPose();
        buffer.endBatch(RenderType.entityTranslucent(DENT_TEX));
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f n,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             float x4, float y4, float z4,
                             float nx, float ny, float nz, int alpha) {
        int light = 0x00C000C0;
        vc.vertex(m, x1, y1, z1).color(255, 255, 255, alpha).uv(0, 0).overlayCoords(0).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x2, y2, z2).color(255, 255, 255, alpha).uv(1, 0).overlayCoords(0).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x3, y3, z3).color(255, 255, 255, alpha).uv(1, 1).overlayCoords(0).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x4, y4, z4).color(255, 255, 255, alpha).uv(0, 1).overlayCoords(0).uv2(light).normal(n, nx, ny, nz).endVertex();
    }
}
