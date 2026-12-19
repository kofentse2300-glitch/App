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
    private static final RenderType CRATER_TYPE = RenderType.entityTranslucent(TEX_CRATER);

    public static void renderDents(PoseStack ps, MultiBufferSource buf, Vec3 camPos) {
        Map<BlockPos, BlockDentRecord> map = ClientDentCache.all();
        if (map.isEmpty()) return;

        VertexConsumer vc = buf.getBuffer(CRATER_TYPE);
        int light = LightTexture.pack(12, 12);

        for (Map.Entry<BlockPos, BlockDentRecord> entry : map.entrySet()) {
            BlockPos pos = entry.getKey();
            if (pos.distToCenterSqr(camPos.x, camPos.y, camPos.z) > 1600.0) continue; // 40-block cull for FPS

            ps.pushPose();
            ps.translate(pos.getX() - camPos.x, pos.getY() - camPos.y, pos.getZ() - camPos.z);
            for (BlockDentRecord.Crater c : entry.getValue().craters) {
                Direction face = Direction.values()[Math.max(0, Math.min(5, c.faceOrdinal))];
                drawCraterOnFace(ps, vc, light, face, c.u, c.v, c.radius * 0.52F);
            }
            ps.popPose();
        }
    }

    private static void drawCraterOnFace(PoseStack ps, VertexConsumer vc, int light,
                                         Direction face, float u, float v, float r) {
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        int ov = OverlayTexture.NO_OVERLAY;
        float eps = 0.012F; // Guaranteed above block face (no z-fighting!)

        switch (face) {
            case NORTH -> q(vc, m, n, light, ov, u+r,v-r,-eps, u-r,v-r,-eps, u-r,v+r,-eps, u+r,v+r,-eps, 0,0,-1);
            case SOUTH -> q(vc, m, n, light, ov, u-r,v-r,1+eps, u+r,v-r,1+eps, u+r,v+r,1+eps, u-r,v+r,1+eps, 0,0,1);
            case WEST  -> q(vc, m, n, light, ov, -eps,v-r,u-r, -eps,v-r,u+r, -eps,v+r,u+r, -eps,v+r,u-r, -1,0,0);
            case EAST  -> q(vc, m, n, light, ov, 1+eps,v-r,u+r, 1+eps,v-r,u-r, 1+eps,v+r,u-r, 1+eps,v+r,u+r, 1,0,0);
            case UP    -> q(vc, m, n, light, ov, u-r,1+eps,v+r, u+r,1+eps,v+r, u+r,1+eps,v-r, u-r,1+eps,v-r, 0,1,0);
            case DOWN  -> q(vc, m, n, light, ov, u-r,-eps,v-r, u+r,-eps,v-r, u+r,-eps,v+r, u-r,-eps,v+r, 0,-1,0);
        }
    }

    private static void q(VertexConsumer vc, Matrix4f m, Matrix3f n, int light, int ov,
                          float x0, float y0, float z0, float x1, float y1, float z1,
                          float x2, float y2, float z2, float x3, float y3, float z3,
                          float nx, float ny, float nz) {
        vc.vertex(m, x0,y0,z0).color(255,255,255,245).uv(0,1).overlayCoords(ov).uv2(light).normal(n, nx,ny,nz).endVertex();
        vc.vertex(m, x1,y1,z1).color(255,255,255,245).uv(1,1).overlayCoords(ov).uv2(light).normal(n, nx,ny,nz).endVertex();
        vc.vertex(m, x2,y2,z2).color(255,255,255,245).uv(1,0).overlayCoords(ov).uv2(light).normal(n, nx,ny,nz).endVertex();
        vc.vertex(m, x3,y3,z3).color(255,255,255,245).uv(0,0).overlayCoords(ov).uv2(light).normal(n, nx,ny,nz).endVertex();
    }

    private DentOverlayRenderer() {}
}
