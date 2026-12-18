package com.hastemod.client;

import com.hastemod.HasteMod;
import com.hastemod.core.HasteBiome;
import com.hastemod.core.HasteRunState;
import com.hastemod.world.ShardGenerator;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.List;

@Mod.EventBusSubscriber(modid = HasteMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class ClayTerrainRenderer {

    private static final ResourceLocation TEX_MEADOW_GRASS = new ResourceLocation(HasteMod.MODID, "textures/environment/meadow_grass.png");
    private static final ResourceLocation TEX_MEADOW_PATH = new ResourceLocation(HasteMod.MODID, "textures/environment/meadow_path.png");
    private static final ResourceLocation TEX_ASPHALT = new ResourceLocation(HasteMod.MODID, "textures/environment/asphalt_road.png");
    private static final ResourceLocation TEX_DESERT_SAND = new ResourceLocation(HasteMod.MODID, "textures/environment/desert_sand.png");
    private static final ResourceLocation TEX_VOLCANIC_ROCK = new ResourceLocation(HasteMod.MODID, "textures/environment/volcanic_rock.png");
    private static final ResourceLocation TEX_INDUSTRIAL = new ResourceLocation(HasteMod.MODID, "textures/environment/industrial_metal.png");
    private static final ResourceLocation TEX_ZEBRA = new ResourceLocation(HasteMod.MODID, "textures/environment/zebra_plating.png");
    private static final ResourceLocation TEX_LAVA = new ResourceLocation(HasteMod.MODID, "textures/environment/lava_flow.png");
    private static final ResourceLocation TEX_FOLIAGE_GREEN = new ResourceLocation(HasteMod.MODID, "textures/environment/foliage_green.png");
    private static final ResourceLocation TEX_FOLIAGE_PURPLE = new ResourceLocation(HasteMod.MODID, "textures/environment/foliage_purple.png");
    private static final ResourceLocation TEX_EMERALD_RING = new ResourceLocation(HasteMod.MODID, "textures/environment/emerald_ring.png");

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        HasteRunState state = HasteClientController.STATE;
        if (!state.active) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        Vec3 cam = event.getCamera().getPosition();
        PoseStack ps = event.getPoseStack();
        float time = state.animTime + event.getPartialTick() * 0.05f;

        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS) {
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
            RenderSystem.disableCull();
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

            ps.pushPose();
            ps.translate(-cam.x, -cam.y, -cam.z);

            renderTexturedTerrainAndRoad(ps.last().pose(), state);
            renderTexturedProps(ps.last().pose(), state, time);
            renderTexturedGiantMachines(ps, state, time);

            // Crisp painted lane stripes, girders & wood trunks
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            Tesselator tess = Tesselator.getInstance();
            BufferBuilder buf = tess.getBuilder();
            buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            renderRoadStripesAndGirders(buf, ps.last().pose(), state);
            renderTreeTrunksAndBoulders(buf, ps.last().pose(), state);
            tess.end();

            ps.popPose();
            RenderSystem.enableCull();
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.disableCull();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

            ps.pushPose();
            ps.translate(-cam.x, -cam.y, -cam.z);

            renderTexturedEmeraldLoops(ps.last().pose(), state, time);

            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            Tesselator tess = Tesselator.getInstance();
            BufferBuilder buf = tess.getBuilder();
            buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            renderGoldenRings(buf, ps.last().pose(), state, time);
            renderSparks(buf, ps.last().pose(), state, time);
            renderShardFinishGate(buf, ps.last().pose(), state, time);
            renderSkyCracks(buf, ps.last().pose(), state, time);
            renderHoverboardAndScarf(buf, ps.last().pose(), state, time);
            renderGrappleBeam(buf, ps.last().pose(), state);
            tess.end();

            // Translucent Universal Collapse wall
            RenderSystem.depthMask(false);
            buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            renderCollapseWall(buf, ps.last().pose(), state, time);
            tess.end();
            RenderSystem.depthMask(true);

            ps.popPose();
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
        }
    }

    private static ResourceLocation terrainTex(HasteBiome biome) {
        return switch (biome) {
            case MEADOW -> TEX_MEADOW_GRASS;
            case VOLCANIC -> TEX_VOLCANIC_ROCK;
            case DESERT -> TEX_DESERT_SAND;
        };
    }

    private static ResourceLocation roadTex(HasteBiome biome) {
        return biome.hasHighway ? TEX_ASPHALT : TEX_MEADOW_PATH;
    }

    private static void renderTexturedTerrainAndRoad(Matrix4f mat, HasteRunState state) {
        HasteBiome biome = state.biome;
        double startZ = Math.max(state.shardStartZ - 30.0, state.posZ - 70.0);
        double endZ = Math.min(state.shardStartZ + state.shardLength + 120.0, state.posZ + 320.0);
        double roadHalf = ShardGenerator.getRoadHalfWidth(biome);
        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();

        // 1. Massive panoramic textured clay terrain (±148 blocks wide = 296m vista!)
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, terrainTex(biome));
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        // Two-tier adaptive X edges for silky smooth hills near road & sweeping distant mountains!
        double[] xEdges = {
                -148, -116, -88, -64, -46, -34, -26, -20, -15, -11.5,
                11.5, 15, 20, 26, 34, 46, 64, 88, 116, 148
        };

        double wz = startZ;
        while (wz < endZ) {
            double distAhead = wz - state.posZ;
            double stepZ = distAhead > 160.0 ? 12.0 : (distAhead > 70.0 ? 6.0 : 3.5);
            double wzNext = Math.min(endZ, wz + stepZ);
            double cx0 = ShardGenerator.getRoadCenterX(state.seed, state.shardStartX, wz - state.shardStartZ);
            double cx1 = ShardGenerator.getRoadCenterX(state.seed, state.shardStartX, wzNext - state.shardStartZ);

            float fade0 = (float) Math.max(0.0, Math.min(1.0, (wz - state.posZ - 190.0) / 130.0));
            float fade1 = (float) Math.max(0.0, Math.min(1.0, (wzNext - state.posZ - 190.0) / 130.0));
            float v0 = (float) (wz / 10.0);
            float v1 = (float) (wzNext / 10.0);

            for (int xi = 0; xi < xEdges.length - 1; xi++) {
                // Skip center road ribbon; draw it crisp with dedicated road texture right after!
                if (xEdges[xi] >= -roadHalf + 0.01 && xEdges[xi + 1] <= roadHalf - 0.01) continue;

                double x00 = cx0 + xEdges[xi];
                double x10 = cx0 + xEdges[xi + 1];
                double x01 = cx1 + xEdges[xi];
                double x11 = cx1 + xEdges[xi + 1];
                // Clamp inner edges neatly flush to road edge
                if (xEdges[xi] < -roadHalf && xEdges[xi + 1] > -roadHalf) { x10 = cx0 - roadHalf; x11 = cx1 - roadHalf; }
                if (xEdges[xi] < roadHalf && xEdges[xi + 1] > roadHalf) { x00 = cx0 + roadHalf; x01 = cx1 + roadHalf; }

                ShardGenerator.SurfaceSample s00 = ShardGenerator.sampleSurface(state, x00, wz);
                ShardGenerator.SurfaceSample s10 = ShardGenerator.sampleSurface(state, x10, wz);
                ShardGenerator.SurfaceSample s01 = ShardGenerator.sampleSurface(state, x01, wzNext);
                ShardGenerator.SurfaceSample s11 = ShardGenerator.sampleSurface(state, x11, wzNext);

                float u0 = (float) ((x00 - cx0) / 10.0);
                float u1 = (float) ((x10 - cx0) / 10.0);

                int c00 = ClayRenderUtil.lerpColor(ClayRenderUtil.shadeFactor((float) s00.normalX, (float) s00.normalY, (float) s00.normalZ), biome.skyHorizon, fade0 * 0.85f);
                int c10 = ClayRenderUtil.lerpColor(ClayRenderUtil.shadeFactor((float) s10.normalX, (float) s10.normalY, (float) s10.normalZ), biome.skyHorizon, fade0 * 0.85f);
                int c01 = ClayRenderUtil.lerpColor(ClayRenderUtil.shadeFactor((float) s01.normalX, (float) s01.normalY, (float) s01.normalZ), biome.skyHorizon, fade1 * 0.85f);
                int c11 = ClayRenderUtil.lerpColor(ClayRenderUtil.shadeFactor((float) s11.normalX, (float) s11.normalY, (float) s11.normalZ), biome.skyHorizon, fade1 * 0.85f);

                ClayRenderUtil.addTexQuad(buf, mat,
                        (float) x00, (float) s00.height, (float) wz, u0, v0, c00,
                        (float) x10, (float) s10.height, (float) wz, u1, v0, c10,
                        (float) x11, (float) s11.height, (float) wzNext, u1, v1, c11,
                        (float) x01, (float) s01.height, (float) wzNext, u0, v1, c01);
            }
            wz = wzNext;
        }
        tess.end();

        // 2. Smooth textured highway / sandy courier trail ribbon down the center
        RenderSystem.setShaderTexture(0, roadTex(biome));
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        int roadSegs = 6;
        wz = startZ;
        while (wz < endZ) {
            double distAhead = wz - state.posZ;
            double stepZ = distAhead > 140.0 ? 8.0 : 3.5;
            double wzNext = Math.min(endZ, wz + stepZ);
            double cx0 = ShardGenerator.getRoadCenterX(state.seed, state.shardStartX, wz - state.shardStartZ);
            double cx1 = ShardGenerator.getRoadCenterX(state.seed, state.shardStartX, wzNext - state.shardStartZ);
            float fade0 = (float) Math.max(0.0, Math.min(1.0, (wz - state.posZ - 190.0) / 130.0));
            float fade1 = (float) Math.max(0.0, Math.min(1.0, (wzNext - state.posZ - 190.0) / 130.0));
            float v0 = (float) (wz / 7.0);
            float v1 = (float) (wzNext / 7.0);

            for (int r = 0; r < roadSegs; r++) {
                double o0 = -roadHalf + (roadHalf * 2.0) * r / roadSegs;
                double o1 = -roadHalf + (roadHalf * 2.0) * (r + 1) / roadSegs;
                double x00 = cx0 + o0, x10 = cx0 + o1, x01 = cx1 + o0, x11 = cx1 + o1;
                ShardGenerator.SurfaceSample s00 = ShardGenerator.sampleSurface(state, x00, wz);
                ShardGenerator.SurfaceSample s10 = ShardGenerator.sampleSurface(state, x10, wz);
                ShardGenerator.SurfaceSample s01 = ShardGenerator.sampleSurface(state, x01, wzNext);
                ShardGenerator.SurfaceSample s11 = ShardGenerator.sampleSurface(state, x11, wzNext);
                float u0 = (float) r / roadSegs * 2.0f;
                float u1 = (float) (r + 1) / roadSegs * 2.0f;

                int c00 = ClayRenderUtil.lerpColor(ClayRenderUtil.shadeFactor((float) s00.normalX, (float) s00.normalY, (float) s00.normalZ), biome.skyHorizon, fade0 * 0.7f);
                int c10 = ClayRenderUtil.lerpColor(ClayRenderUtil.shadeFactor((float) s10.normalX, (float) s10.normalY, (float) s10.normalZ), biome.skyHorizon, fade0 * 0.7f);
                int c01 = ClayRenderUtil.lerpColor(ClayRenderUtil.shadeFactor((float) s01.normalX, (float) s01.normalY, (float) s01.normalZ), biome.skyHorizon, fade1 * 0.7f);
                int c11 = ClayRenderUtil.lerpColor(ClayRenderUtil.shadeFactor((float) s11.normalX, (float) s11.normalY, (float) s11.normalZ), biome.skyHorizon, fade1 * 0.7f);

                ClayRenderUtil.addTexQuad(buf, mat,
                        (float) x00, (float) s00.height, (float) wz, u0, v0, c00,
                        (float) x10, (float) s10.height, (float) wz, u1, v0, c10,
                        (float) x11, (float) s11.height, (float) wzNext, u1, v1, c11,
                        (float) x01, (float) s01.height, (float) wzNext, u0, v1, c01);
            }
            wz = wzNext;
        }
        tess.end();
    }

    private static void renderRoadStripesAndGirders(BufferBuilder buf, Matrix4f mat, HasteRunState state) {
        HasteBiome biome = state.biome;
        if (!biome.hasHighway) return;

        double startZ = Math.max(state.shardStartZ - 20.0, state.posZ - 60.0);
        double endZ = Math.min(state.shardStartZ + state.shardLength + 80.0, state.posZ + 280.0);
        double roadHalf = ShardGenerator.getRoadHalfWidth(biome);
        double[] stripeOffsets = { -roadHalf + 0.65, 0.0, roadHalf - 0.65 };
        double[] stripeWidths = { 0.36, 0.50, 0.36 };

        for (double wz = startZ; wz < endZ; wz += 4.5) {
            double wzNext = wz + 4.5;
            double cx0 = ShardGenerator.getRoadCenterX(state.seed, state.shardStartX, wz - state.shardStartZ);
            double cx1 = ShardGenerator.getRoadCenterX(state.seed, state.shardStartX, wzNext - state.shardStartZ);
            float fade = (float) Math.max(0.0, Math.min(1.0, (wz - state.posZ - 170.0) / 110.0));
            int stripeCol = ClayRenderUtil.lerpColor(biome.stripeColor, biome.skyHorizon, fade * 0.7f);

            for (int si = 0; si < stripeOffsets.length; si++) {
                double off = stripeOffsets[si];
                double sw = stripeWidths[si];
                float y00 = (float) ShardGenerator.rawHeight(state.seed, biome, state.shardStartX, state.shardStartY, state.shardStartZ, cx0 + off - sw, wz) + 0.08f;
                float y10 = (float) ShardGenerator.rawHeight(state.seed, biome, state.shardStartX, state.shardStartY, state.shardStartZ, cx0 + off + sw, wz) + 0.08f;
                float y01 = (float) ShardGenerator.rawHeight(state.seed, biome, state.shardStartX, state.shardStartY, state.shardStartZ, cx1 + off - sw, wzNext) + 0.08f;
                float y11 = (float) ShardGenerator.rawHeight(state.seed, biome, state.shardStartX, state.shardStartY, state.shardStartZ, cx1 + off + sw, wzNext) + 0.08f;
                ClayRenderUtil.addQuadFlat(buf, mat,
                        (float) (cx0 + off - sw), y00, (float) wz,
                        (float) (cx0 + off + sw), y10, (float) wz,
                        (float) (cx1 + off + sw), y11, (float) wzNext,
                        (float) (cx1 + off - sw), y01, (float) wzNext,
                        stripeCol);
            }

            // Crisp side guardrails for architectural highway depth
            for (int side = -1; side <= 1; side += 2) {
                float gx0 = (float) (cx0 + side * (roadHalf + 0.25));
                float gx1 = (float) (cx1 + side * (roadHalf + 0.25));
                float gy0 = (float) ShardGenerator.rawHeight(state.seed, biome, state.shardStartX, state.shardStartY, state.shardStartZ, gx0, wz);
                float gy1 = (float) ShardGenerator.rawHeight(state.seed, biome, state.shardStartX, state.shardStartY, state.shardStartZ, gx1, wzNext);
                int girderCol = ClayRenderUtil.lerpColor(0xFF282D38, biome.skyHorizon, fade * 0.7f);
                ClayRenderUtil.addQuadFlat(buf, mat, gx0, gy0 - 3.6f, (float) wz, gx1, gy1 - 3.6f, (float) wzNext, gx1, gy1 + 0.45f, (float) wzNext, gx0, gy0 + 0.45f, (float) wz, girderCol);
            }
        }
    }

    private static void renderTexturedProps(Matrix4f mat, HasteRunState state, float time) {
        double relZ = state.posZ - state.shardStartZ;
        List<ShardGenerator.PropNode> props = ShardGenerator.getProps(state, relZ - 45.0, relZ + 250.0);
        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);

        // Green clay tree canopies + desert cacti
        RenderSystem.setShaderTexture(0, TEX_FOLIAGE_GREEN);
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (ShardGenerator.PropNode p : props) {
            float x = (float) p.x, y = (float) p.y, z = (float) p.z, s = (float) p.scale;
            if (p.type == ShardGenerator.PropNode.Type.CLAY_TREE) {
                ClayRenderUtil.addTexSphere(buf, mat, x, y + 8.5f * s, z, 4.2f * s, 3.6f * s, 4.2f * s, 6, 8, 0xFFFFFFFF, 2.0f, false);
                ClayRenderUtil.addTexSphere(buf, mat, x + 2.0f * s, y + 7.2f * s, z + 0.9f * s, 2.8f * s, 2.4f * s, 2.8f * s, 5, 7, 0xFFF2FFF0, 1.5f, false);
                ClayRenderUtil.addTexSphere(buf, mat, x - 1.7f * s, y + 10.2f * s, z - 0.6f * s, 2.6f * s, 2.5f * s, 2.6f * s, 5, 7, 0xFFFFFFFF, 1.5f, false);
            } else if (p.type == ShardGenerator.PropNode.Type.CACTUS) {
                ClayRenderUtil.addTexCylinderY(buf, mat, x, y - 0.5f, y + 12.0f * s, z, 1.4f * s, 1.2f * s, 8, 0xFFAAE89A, 2.0f, 3.0f, 0, false);
                ClayRenderUtil.addTexSphere(buf, mat, x, y + 12.0f * s, z, 1.2f * s, 1.1f * s, 1.2f * s, 4, 7, 0xFFBCEEA8, 1.0f, false);
                ClayRenderUtil.addTexBox(buf, mat, x + 2.4f * s, y + 6.4f * s, z, 1.6f * s, 0.9f * s, 0.9f * s, 0.6f, 0xFFA2E092);
                ClayRenderUtil.addTexCylinderY(buf, mat, x + 3.5f * s, y + 5.8f * s, y + 10.4f * s, z, 0.9f * s, 0.8f * s, 6, 0xFFAAE89A, 1.5f, 1.8f, 0, false);
                ClayRenderUtil.addTexBox(buf, mat, x - 2.2f * s, y + 5.0f * s, z, 1.5f * s, 0.8f * s, 0.8f * s, 0.6f, 0xFFA2E092);
                ClayRenderUtil.addTexCylinderY(buf, mat, x - 3.2f * s, y + 4.4f * s, y + 9.0f * s, z, 0.85f * s, 0.75f * s, 6, 0xFFAAE89A, 1.5f, 1.8f, 0, false);
            }
        }
        tess.end();

        // Purple Sky Meadow canopy trees (image 5!)
        RenderSystem.setShaderTexture(0, TEX_FOLIAGE_PURPLE);
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (ShardGenerator.PropNode p : props) {
            if (p.type != ShardGenerator.PropNode.Type.PURPLE_TREE) continue;
            float x = (float) p.x, y = (float) p.y, z = (float) p.z, s = (float) p.scale;
            ClayRenderUtil.addTexSphere(buf, mat, x, y + 10.0f * s, z, 4.6f * s, 3.4f * s, 4.6f * s, 6, 8, 0xFFFFFFFF, 2.0f, false);
            ClayRenderUtil.addTexSphere(buf, mat, x - 2.1f * s, y + 8.8f * s, z + 1.2f * s, 2.8f * s, 2.3f * s, 2.8f * s, 5, 7, 0xFFFBEBFF, 1.5f, false);
        }
        tess.end();

        // Glowing animated molten fire vents along volcanic highway (image 2!)
        RenderSystem.setShaderTexture(0, TEX_LAVA);
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (ShardGenerator.PropNode p : props) {
            if (p.type != ShardGenerator.PropNode.Type.FIRE_ORB) continue;
            float x = (float) p.x, y = (float) p.y, z = (float) p.z, s = (float) p.scale;
            float pulse = 1.0f + (float) Math.sin(time * 4.5f + z * 0.2f) * 0.1f;
            ClayRenderUtil.addTexSphere(buf, mat, x, y, z, 3.1f * s * pulse, 2.8f * s * pulse, 3.1f * s * pulse, 5, 7, 0xFFFFFFFF, 2.0f, true);
        }
        tess.end();
    }

    private static void renderTreeTrunksAndBoulders(BufferBuilder buf, Matrix4f mat, HasteRunState state) {
        double relZ = state.posZ - state.shardStartZ;
        List<ShardGenerator.PropNode> props = ShardGenerator.getProps(state, relZ - 45.0, relZ + 250.0);
        for (ShardGenerator.PropNode p : props) {
            float x = (float) p.x, y = (float) p.y, z = (float) p.z, s = (float) p.scale;
            if (p.type == ShardGenerator.PropNode.Type.CLAY_TREE) {
                ClayRenderUtil.addCylinderY(buf, mat, x, y - 0.6f, y + 7.2f * s, z, 0.78f * s, 0.45f * s, 7, 0xFF8B5D3B, false);
            } else if (p.type == ShardGenerator.PropNode.Type.PURPLE_TREE) {
                ClayRenderUtil.addCylinderY(buf, mat, x, y - 0.6f, y + 8.6f * s, z, 0.72f * s, 0.38f * s, 7, 0xFFD9C9D9, false);
            } else if (p.type == ShardGenerator.PropNode.Type.BOULDER) {
                ClayRenderUtil.addClaySphere(buf, mat, x, y + 1.0f * s, z, 2.4f * s, 1.8f * s, 2.0f * s, 5, 7, 0xFFB0A899);
            }
        }
    }

    private static void renderTexturedGiantMachines(PoseStack ps, HasteRunState state, float time) {
        double relZ = state.posZ - state.shardStartZ;
        List<ShardGenerator.GiantMachine> machines = ShardGenerator.getGiantMachines(state, relZ - 55.0, relZ + 320.0);
        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);

        for (ShardGenerator.GiantMachine m : machines) {
            ps.pushPose();
            ps.translate(m.x, m.y, m.z);
            float s = (float) m.scale;

            switch (m.type) {
                case STARWHEEL_TURBINE -> {
                    RenderSystem.setShaderTexture(0, TEX_INDUSTRIAL);
                    ps.mulPose(Axis.ZP.rotationDegrees(time * 12.0f * m.sideSign));
                    buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                    Matrix4f rMat = ps.last().pose();
                    ClayRenderUtil.addTexSphere(buf, rMat, 0, 0, 0, 5.6f * s, 5.6f * s, 4.8f * s, 6, 8, 0xFFFFFFFF, 2.0f, false);
                    for (int b = 0; b < 10; b++) {
                        ps.pushPose();
                        ps.mulPose(Axis.ZP.rotationDegrees(b * 36.0f));
                        ClayRenderUtil.addTexBox(buf, ps.last().pose(), 0, 19.0f * s, 0, 2.1f * s, 15.5f * s, 2.2f * s, 0.16f, 0xFFFFFFFF);
                        ps.popPose();
                    }
                    tess.end();
                }
                case DESERT_RAILGUN -> {
                    RenderSystem.setShaderTexture(0, TEX_INDUSTRIAL);
                    buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                    Matrix4f mat = ps.last().pose();
                    float side = m.sideSign;
                    ClayRenderUtil.addTexBox(buf, mat, 0, 12.0f * s, 0, 6.2f * s, 13.0f * s, 7.2f * s, 0.16f, 0xFFFFFFFF);
                    ClayRenderUtil.addTexTorusZ(buf, mat, 0, 15.0f * s, -7.4f * s, 3.8f * s, 0.9f * s, 14, 0xFFBBBBBB, 0, false);
                    ClayRenderUtil.addTexTorusZ(buf, mat, 0, 7.0f * s, -7.4f * s, 3.3f * s, 0.8f * s, 14, 0xFFBBBBBB, 0, false);
                    ps.pushPose();
                    ps.translate(-side * 14.0f * s, 22.0f * s, 0);
                    ps.mulPose(Axis.ZP.rotationDegrees(side * 28.0f));
                    ClayRenderUtil.addTexBox(buf, ps.last().pose(), 0, 0, 0, 25.0f * s, 3.0f * s, 3.4f * s, 0.12f, 0xFFFFFFFF);
                    ps.popPose();
                    tess.end();
                }
                case ZEBRA_REACTOR -> {
                    RenderSystem.setShaderTexture(0, TEX_ZEBRA);
                    buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                    Matrix4f mat = ps.last().pose();
                    ClayRenderUtil.addTexCylinderY(buf, mat, 0, -4.0f * s, 15.0f * s, 0, 10.5f * s, 14.5f * s, 14, 0xFFFFFFFF, 3.0f, 1.5f, 0, false);
                    ClayRenderUtil.addTexCylinderY(buf, mat, 0, 15.0f * s, 20.0f * s, 0, 18.0f * s, 20.5f * s, 16, 0xFFFFFFFF, 4.0f, 1.0f, 0, false);
                    ps.mulPose(Axis.YP.rotationDegrees(time * 20.0f));
                    ClayRenderUtil.addTexTorusZ(buf, ps.last().pose(), 0, 31.0f * s, 0, 15.5f * s, 1.6f * s, 20, 0xFFFFFFFF, 0, false);
                    tess.end();
                }
                case LAVA_PILLAR -> {
                    RenderSystem.setShaderTexture(0, TEX_LAVA);
                    buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                    float scroll = (time * 0.45f) % 1.0f;
                    ClayRenderUtil.addTexCylinderY(buf, ps.last().pose(), 0, 0, 74.0f * s, 0, 5.6f * s, 4.4f * s, 12, 0xFFFFFFFF, 2.0f, 5.0f, scroll, true);
                    tess.end();
                    // Floating obsidian boulder cap
                    RenderSystem.setShaderTexture(0, TEX_VOLCANIC_ROCK);
                    buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                    float bob = (float) Math.sin(time * 1.4f + m.id) * 1.5f;
                    ClayRenderUtil.addTexSphere(buf, ps.last().pose(), 0, 78.0f * s + bob, 0, 7.6f * s, 4.8f * s, 7.2f * s, 5, 7, 0xFF99908D, 2.0f, false);
                    tess.end();
                    RenderSystem.setShaderTexture(0, TEX_INDUSTRIAL);
                }
                case CRYSTAL_SPIRE -> {
                    RenderSystem.setShaderTexture(0, TEX_EMERALD_RING);
                    buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                    ClayRenderUtil.addTexCylinderY(buf, ps.last().pose(), 0, 0, 19.0f * s, 0, 3.4f * s, 0.2f * s, 5, 0xFF66C8FF, 1.0f, 2.0f, 0, true);
                    ClayRenderUtil.addTexCylinderY(buf, ps.last().pose(), 3.6f * s, 0, 13.5f * s, -2.0f * s, 2.2f * s, 0.15f * s, 5, 0xFF96E6FF, 1.0f, 2.0f, 0, true);
                    tess.end();
                }
            }
            ps.popPose();
        }
    }

    private static void renderTexturedEmeraldLoops(Matrix4f mat, HasteRunState state, float time) {
        double relZ = state.posZ - state.shardStartZ;
        List<ShardGenerator.BoostRing> rings = ShardGenerator.getBoostRings(state, relZ - 25.0, relZ + 260.0);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, TEX_EMERALD_RING);
        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float scroll = (time * 0.6f) % 1.0f;
        for (ShardGenerator.BoostRing ring : rings) {
            if (!ring.isLoop) continue;
            ClayRenderUtil.addTexTorusZ(buf, mat, (float) ring.x, (float) ring.y, (float) ring.z, (float) ring.radius, 1.15f, 28, 0xFFFFFFFF, scroll, true);
        }
        tess.end();
    }

    private static void renderGoldenRings(BufferBuilder buf, Matrix4f mat, HasteRunState state, float time) {
        double relZ = state.posZ - state.shardStartZ;
        List<ShardGenerator.BoostRing> rings = ShardGenerator.getBoostRings(state, relZ - 20.0, relZ + 250.0);
        for (ShardGenerator.BoostRing ring : rings) {
            if (ring.isLoop) continue;
            boolean hit = state.hitRings.contains(ring.id);
            float pulse = 1.0f + (float) Math.sin(time * 5.0f + ring.id) * 0.03f;
            int col = hit ? 0x88FFE66E : 0xFFFFD61F;
            float r = (float) ring.radius * pulse;
            ClayRenderUtil.addTorusZ(buf, mat, (float) ring.x, (float) ring.y, (float) ring.z, r, 0.52f, 24, col, true);
            ClayRenderUtil.addTorusZ(buf, mat, (float) ring.x, (float) ring.y, (float) ring.z, r - 0.34f, 0.18f, 20, 0xFFFFF6A8, true);
        }
    }

    private static void renderSparks(BufferBuilder buf, Matrix4f mat, HasteRunState state, float time) {
        double relZ = state.posZ - state.shardStartZ;
        List<ShardGenerator.SparkNode> sparks = ShardGenerator.getSparks(state, relZ - 12.0, relZ + 170.0);
        for (ShardGenerator.SparkNode s : sparks) {
            float bob = (float) Math.sin(time * 5.5f + s.id * 0.8f) * 0.32f;
            float y = (float) s.y + bob;
            ClayRenderUtil.addClaySphere(buf, mat, (float) s.x, y, (float) s.z, 0.62f, 0.92f, 0.62f, 3, 4, 0xFF39F3FF);
            ClayRenderUtil.addClaySphere(buf, mat, (float) s.x, y, (float) s.z, 0.95f, 1.2f, 0.95f, 3, 4, 0x4475FAFF);
        }
    }

    private static void renderShardFinishGate(BufferBuilder buf, Matrix4f mat, HasteRunState state, float time) {
        double endZ = state.shardStartZ + state.shardLength;
        if (endZ - state.posZ > 320.0 || endZ < state.posZ - 25.0) return;
        double roadX = ShardGenerator.getRoadCenterX(state.seed, state.shardStartX, state.shardLength);
        double roadY = ShardGenerator.getRoadBaseY(state.seed, state.biome, state.shardStartY, state.shardLength);
        float pulse = 1.0f + (float) Math.sin(time * 4.5f) * 0.04f;
        ClayRenderUtil.addTorusZ(buf, mat, (float) roadX, (float) (roadY + 13.0), (float) endZ, 17.0f * pulse, 1.6f, 28, 0xFF45F2FF, true);
        ClayRenderUtil.addTorusZ(buf, mat, (float) roadX, (float) (roadY + 13.0), (float) endZ, 13.0f * pulse, 0.9f, 24, 0xFFFF52D9, true);
    }

    private static void renderSkyCracks(BufferBuilder buf, Matrix4f mat, HasteRunState state, float time) {
        float anchorX = (float) state.posX;
        float anchorY = (float) state.posY + 42.0f;
        float anchorZ = (float) state.posZ + 170.0f;
        for (int i = 0; i < 6; i++) {
            float side = (i % 2 == 0) ? -1.0f : 1.0f;
            float cx = anchorX + side * (72.0f + i * 12.0f);
            float cy = anchorY + (float) Math.sin(i * 1.7 + time * 0.25) * 14.0f;
            float cz = anchorZ + (i - 2) * 18.0f;
            int col = (i % 2 == 0) ? state.biome.crackPrimary : state.biome.crackSecondary;
            ClayRenderUtil.addBeam(buf, mat, cx, cy, cz, cx + side * 16.0f, cy + 10.0f, cz - 4.0f, 0.45f, col);
            ClayRenderUtil.addBeam(buf, mat, cx + side * 16.0f, cy + 10.0f, cz - 4.0f, cx + side * 28.0f, cy + 2.0f, cz + 5.0f, 0.30f, col);
        }
    }

    private static void renderHoverboardAndScarf(BufferBuilder buf, Matrix4f mat, HasteRunState state, float time) {
        for (int i = 0; i < state.scarfNodes.length - 1; i++) {
            Vec3 p0 = state.scarfNodes[i];
            Vec3 p1 = state.scarfNodes[i + 1];
            float w = 0.24f * (1.0f - i * 0.08f);
            int col = i % 2 == 0 ? 0xFFFF3B47 : 0xFFFFD83B;
            ClayRenderUtil.addBeam(buf, mat,
                    (float) p0.x, (float) p0.y, (float) p0.z,
                    (float) p1.x, (float) p1.y, (float) p1.z,
                    w, col);
        }

        if (state.boardDeploy > 0.05f) {
            float bx = (float) state.posX;
            float by = (float) state.posY + 0.14f + (float) Math.sin(time * 9.0f) * 0.05f;
            float bz = (float) state.posZ;
            float s = state.boardDeploy;
            ClayRenderUtil.addClaySphere(buf, mat, bx, by, bz, 0.72f * s, 0.14f * s, 2.35f * s, 4, 8, 0xFF47EBFF);
            ClayRenderUtil.addClaySphere(buf, mat, bx, by + 0.05f, bz, 0.48f * s, 0.12f * s, 1.85f * s, 3, 8, 0xFFE8FDFF);
            ClayRenderUtil.addQuadFlat(buf, mat,
                    bx - 0.5f * s, by, bz - 1.2f * s,
                    bx + 0.5f * s, by, bz - 1.2f * s,
                    bx + 0.1f * s, by + 0.05f, bz - 6.8f * s,
                    bx - 0.1f * s, by + 0.05f, bz - 6.8f * s,
                    0x8879F8FF);
        }
    }

    private static void renderGrappleBeam(BufferBuilder buf, Matrix4f mat, HasteRunState state) {
        if (!state.grappleActive || state.grappleAnchor == null) return;
        Vec3 a = state.grappleAnchor;
        ClayRenderUtil.addBeam(buf, mat,
                (float) state.posX, (float) (state.posY + 1.2), (float) state.posZ,
                (float) a.x, (float) a.y, (float) a.z,
                0.24f, 0xFFFFDF38);
        ClayRenderUtil.addClaySphere(buf, mat, (float) a.x, (float) a.y, (float) a.z, 1.25f, 1.25f, 1.25f, 4, 6, 0xFFFFEC73);
    }

    private static void renderCollapseWall(BufferBuilder buf, Matrix4f mat, HasteRunState state, float time) {
        double wz = state.shardStartZ + state.collapseZ;
        double roadX = ShardGenerator.getRoadCenterX(state.seed, state.shardStartX, state.collapseZ);
        double roadY = ShardGenerator.getRoadBaseY(state.seed, state.biome, state.shardStartY, state.collapseZ);
        float w = 135.0f;
        float h = 85.0f;
        int alpha = Math.round(120 + 60 * state.collapseWarning);
        int topCol = (alpha << 24) | 0xFF1A5A;
        int botCol = (alpha << 24) | 0x2B0426;
        ClayRenderUtil.addQuad(buf, mat,
                (float) (roadX - w), (float) (roadY - 28.0), (float) wz, botCol,
                (float) (roadX + w), (float) (roadY - 28.0), (float) wz, botCol,
                (float) (roadX + w), (float) (roadY + h), (float) wz, topCol,
                (float) (roadX - w), (float) (roadY + h), (float) wz, topCol);
        for (int i = -6; i <= 6; i++) {
            float vx = (float) roadX + i * 20.0f + (float) Math.sin(time * 2.5f + i) * 3.0f;
            ClayRenderUtil.addBeam(buf, mat, vx, (float) (roadY - 16.0), (float) (wz + 0.5),
                    vx + 6.0f, (float) (roadY + 56.0), (float) (wz + 0.5), 0.7f, 0xBBFF6BE6);
        }
    }
}
