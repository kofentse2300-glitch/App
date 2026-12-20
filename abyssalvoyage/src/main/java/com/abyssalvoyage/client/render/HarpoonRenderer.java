package com.abyssalvoyage.client.render;

import com.abyssalvoyage.entity.HarpoonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class HarpoonRenderer extends EntityRenderer<HarpoonEntity> {
    private static final ResourceLocation TEX = new ResourceLocation("minecraft", "textures/block/white_concrete.png");

    public HarpoonRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(HarpoonEntity entity, float yaw, float partialTick, PoseStack ps, MultiBufferSource buf, int light) {
        Entity owner = entity.getOwner();
        if (owner != null) {
            VertexConsumer line = buf.getBuffer(RenderType.lines());
            Vec3 end = owner.getEyePosition(partialTick).add(0, -0.35, 0).subtract(entity.position());
            Matrix4f mat = ps.last().pose();
            int segs = 12;
            for (int i = 0; i < segs; i++) {
                float t0 = i / (float) segs;
                float t1 = (i + 1) / (float) segs;
                float x0 = (float) (end.x * t0), y0 = (float) (end.y * t0), z0 = (float) (end.z * t0);
                float x1 = (float) (end.x * t1), y1 = (float) (end.y * t1), z1 = (float) (end.z * t1);
                line.vertex(mat, x0, y0, z0).color(214, 180, 122, 255).normal(0, 1, 0).endVertex();
                line.vertex(mat, x1, y1, z1).color(214, 180, 122, 255).normal(0, 1, 0).endVertex();
            }
        }
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-Mth.lerp(partialTick, entity.yRotO, entity.getYRot())));
        ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTick, entity.xRotO, entity.getXRot())));
        VertexConsumer vc = buf.getBuffer(RenderType.entitySolid(TEX));
        Matrix4f p = ps.last().pose();
        Matrix3f n = ps.last().normal();
        // Shaft + brass ring + barbed iron spearhead
        DeepseaBobberRenderer.drawBox(vc, p, n, light, -0.04f, -0.04f, -0.55f, 0.04f, 0.04f, 0.42f, 154, 165, 178);
        DeepseaBobberRenderer.drawBox(vc, p, n, light, -0.06f, -0.06f, -0.60f, 0.06f, 0.06f, -0.45f, 202, 148, 56);
        DeepseaBobberRenderer.drawBox(vc, p, n, light, -0.09f, -0.04f, 0.36f, 0.09f, 0.04f, 0.62f, 224, 236, 248);
        DeepseaBobberRenderer.drawBox(vc, p, n, light, -0.18f, -0.025f, 0.24f, 0.18f, 0.025f, 0.42f, 198, 214, 230);
        DeepseaBobberRenderer.drawBox(vc, p, n, light, -0.03f, -0.03f, 0.62f, 0.03f, 0.03f, 0.80f, 240, 248, 255);
        ps.popPose();
        super.render(entity, yaw, partialTick, ps, buf, light);
    }

    @Override public ResourceLocation getTextureLocation(HarpoonEntity entity) { return TEX; }
}
