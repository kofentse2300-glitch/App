package com.realballistics.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.realballistics.physics.FallingStructureEntity;
import com.realballistics.physics.SettledDebrisEntity;
import com.realballistics.physics.StructureBlockEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.InventoryMenu;

import java.util.List;

/**
 * Renders both FallingStructureEntity and SettledDebrisEntity as a single rigid rotating assembly of blocks.
 */
public class StructureEntityRenderer<T extends Entity> extends EntityRenderer<T> {
    private final BlockRenderDispatcher blockRenderer;

    public StructureEntityRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.blockRenderer = Minecraft.getInstance().getBlockRenderer();
        this.shadowRadius = 0.0f;
    }

    @Override
    public void render(T entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int light) {
        List<StructureBlockEntry> blocks;
        float pitch, roll, yaw;

        if (entity instanceof FallingStructureEntity f) {
            blocks = f.blocks;
            pitch = Mth.lerp(partialTick, f.prevRotPitch, f.rotPitch);
            roll = Mth.lerp(partialTick, f.prevRotRoll, f.rotRoll);
            yaw = Mth.lerp(partialTick, f.prevRotYaw, f.rotYaw);
        } else if (entity instanceof SettledDebrisEntity s) {
            blocks = s.blocks;
            pitch = s.rotPitch;
            roll = s.rotRoll;
            yaw = s.rotYaw;
        } else {
            return;
        }

        if (blocks.isEmpty()) return;

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.mulPose(Axis.ZP.rotationDegrees(roll));

        for (StructureBlockEntry entry : blocks) {
            pose.pushPose();
            pose.translate(entry.relPos().getX() - 0.5, entry.relPos().getY() - 0.5, entry.relPos().getZ() - 0.5);
            blockRenderer.renderSingleBlock(entry.state(), pose, buffer, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }

        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
