package com.spatialmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.spatialmod.entity.SeveredChunkEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Renders the severed chunk as one rigid body rotating about its hinge. */
public class SeveredChunkRenderer extends EntityRenderer<SeveredChunkEntity> {
    private final BlockRenderDispatcher blocks;

    public SeveredChunkRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.blocks = ctx.getBlockRenderDispatcher();
    }

    @Override
    public void render(SeveredChunkEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        if (e.exposed.length == 0) return;
        float ang = Mth.lerp(pt, e.prevAngle, e.angle);
        Vec3 f = e.fVec();
        Vec3 a = e.aVec();
        ps.pushPose();
        // rotate about the hinge axis (Y x F): turns +Y toward the fall direction F
        ps.mulPose(new Quaternionf().rotationAxis(ang, (float) a.x, 0f, (float) a.z));
        for (int idx : e.exposed) {
            double u = e.ru[idx] + 0.5;
            double v = e.rv[idx] + 0.5;
            double aa = e.ra[idx] + 0.5;
            double cx = f.x * u + a.x * aa;
            double cz = f.z * u + a.z * aa;
            ps.pushPose();
            ps.translate(cx - 0.5, v - 0.5, cz - 0.5);
            blocks.renderSingleBlock(e.states[idx], ps, buf, light, OverlayTexture.NO_OVERLAY);
            ps.popPose();
        }
        ps.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(SeveredChunkEntity e) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
