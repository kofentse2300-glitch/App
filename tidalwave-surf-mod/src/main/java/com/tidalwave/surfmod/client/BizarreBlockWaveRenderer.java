package com.tidalwave.surfmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tidalwave.surfmod.entity.BizarreSurfboardEntity;
import com.tidalwave.surfmod.physics.BizarreBlockWaveEngine;
import com.tidalwave.surfmod.physics.OceanSurface;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.model.data.ModelData;

/**
 * Renders surrounding surface blocks rising, pitching, and rolling as animated
 * physical waves beneath the Bizarre Surfboard!
 */
public final class BizarreBlockWaveRenderer {

    private static final int RADIUS = 10;

    public static void renderBlockWaves(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        if (!(mc.player.getVehicle() instanceof BizarreSurfboardEntity board)) return;

        Vec3 cam = event.getCamera().getPosition();
        double time = OceanSurface.timeSeconds(mc.level, event.getPartialTick());

        BlockRenderDispatcher dispatcher = mc.getBlockRenderer();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        PoseStack poseStack = event.getPoseStack();

        int cx = (int) Math.floor(board.getX());
        int cz = (int) Math.floor(board.getZ());
        int cy = (int) Math.floor(board.getY());

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        RandomSource random = RandomSource.create();

        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                double distSq = dx * dx + dz * dz;
                if (distSq > RADIUS * RADIUS) continue;

                int bx = cx + dx;
                int bz = cz + dz;
                double topY = BizarreBlockWaveEngine.findSupportSurfaceY(mc.level, bx + 0.5, cy, bz + 0.5);
                if (Double.isNaN(topY)) continue;
                cursor.set(bx, (int) Math.floor(topY) - 1, bz);

                BlockState state = mc.level.getBlockState(cursor);
                if (state.isAir() || !state.getFluidState().isEmpty()) continue;

                var sample = BizarreBlockWaveEngine.sampleWithBase(topY, bx + 0.5, bz + 0.5, time);
                double falloff = 1.0 - (Math.sqrt(distSq) / RADIUS);
                double lift = sample.waveOffset() * falloff;
                if (Math.abs(lift) < 0.08) continue;

                poseStack.pushPose();
                poseStack.translate(bx - cam.x + 0.5, cursor.getY() - cam.y + lift + 0.5, bz - cam.z + 0.5);

                float tiltX = (float) Math.atan2(sample.normalZ(), sample.normalY()) * 32.0f * (float) falloff;
                float tiltZ = (float) -Math.atan2(sample.normalX(), sample.normalY()) * 32.0f * (float) falloff;
                poseStack.mulPose(Axis.XP.rotationDegrees(tiltX));
                poseStack.mulPose(Axis.ZP.rotationDegrees(tiltZ));
                poseStack.translate(-0.5, -0.5, -0.5);

                dispatcher.getModelRenderer().tesselateBlock(
                        mc.level,
                        dispatcher.getBlockModel(state),
                        state,
                        cursor,
                        poseStack,
                        buffers.getBuffer(RenderType.cutout()),
                        false,
                        random,
                        state.getSeed(cursor),
                        OverlayTexture.NO_OVERLAY,
                        ModelData.EMPTY,
                        RenderType.cutout()
                );

                poseStack.popPose();
            }
        }
        buffers.endBatch();
    }

    private BizarreBlockWaveRenderer() {}
}
