package com.manhuntmod.client.render;

import com.manhuntmod.block.CarvedBlockEntity;
import com.manhuntmod.entity.CarvedFallingEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import org.joml.Quaternionf;

import java.util.List;

public class CarvedFallingRenderer extends EntityRenderer<CarvedFallingEntity> {
    public CarvedFallingRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(CarvedFallingEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        List<CarvedBlockEntity.RenderQuad> quads = e.getRenderQuads();
        if (quads.isEmpty()) return;

        ps.pushPose();
        ps.translate(0, 0.5, 0);
        float rx = Mth.lerp(pt, e.prevRotX, e.rotX);
        float rz = Mth.lerp(pt, e.prevRotZ, e.rotZ);
        ps.mulPose(new Quaternionf().rotationXYZ((float) Math.toRadians(rx), 0, (float) Math.toRadians(rz)));
        ps.translate(-0.5, -0.5, -0.5);

        CarvedBlockEntityRenderer.renderQuads(ps, buf, e.getOriginalState(), e.level(), e.blockPosition(), quads, light, OverlayTexture.NO_OVERLAY);
        ps.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(CarvedFallingEntity e) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
