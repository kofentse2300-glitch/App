package com.tacticalarmory.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tacticalarmory.TacticalArmoryMod;
import com.tacticalarmory.destruction.BlockDentRecord;
import com.tacticalarmory.destruction.ClientDentCache;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.Map;

public final class DentOverlayRenderer {
    private static final ResourceLocation TEX_CRATER = new ResourceLocation(TacticalArmoryMod.MOD_ID, "textures/entity/dent_crater.png");

    public static void renderDents(PoseStack ps, MultiBufferSource buf, Vec3 camPos) {
        if (ClientDentCache.all().isEmpty()) return;
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucent(TEX_CRATER));
        int light = LightTexture.pack(10, 10);

        for (Map.Entry<BlockPos, BlockDentRecord> entry : ClientDentCache.all().entrySet()) {
            BlockPos pos = entry.getKey();
            if (pos.distToCenterSqr(camPos.x, camPos.y, camPos.z) > 64.0 * 64.0) continue;

            ps.pushPose();
            ps.translate(pos.getX() - camPos.x, pos.getY() - camPos.y, pos.getZ() - camPos.z);
            for (BlockDentRecord.Crater c : entry.getValue().craters) {
                Direction face = Direction.values()[Math.max(0, Math.min(5, c.faceOrdinal))];
                drawCraterOnFace(ps, vc, light, face, c.u, c.v, c.radius * 0.55F);
            }
            ps.popPose();
        }
    }

    private static void drawCraterOnFace(PoseStack ps, VertexConsumer vc, int light,
                                         Direction face, float u, float v, float r) {
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        int ov = OverlayTexture.NO_OVERLAY;
        float eps = 0.006F;

        switch (face) {
            case NORTH -> {
                float z = -eps;
                q(vc, m, n, light, ov, u+r, v-r, z, u-r, v-r, z, u-r, v+r, z, u+r, v+r, z, 0,0,-1);
            }
            case SOUTH -> {
                float z = 1.0F + eps;
                q(vc, m, n, light, ov, u-r, v-r, z, u+r, v-r, z, u+r, v+r, z, u-r, v+r, z, 0,0,1);
            }
            case WEST -> {
                float x = -eps;
                q(vc, m, n, light, ov, x, v-r, u-r, x, v-r, u+r, x, v+r, u+r, x, v+r, u-r, -1,0,0);
            }
            case EAST -> {
                float x = 1.0F + eps;
                q(vc, m, n, light, ov, x, v-r, u+r, x, v-r, u-r, x, v+r, u-r, x, v+r, u+r, 1,0,0);
            }
            case UP -> {
                float y = 1.0F + eps;
                q(vc, m, n, light, ov, u-r, y, v+r, u+r, y, v+r, u+r, y, v-r, u-r, y, v-r, 0,1,0);
            }
            case DOWN -> {
                float y = -eps;
                q(vc, m, n, light, ov, u-r, y, v-r, u+r, y, v-r, u+r, y, v+r, u-r, y, v+r, 0,-1,0);
            }
        }
    }

    private static void q(VertexConsumer vc, Matrix4f m, Matrix3f n, int light, int ov,
                          float x0, float y0, float z0, float x1, float y1, float z1,
                          float x2, float y2, float z2, float x3, float y3, float z3,
                          float nx, float ny, float nz) {
        vc.vertex(m, x0,y0,z0).color(255,255,255,235).uv(0,1).overlayCoords(ov).uv2(light).normal(n, nx,ny,nz).endVertex();
        vc.vertex(m, x1,y1,z1).color(255,255,255,235).uv(1,1).overlayCoords(ov).uv2(light).normal(n, nx,ny,nz).endVertex();
        vc.vertex(m, x2,y2,z2).color(255,255,255,235).uv(1,0).overlayCoords(ov).uv2(light).normal(n, nx,ny,nz).endVertex();
        vc.vertex(m, x3,y3,z3).color(255,255,255,235).uv(0,0).overlayCoords(ov).uv2(light).normal(n, nx,ny,nz).endVertex();
    }

    private DentOverlayRenderer() {}
}
