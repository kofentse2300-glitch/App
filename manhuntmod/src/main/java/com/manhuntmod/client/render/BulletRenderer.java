package com.manhuntmod.client.render;

import com.manhuntmod.ManhuntMod;
import com.manhuntmod.entity.BulletEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public class BulletRenderer extends EntityRenderer<BulletEntity> {
    private static final ResourceLocation TEX = new ResourceLocation(ManhuntMod.MODID, "textures/item/machine_gun_3d.png");

    public BulletRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(BulletEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        ps.pushPose();
        Vec3 v = e.getDeltaMovement();
        if (v.lengthSqr() > 1e-6) {
            Vec3 d = v.normalize();
            float yRot = (float) Math.atan2(d.x, d.z);
            float xRot = (float) -Math.asin(Math.max(-1.0, Math.min(1.0, d.y)));
            ps.mulPose(new Quaternionf().rotationY(yRot));
            ps.mulPose(new Quaternionf().rotationX(xRot));
        }
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucent(TEX));
        // Bright glowing AP-Explosive tracer slug
        BoxMeshHelper.drawBox(ps, vc, 0xF000F0, OverlayTexture.NO_OVERLAY, -0.45F, -0.45F, -2.5F, 0.45F, 0.45F, 2.5F, 0, 32, 32, 48, 1.0F, 0.85F, 0.35F, 0.95F);
        ps.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(BulletEntity e) {
        return TEX;
    }
}
