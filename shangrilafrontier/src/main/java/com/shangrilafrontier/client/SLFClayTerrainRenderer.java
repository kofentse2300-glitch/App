package com.shangrilafrontier.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.shangrilafrontier.ShangriLaFrontierMod;
import com.shangrilafrontier.core.SLFRegion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

@Mod.EventBusSubscriber(modid = ShangriLaFrontierMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class SLFClayTerrainRenderer {
    private static final int RADIUS = 18;
    private static final int STEP = 2;

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (!SLFClientState.clayTerrainEnabled) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        Vec3 cam = event.getCamera().getPosition();
        PoseStack ps = event.getPoseStack();

        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS) {
            renderSmoothClayBlanket(ps, cam, mc.level, mc.player.getBlockX(), mc.player.getBlockZ());
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            renderSlashRibbons(ps, cam, event.getPartialTick());
        }
    }

    private static void renderSmoothClayBlanket(PoseStack ps, Vec3 cam, Level level, int px, int pz) {
        int baseX = (px / STEP) * STEP;
        int baseZ = (pz / STEP) * STEP;
        int grid = (RADIUS * 2) / STEP + 1;
        float[][] rawH = new float[grid][grid];
        for (int ix = 0; ix < grid; ix++) {
            for (int iz = 0; iz < grid; iz++) {
                int wx = baseX + (ix - RADIUS / STEP) * STEP;
                int wz = baseZ + (iz - RADIUS / STEP) * STEP;
                rawH[ix][iz] = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wx, wz);
            }
        }
        float[][] h = new float[grid][grid];
        for (int ix = 0; ix < grid; ix++) {
            for (int iz = 0; iz < grid; iz++) {
                float sum = 0f, wSum = 0f;
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        int nx = ix + dx, nz = iz + dz;
                        if (nx >= 0 && nx < grid && nz >= 0 && nz < grid) {
                            float w = (dx == 0 && dz == 0) ? 4f : ((dx == 0 || dz == 0) ? 2f : 1f);
                            if (Math.abs(rawH[nx][nz] - rawH[ix][iz]) <= 4.0f) {
                                sum += rawH[nx][nz] * w;
                                wSum += w;
                            }
                        }
                    }
                }
                h[ix][iz] = (wSum > 0f ? sum / wSum : rawH[ix][iz]) + 0.06f;
            }
        }

        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f m = ps.last().pose();
        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        for (int ix = 0; ix < grid - 1; ix++) {
            for (int iz = 0; iz < grid - 1; iz++) {
                float wx = baseX + (ix - RADIUS / STEP) * STEP;
                float wz = baseZ + (iz - RADIUS / STEP) * STEP;
                float y00 = h[ix][iz];
                float y10 = h[ix + 1][iz];
                float y11 = h[ix + 1][iz + 1];
                float y01 = h[ix][iz + 1];
                float maxDiff = Math.max(Math.max(Math.abs(y10 - y00), Math.abs(y11 - y00)), Math.abs(y01 - y00));
                if (maxDiff > 3.2f) continue;

                float dist = (float) Math.hypot(wx - px, wz - pz);
                float edgeFade = Math.max(0f, Math.min(1f, 1f - (dist - (RADIUS - 6f)) / 6f));
                if (edgeFade <= 0.02f) continue;

                SLFRegion reg = SLFRegion.at(wx, wz);
                int c0 = reg.primaryClayRgb;
                int c1 = reg.accentClayRgb;
                float t = 0.5f + 0.5f * (float) Math.sin(wx * 0.17 + wz * 0.13);
                float slopeShade = Math.max(0.75f, Math.min(1.12f, 0.96f + (y00 - y11) * 0.09f));
                int r = Math.min(255, (int) ((((c0 >> 16) & 255) * (1 - t) + ((c1 >> 16) & 255) * t) * slopeShade));
                int g = Math.min(255, (int) ((((c0 >> 8) & 255) * (1 - t) + ((c1 >> 8) & 255) * t) * slopeShade));
                int b = Math.min(255, (int) (((c0 & 255) * (1 - t) + (c1 & 255) * t) * slopeShade));
                int a = (int) (135f * edgeFade);

                SLFMeshLib.quadColor(buf, m,
                    wx, y00, wz,
                    wx + STEP, y10, wz,
                    wx + STEP, y11, wz + STEP,
                    wx, y01, wz + STEP,
                    r, g, b, a);
            }
        }
        tess.end();
        ps.popPose();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void renderSlashRibbons(PoseStack ps, Vec3 cam, float partialTick) {
        if (SLFClientState.RIBBONS.isEmpty()) return;
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f m = ps.last().pose();
        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        for (SLFClientState.SlashRibbon sr : SLFClientState.RIBBONS) {
            float p = (sr.age + partialTick) / sr.maxAge;
            float rad = (1.1f + p * 2.2f) * sr.scale;
            int a = (int) ((1f - p) * 210f);
            int r = (sr.color >> 16) & 255;
            int g = (sr.color >> 8) & 255;
            int b = sr.color & 255;
            int segs = 14;
            for (int i = 0; i < segs; i++) {
                float a0 = sr.angleOffset - 1.1f + 2.2f * i / segs;
                float a1 = sr.angleOffset - 1.1f + 2.2f * (i + 1) / segs;
                float w = (float) Math.sin((i + 0.5) / segs * Math.PI) * 0.42f * sr.scale;
                float x0 = (float) (sr.x + Math.cos(a0) * rad), z0 = (float) (sr.z + Math.sin(a0) * rad);
                float x1 = (float) (sr.x + Math.cos(a1) * rad), z1 = (float) (sr.z + Math.sin(a1) * rad);
                float ox0 = (float) (sr.x + Math.cos(a0) * (rad + w)), oz0 = (float) (sr.z + Math.sin(a0) * (rad + w));
                float ox1 = (float) (sr.x + Math.cos(a1) * (rad + w)), oz1 = (float) (sr.z + Math.sin(a1) * (rad + w));
                SLFMeshLib.quadColor(buf, m, x0, (float) sr.y + 0.1f, z0, ox0, (float) sr.y + 0.25f, oz0, ox1, (float) sr.y - 0.15f, oz1, x1, (float) sr.y, z1, r, g, b, a);
            }
        }
        tess.end();
        ps.popPose();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private SLFClayTerrainRenderer() {}
}
