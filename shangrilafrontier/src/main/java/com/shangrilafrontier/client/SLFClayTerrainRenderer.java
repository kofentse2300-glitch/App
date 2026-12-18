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

/**
 * Opaque, UV-textured sculpted clay terrain shell wrapping the Minecraft ground in seamless
 * painted biome textures, slope-based cliff rock strata, anime cel shading, and 3D curved
 * grass tufts / wildflowers so terrain reads like a handcrafted Shangri-La Frontier world.
 */
@Mod.EventBusSubscriber(modid = ShangriLaFrontierMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class SLFClayTerrainRenderer {
    private static final int RADIUS = 34;
    private static final int STEP = 2;

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (!SLFClientState.clayTerrainEnabled) return;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        renderTexturedClayTerrain(event.getPoseStack(), event.getCamera().getPosition(),
            mc.level, mc.player.getBlockX(), mc.player.getBlockZ(), event.getPartialTick());
    }

    private static int regionTile(SLFRegion reg) {
        return switch (reg) {
            case FIRSTIA -> 0;
            case RAMPANT_FOREST -> 1;
            case SECONDIL_MARSH -> 2;
            case THIRDREMA -> 3;
            case RABITUZA -> 4;
            case WORLDS_GRAVEYARD -> 5;
        };
    }

    private static void renderTexturedClayTerrain(PoseStack ps, Vec3 cam, Level level,
                                                  int px, int pz, float partialTick) {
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

        // Smooth bilateral filter + subtle organic clay roll wave
        float[][] h = new float[grid][grid];
        for (int ix = 0; ix < grid; ix++) {
            for (int iz = 0; iz < grid; iz++) {
                int wx = baseX + (ix - RADIUS / STEP) * STEP;
                int wz = baseZ + (iz - RADIUS / STEP) * STEP;
                float sum = 0f, wSum = 0f;
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        int nx = ix + dx, nz = iz + dz;
                        if (nx >= 0 && nx < grid && nz >= 0 && nz < grid) {
                            float w = (dx == 0 && dz == 0) ? 4f : ((dx == 0 || dz == 0) ? 2f : 1f);
                            if (Math.abs(rawH[nx][nz] - rawH[ix][iz]) <= 3.5f) {
                                sum += rawH[nx][nz] * w;
                                wSum += w;
                            }
                        }
                    }
                }
                float wave = (float) (Math.sin(wx * 0.14) * Math.cos(wz * 0.14)) * 0.08f;
                h[ix][iz] = (wSum > 0f ? sum / wSum : rawH[ix][iz]) + 0.05f + wave;
            }
        }

        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, SLFMeshLib.TERRAIN_ATLAS_TEX);

        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f m = ps.last().pose();

        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        // Compute light tint from time of day so night feels atmospheric & Lycagon ambush is moody
        float dayTime = (level.getDayTime() % 24000L);
        float nightFactor = (dayTime > 12500f && dayTime < 23000f) ? 0.56f : 1.0f;

        for (int ix = 0; ix < grid - 1; ix++) {
            for (int iz = 0; iz < grid - 1; iz++) {
                float wx = baseX + (ix - RADIUS / STEP) * STEP;
                float wz = baseZ + (iz - RADIUS / STEP) * STEP;
                float y00 = h[ix][iz];
                float y10 = h[ix + 1][iz];
                float y11 = h[ix + 1][iz + 1];
                float y01 = h[ix][iz + 1];
                float maxDiff = Math.max(Math.max(Math.abs(y10 - y00), Math.abs(y11 - y00)), Math.abs(y01 - y00));
                if (maxDiff > 4.2f) continue;

                float dist = (float) Math.hypot(wx - px, wz - pz);
                float edgeFade = Math.max(0f, Math.min(1f, 1f - (dist - (RADIUS - 7f)) / 7f));
                if (edgeFade <= 0.05f) continue;

                // Select tile inside 4x2 terrain atlas (each tile = 0.25 U x 0.5 V)
                int tile;
                if (maxDiff > 1.8f) {
                    tile = 6; // cliff rock strata on steeper slopes
                } else {
                    SLFRegion reg = SLFRegion.at(wx, wz);
                    // Courtyard path rings near Firstia center
                    if (reg == SLFRegion.FIRSTIA && Math.hypot(wx - reg.centerX, wz - reg.centerZ) < 7.5f) {
                        tile = 7;
                    } else {
                        tile = regionTile(reg);
                    }
                }
                int tx = tile % 4;
                int ty = tile / 4;
                float pad = 0.005f;
                float u0 = tx * 0.25f + pad;
                float u1 = (tx + 1) * 0.25f - pad;
                float v0 = ty * 0.50f + pad;
                float v1 = (ty + 1) * 0.50f - pad;

                // Cel-shaded slope lighting + ambient occlusion crease darkening
                float slopeX = (y10 - y00) + (y11 - y01);
                float slopeZ = (y01 - y00) + (y11 - y10);
                float sunDot = (-slopeX * 0.35f - slopeZ * 0.25f + 1.4f) / 1.8f;
                float cel = sunDot > 0.85f ? 1.06f : (sunDot > 0.62f ? 0.92f : 0.72f);
                float ao = Math.max(0.75f, 1.0f - maxDiff * 0.06f);
                float shade = Math.min(1.1f, cel * ao * nightFactor);

                int r = (int) (255 * Math.min(1f, shade));
                int g = (int) (255 * Math.min(1f, shade));
                int b = (int) (255 * Math.min(1f, shade * (nightFactor < 0.8f ? 1.15f : 1.0f)));
                int a = (int) (235f * edgeFade);

                SLFMeshLib.quadTexColor(buf, m,
                    wx, y00, wz, u0, v0,
                    wx + STEP, y10, wz, u1, v0,
                    wx + STEP, y11, wz + STEP, u1, v1,
                    wx, y01, wz + STEP, u0, v1,
                    r, g, b, a);
            }
        }
        tess.end();

        // Pass 2: 3D swaying anime grass blades & wildflowers on gentle sculpted terrain
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float sway = (float) Math.sin((level.getGameTime() + partialTick) * 0.08f) * 0.14f;
        for (int ix = 1; ix < grid - 1; ix++) {
            for (int iz = 1; iz < grid - 1; iz++) {
                float wx = baseX + (ix - RADIUS / STEP) * STEP;
                float wz = baseZ + (iz - RADIUS / STEP) * STEP;
                float dist = (float) Math.hypot(wx - px, wz - pz);
                if (dist > 22f) continue;
                int hash = ((int) wx * 73856093) ^ ((int) wz * 19349663);
                if ((hash & 3) != 0) continue; // sparse natural clusters
                SLFRegion reg = SLFRegion.at(wx, wz);
                if (reg == SLFRegion.WORLDS_GRAVEYARD || reg == SLFRegion.THIRDREMA) continue;
                float gy = h[ix][iz];
                float offX = ((hash >> 3) & 7) * 0.18f;
                float offZ = ((hash >> 6) & 7) * 0.18f;
                float bx = wx + offX, bz = wz + offZ;
                float tall = 0.42f + ((hash >> 9) & 3) * 0.12f;
                float bladeW = 0.09f;
                int gr = (reg == SLFRegion.RABITUZA) ? 245 : (reg == SLFRegion.SECONDIL_MARSH ? 104 : 112);
                int gg = (reg == SLFRegion.RABITUZA) ? 188 : (reg == SLFRegion.SECONDIL_MARSH ? 132 : 186);
                int gb = (reg == SLFRegion.RABITUZA) ? 208 : (reg == SLFRegion.SECONDIL_MARSH ? 92 : 94);
                int a = (int) (220f * Math.max(0.1f, 1f - dist / 24f));
                float sw = sway + (float) Math.sin(bx * 0.4f + bz * 0.3f) * 0.06f;
                // Crossed curved tufts
                SLFMeshLib.quadColor(buf, m,
                    bx - bladeW, gy, bz, bx + bladeW, gy, bz,
                    bx + bladeW * 0.3f + sw, gy + tall, bz, bx - bladeW * 0.3f + sw, gy + tall, bz,
                    gr, gg, gb, a);
                SLFMeshLib.quadColor(buf, m,
                    bx, gy, bz - bladeW, bx, gy, bz + bladeW,
                    bx + sw, gy + tall, bz + bladeW * 0.3f, bx + sw, gy + tall, bz - bladeW * 0.3f,
                    gr + 20 > 255 ? 255 : gr + 20, gg + 20 > 255 ? 255 : gg + 20, gb + 12 > 255 ? 255 : gb + 12, a);
                // Tiny blossom tip on 1 in 4 tufts
                if (((hash >> 11) & 3) == 0) {
                    int fr = 255, fg = (reg == SLFRegion.FIRSTIA ? 246 : 210), fb = (reg == SLFRegion.FIRSTIA ? 196 : 230);
                    SLFMeshLib.quadColor(buf, m,
                        bx - 0.12f + sw, gy + tall, bz - 0.12f,
                        bx + 0.12f + sw, gy + tall, bz - 0.12f,
                        bx + 0.12f + sw, gy + tall + 0.14f, bz + 0.12f,
                        bx - 0.12f + sw, gy + tall + 0.14f, bz + 0.12f,
                        fr, fg, fb, a);
                }
            }
        }
        tess.end();

        ps.popPose();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private SLFClayTerrainRenderer() {}
}
