package com.tidalwave.surfmod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.tidalwave.surfmod.entity.SurfboardEntity;
import com.tidalwave.surfmod.physics.OceanSurface;
import com.tidalwave.surfmod.physics.WaveSimulationEngine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * Draws the translucent swell mesh over the water around the rider. It uses the same water level,
 * shoaling and wave function as the board physics, so the board rides exactly what you see.
 */
public final class WaveSurfaceRenderer {

    private static final int GRID_RADIUS = 16;
    private static final int GRID_VERTS = GRID_RADIUS * 2 + 1;
    private static final int REFRESH_TICKS = 5;

    // column shoal cache: covers the grid plus a one-block margin for bilinear lookups
    private static final int COLS = GRID_RADIUS * 2 + 3;
    private static final double[][] COLUMN_SHOAL = new double[COLS][COLS];
    private static int cacheCx = Integer.MIN_VALUE, cacheCz = Integer.MIN_VALUE, cacheRefY = Integer.MIN_VALUE;
    private static long cacheStamp = Long.MIN_VALUE;

    private static final double[][] VX = new double[GRID_VERTS][GRID_VERTS];
    private static final double[][] VY = new double[GRID_VERTS][GRID_VERTS];
    private static final double[][] VZ = new double[GRID_VERTS][GRID_VERTS];
    private static final float[][] FOAM = new float[GRID_VERTS][GRID_VERTS];

    public static void renderOceanWaves(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;

        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (mc.player == null || level == null) return;
        if (!(mc.player.getVehicle() instanceof SurfboardEntity board)) return;

        double waterTop = OceanSurface.findWaterTopY(level, board.getX(), board.getY(), board.getZ());
        if (Double.isNaN(waterTop)) return;
        int refY = Mth.floor(waterTop - 0.01);
        int cx = Mth.floor(board.getX());
        int cz = Mth.floor(board.getZ());

        refreshShoalCache(level, cx, cz, refY);

        Vec3 cam = event.getCamera().getPosition();
        double time = OceanSurface.timeSeconds(level, event.getPartialTick());
        int originX = cx - GRID_RADIUS;
        int originZ = cz - GRID_RADIUS;

        for (int i = 0; i < GRID_VERTS; i++) {
            for (int j = 0; j < GRID_VERTS; j++) {
                double wx = originX + i;
                double wz = originZ + j;
                double shoal = OceanSurface.shoalAt(wx, wz, WaveSurfaceRenderer::cachedColumn);
                var s = WaveSimulationEngine.sampleWave(wx, wz, time, shoal);
                VX[i][j] = wx + s.dispX();
                VY[i][j] = waterTop + s.dispY();
                VZ[i][j] = wz + s.dispZ();
                FOAM[i][j] = (float) s.foamFactor();
            }
        }

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(-cam.x, -cam.y, -cam.z);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        Matrix4f mat = poseStack.last().pose();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
        for (int i = 0; i < GRID_VERTS - 1; i++) {
            for (int j = 0; j < GRID_VERTS - 1; j++) {
                // only draw over actual water, not over beaches and land
                probe.set(originX + i, refY, originZ + j);
                if (!level.getFluidState(probe).is(FluidTags.WATER)) continue;

                emit(buffer, mat, i, j, i, j);
                emit(buffer, mat, i + 1, j, i, j);
                emit(buffer, mat, i + 1, j + 1, i, j);
                emit(buffer, mat, i, j + 1, i, j);
            }
        }

        tesselator.end();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        poseStack.popPose();
    }

    private static void emit(BufferBuilder buf, Matrix4f mat, int i, int j, int cellI, int cellJ) {
        float foam = FOAM[i][j];
        float r = 0.06f + foam * 0.85f;
        float g = 0.48f + foam * 0.48f;
        float b = 0.72f + foam * 0.28f;
        float a = 0.52f + foam * 0.34f;
        // fade out towards the edge of the mesh so it doesn't end in a hard line
        double edge = Math.max(Math.abs(i - GRID_RADIUS), Math.abs(j - GRID_RADIUS)) / (double) GRID_RADIUS;
        a *= (float) Mth.clamp((1.0 - edge) * 4.0, 0.0, 1.0);
        buf.vertex(mat, (float) VX[i][j], (float) VY[i][j], (float) VZ[i][j]).color(r, g, b, a).endVertex();
    }

    private static void refreshShoalCache(ClientLevel level, int cx, int cz, int refY) {
        long stamp = level.getGameTime() / REFRESH_TICKS;
        if (stamp == cacheStamp && cx == cacheCx && cz == cacheCz && refY == cacheRefY) return;
        cacheStamp = stamp;
        cacheCx = cx;
        cacheCz = cz;
        cacheRefY = refY;
        int baseX = cx - GRID_RADIUS - 1;
        int baseZ = cz - GRID_RADIUS - 1;
        for (int i = 0; i < COLS; i++) {
            for (int j = 0; j < COLS; j++) {
                COLUMN_SHOAL[i][j] = OceanSurface.columnShoal(level, baseX + i, baseZ + j, refY);
            }
        }
    }

    private static double cachedColumn(int bx, int bz) {
        int i = bx - (cacheCx - GRID_RADIUS - 1);
        int j = bz - (cacheCz - GRID_RADIUS - 1);
        if (i < 0 || j < 0 || i >= COLS || j >= COLS) return 1.0;
        return COLUMN_SHOAL[i][j];
    }

    private WaveSurfaceRenderer() {}
}
