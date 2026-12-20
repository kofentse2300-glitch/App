package com.abyssalvoyage.client.render;

import com.abyssalvoyage.entity.DeepseaBobberEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.UUID;

public class DeepseaBobberRenderer extends EntityRenderer<DeepseaBobberEntity> {
    private static final ResourceLocation TEX = new ResourceLocation("minecraft", "textures/block/white_concrete.png");

    public DeepseaBobberRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.22f;
    }

    @Override
    public void render(DeepseaBobberEntity entity, float yaw, float partialTick, PoseStack ps, MultiBufferSource buf, int light) {
        // 1. Curved 16-segment catenary fishing line to synced owner
        UUID ownerId = entity.getOwnerId();
        Player owner = ownerId == null ? null : entity.level().getPlayerByUUID(ownerId);
        if (owner != null) {
            VertexConsumer line = buf.getBuffer(RenderType.lines());
            double yawRad = Math.toRadians(owner.yBodyRot);
            Vec3 handOffset = new Vec3(-Math.cos(yawRad) * 0.36, -0.32, -Math.sin(yawRad) * 0.36);
            Vec3 end = owner.getEyePosition(partialTick).add(handOffset).subtract(entity.position());
            Matrix4f mat = ps.last().pose();
            int segs = 16;
            double sag = entity.isBiting() ? 0.08 : 0.42;
            for (int i = 0; i < segs; i++) {
                float t0 = i / (float) segs;
                float t1 = (i + 1) / (float) segs;
                double s0 = Math.sin(t0 * Math.PI) * sag;
                double s1 = Math.sin(t1 * Math.PI) * sag;
                float x0 = (float) (end.x * t0), y0 = (float) (0.28 + end.y * t0 - s0), z0 = (float) (end.z * t0);
                float x1 = (float) (end.x * t1), y1 = (float) (0.28 + end.y * t1 - s1), z1 = (float) (end.z * t1);
                line.vertex(mat, x0, y0, z0).color(225, 245, 255, 255).normal(0, 1, 0).endVertex();
                line.vertex(mat, x1, y1, z1).color(225, 245, 255, 255).normal(0, 1, 0).endVertex();
            }
        }

        // 2. Solid 3D red-and-white deepsea bobber with brass top pin
        ps.pushPose();
        if (entity.isBiting()) {
            ps.translate(0.0, -0.10, 0.0);
        }
        VertexConsumer solid = buf.getBuffer(RenderType.entitySolid(TEX));
        Matrix4f pose = ps.last().pose();
        Matrix3f norm = ps.last().normal();
        drawBox(solid, pose, norm, light, -0.14f, 0.0f, -0.14f, 0.14f, 0.14f, 0.14f, 245, 248, 255);
        drawBox(solid, pose, norm, light, -0.15f, 0.13f, -0.15f, 0.15f, 0.27f, 0.15f, 232, 48, 48);
        drawBox(solid, pose, norm, light, -0.04f, 0.27f, -0.04f, 0.04f, 0.42f, 0.04f, 250, 204, 21);
        ps.popPose();
        super.render(entity, yaw, partialTick, ps, buf, light);
    }

    static void drawBox(VertexConsumer vc, Matrix4f pose, Matrix3f norm, int light,
                        float x0, float y0, float z0, float x1, float y1, float z1,
                        int r, int g, int b) {
        int a = 255;
        // +Y
        quad(vc, pose, norm, light, x0,y1,z0, x0,y1,z1, x1,y1,z1, x1,y1,z0, 0,1,0, r,g,b,a);
        // -Y
        quad(vc, pose, norm, light, x0,y0,z1, x0,y0,z0, x1,y0,z0, x1,y0,z1, 0,-1,0, (int)(r*0.7),(int)(g*0.7),(int)(b*0.7),a);
        // +Z
        quad(vc, pose, norm, light, x0,y0,z1, x1,y0,z1, x1,y1,z1, x0,y1,z1, 0,0,1, (int)(r*0.9),(int)(g*0.9),(int)(b*0.9),a);
        // -Z
        quad(vc, pose, norm, light, x1,y0,z0, x0,y0,z0, x0,y1,z0, x1,y1,z0, 0,0,-1, (int)(r*0.85),(int)(g*0.85),(int)(b*0.85),a);
        // +X
        quad(vc, pose, norm, light, x1,y0,z1, x1,y0,z0, x1,y1,z0, x1,y1,z1, 1,0,0, (int)(r*0.82),(int)(g*0.82),(int)(b*0.82),a);
        // -X
        quad(vc, pose, norm, light, x0,y0,z0, x0,y0,z1, x0,y1,z1, x0,y1,z0, -1,0,0, (int)(r*0.82),(int)(g*0.82),(int)(b*0.82),a);
    }

    private static void quad(VertexConsumer vc, Matrix4f p, Matrix3f n, int light,
                             float ax,float ay,float az, float bx,float by,float bz,
                             float cx,float cy,float cz, float dx,float dy,float dz,
                             float nx,float ny,float nz, int r,int g,int b,int a) {
        vc.vertex(p, ax,ay,az).color(r,g,b,a).uv(0,0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx,ny,nz).endVertex();
        vc.vertex(p, bx,by,bz).color(r,g,b,a).uv(1,0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx,ny,nz).endVertex();
        vc.vertex(p, cx,cy,cz).color(r,g,b,a).uv(1,1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx,ny,nz).endVertex();
        vc.vertex(p, dx,dy,dz).color(r,g,b,a).uv(0,1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx,ny,nz).endVertex();
    }

    @Override public ResourceLocation getTextureLocation(DeepseaBobberEntity entity) { return TEX; }
}
