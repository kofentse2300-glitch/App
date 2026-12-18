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
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.List;

@Mod.EventBusSubscriber(modid = HasteMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class ClayTerrainRenderer {

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        HasteRunState state = HasteClientController.STATE;
        if (!state.active) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        Vec3 cam = event.getCamera().getPosition();
        PoseStack ps = event.getPoseStack();
        float time = state.animTime + event.getPartialTick() * 0.05f;

        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);

        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();

        // 1. Opaque smooth clay terrain + banked highway + lane stripes + trees + giant machines
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f mat = ps.last().pose();

        renderClayTerrain(buf, mat, state);
        renderProps(buf, mat, state, time);
        renderBoostRings(buf, mat, state, time);
        renderSparks(buf, mat, state, time);
        renderShardFinishGate(buf, mat, state, time);
        renderSkyCracks(buf, mat, state, time);
        renderHoverboardAndScarf(buf, mat, state, time);
        renderGrappleBeam(buf, mat, state);

        tess.end();

        // 2. Giant animated rotating machines using local transforms for crisp rotation
        renderGiantMachines(ps, state, time);

        // 3. Universal Collapse chasing shatter wall (translucent red/magenta energy curtain)
        RenderSystem.depthMask(false);
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        renderCollapseWall(buf, ps.last().pose(), state, time);
        tess.end();
        RenderSystem.depthMask(true);

        ps.popPose();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void renderClayTerrain(BufferBuilder buf, Matrix4f mat, HasteRunState state) {
        HasteBiome biome = state.biome;
        double startZ = Math.max(state.shardStartZ - 16.0, state.posZ - 48.0);
        double endZ = Math.min(state.shardStartZ + state.shardLength + 80.0, state.posZ + 220.0);
        double stepZ = 4.0;
        double halfSpan = biome.hasHighway ? 46.0 : 44.0;
        double stepX = 3.2;
        double roadHalf = ShardGenerator.getRoadHalfWidth(biome);

        for (double wz = startZ; wz < endZ; wz += stepZ) {
            double wzNext = wz + stepZ;
            double relZ0 = wz - state.shardStartZ;
            double relZ1 = wzNext - state.shardStartZ;
            double cx0 = ShardGenerator.getRoadCenterX(state.seed, state.shardStartX, relZ0);
            double cx1 = ShardGenerator.getRoadCenterX(state.seed, state.shardStartX, relZ1);

            // Fade far edge softly toward sky horizon color for Haste's sweeping aerial depth
            float distFade = (float) Math.max(0.0, Math.min(1.0, (wz - state.posZ - 115.0) / 105.0));

            for (double ox = -halfSpan; ox < halfSpan; ox += stepX) {
                double oxNext = ox + stepX;
                double x00 = cx0 + ox;
                double x10 = cx0 + oxNext;
                double x01 = cx1 + ox;
                double x11 = cx1 + oxNext;

                ShardGenerator.SurfaceSample s00 = ShardGenerator.sampleSurface(state, x00, wz);
                ShardGenerator.SurfaceSample s10 = ShardGenerator.sampleSurface(state, x10, wz);
                ShardGenerator.SurfaceSample s01 = ShardGenerator.sampleSurface(state, x01, wzNext);
                ShardGenerator.SurfaceSample s11 = ShardGenerator.sampleSurface(state, x11, wzNext);

                double midOffset = Math.abs((ox + oxNext) * 0.5);
                int baseColor;
                if (midOffset <= roadHalf) {
                    // Banked asphalt highway or smooth curved dirt meadow trail
                    baseColor = biome.roadColor;
                    if (biome == HasteBiome.VOLCANIC || biome == HasteBiome.DESERT) {
                        // Subtle asphalt variation
                        if (((int) (wz / 12.0)) % 2 == 0) {
                            baseColor = ClayRenderUtil.lerpColor(baseColor, 0xFF565B64, 0.16f);
                        }
                    }
                } else {
                    float hillT = (float) Math.max(0.0, Math.min(1.0, (midOffset - roadHalf) / 28.0));
                    baseColor = ClayRenderUtil.lerpColor(biome.terrainMain, biome.terrainShade, hillT * 0.45f);
                }

                int c00 = ClayRenderUtil.lerpColor(ClayRenderUtil.shade(baseColor, (float) s00.normalX, (float) s00.normalY, (float) s00.normalZ), biome.skyHorizon, distFade);
                int c10 = ClayRenderUtil.lerpColor(ClayRenderUtil.shade(baseColor, (float) s10.normalX, (float) s10.normalY, (float) s10.normalZ), biome.skyHorizon, distFade);
                int c01 = ClayRenderUtil.lerpColor(ClayRenderUtil.shade(baseColor, (float) s01.normalX, (float) s01.normalY, (float) s01.normalZ), biome.skyHorizon, distFade);
                int c11 = ClayRenderUtil.lerpColor(ClayRenderUtil.shade(baseColor, (float) s11.normalX, (float) s11.normalY, (float) s11.normalZ), biome.skyHorizon, distFade);

                ClayRenderUtil.addQuad(buf, mat,
                        (float) x00, (float) s00.height, (float) wz, c00,
                        (float) x10, (float) s10.height, (float) wz, c10,
                        (float) x11, (float) s11.height, (float) wzNext, c11,
                        (float) x01, (float) s01.height, (float) wzNext, c01);
            }

            // Crisp bright golden-yellow highway stripes (or emerald desert rails) — directly from screenshots 1, 2, 3!
            if (biome.hasHighway) {
                int stripeCol = ClayRenderUtil.lerpColor(biome.stripeColor, biome.skyHorizon, distFade * 0.6f);
                double[] stripeOffsets = { -roadHalf + 0.55, 0.0, roadHalf - 0.55 };
                double[] stripeWidths = { 0.34, 0.48, 0.34 };
                for (int si = 0; si < stripeOffsets.length; si++) {
                    double off = stripeOffsets[si];
                    double sw = stripeWidths[si];
                    float y00 = (float) ShardGenerator.rawHeight(state.seed, biome, state.shardStartX, state.shardStartY, state.shardStartZ, cx0 + off - sw, wz) + 0.09f;
                    float y10 = (float) ShardGenerator.rawHeight(state.seed, biome, state.shardStartX, state.shardStartY, state.shardStartZ, cx0 + off + sw, wz) + 0.09f;
                    float y01 = (float) ShardGenerator.rawHeight(state.seed, biome, state.shardStartX, state.shardStartY, state.shardStartZ, cx1 + off - sw, wzNext) + 0.09f;
                    float y11 = (float) ShardGenerator.rawHeight(state.seed, biome, state.shardStartX, state.shardStartY, state.shardStartZ, cx1 + off + sw, wzNext) + 0.09f;
                    ClayRenderUtil.addQuadFlat(buf, mat,
                            (float) (cx0 + off - sw), y00, (float) wz,
                            (float) (cx0 + off + sw), y10, (float) wz,
                            (float) (cx1 + off + sw), y11, (float) wzNext,
                            (float) (cx1 + off - sw), y01, (float) wzNext,
                            stripeCol);
                }

                // Elevated highway side guard girders with golden hazard trim (image 2)
                for (int side = -1; side <= 1; side += 2) {
                    float gx0 = (float) (cx0 + side * (roadHalf + 0.3));
                    float gx1 = (float) (cx1 + side * (roadHalf + 0.3));
                    float gy0 = (float) ShardGenerator.rawHeight(state.seed, biome, state.shardStartX, state.shardStartY, state.shardStartZ, gx0, wz);
                    float gy1 = (float) ShardGenerator.rawHeight(state.seed, biome, state.shardStartX, state.shardStartY, state.shardStartZ, gx1, wzNext);
                    int girderCol = ClayRenderUtil.lerpColor(0xFF282B33, biome.skyHorizon, distFade * 0.6f);
                    ClayRenderUtil.addQuadFlat(buf, mat,
                            gx0, gy0 - 4.2f, (float) wz,
                            gx1, gy1 - 4.2f, (float) wzNext,
                            gx1, gy1 + 0.3f, (float) wzNext,
                            gx0, gy0 + 0.3f, (float) wz,
                            girderCol);
                }
            }
        }
    }

    private static void renderProps(BufferBuilder buf, Matrix4f mat, HasteRunState state, float time) {
        double relZ = state.posZ - state.shardStartZ;
        List<ShardGenerator.PropNode> props = ShardGenerator.getProps(state, relZ - 35.0, relZ + 190.0);
        for (ShardGenerator.PropNode p : props) {
            float x = (float) p.x, y = (float) p.y, z = (float) p.z, s = (float) p.scale;
            switch (p.type) {
                case CLAY_TREE -> {
                    // Smooth sculpted clay trunk + fluffy rounded layered canopy (image 5)
                    ClayRenderUtil.addCylinderY(buf, mat, x, y - 0.5f, y + 6.5f * s, z, 0.72f * s, 0.42f * s, 7, 0xFF8B5D3B, false);
                    ClayRenderUtil.addClaySphere(buf, mat, x, y + 7.8f * s, z, 3.8f * s, 3.2f * s, 3.8f * s, 6, 8, 0xFF5FA634);
                    ClayRenderUtil.addClaySphere(buf, mat, x + 1.8f * s, y + 6.7f * s, z + 0.8f * s, 2.5f * s, 2.2f * s, 2.5f * s, 5, 7, 0xFF72BA3F);
                    ClayRenderUtil.addClaySphere(buf, mat, x - 1.5f * s, y + 9.4f * s, z - 0.6f * s, 2.4f * s, 2.3f * s, 2.4f * s, 5, 7, 0xFF81C948);
                }
                case PURPLE_TREE -> {
                    // Iconic purple canopy Sky Meadow trees (image 5 background!)
                    ClayRenderUtil.addCylinderY(buf, mat, x, y - 0.5f, y + 8.0f * s, z, 0.68f * s, 0.36f * s, 7, 0xFFD9C9D9, false);
                    ClayRenderUtil.addClaySphere(buf, mat, x, y + 9.5f * s, z, 4.2f * s, 3.1f * s, 4.2f * s, 6, 8, 0xFF8E58AD);
                    ClayRenderUtil.addClaySphere(buf, mat, x - 1.9f * s, y + 8.4f * s, z + 1.1f * s, 2.6f * s, 2.1f * s, 2.6f * s, 5, 7, 0xFFA46BC4);
                }
                case CACTUS -> {
                    // Towering rounded desert cacti (images 3 & 4)
                    ClayRenderUtil.addCylinderY(buf, mat, x, y - 0.5f, y + 11.5f * s, z, 1.35f * s, 1.15f * s, 8, 0xFF4F913E, false);
                    ClayRenderUtil.addClaySphere(buf, mat, x, y + 11.5f * s, z, 1.15f * s, 1.1f * s, 1.15f * s, 4, 7, 0xFF5CA347);
                    ClayRenderUtil.addBox(buf, mat, x + 2.3f * s, y + 6.2f * s, z, 1.6f * s, 0.85f * s, 0.85f * s, 0xFF488738);
                    ClayRenderUtil.addCylinderY(buf, mat, x + 3.4f * s, y + 5.8f * s, y + 10.2f * s, z, 0.85f * s, 0.78f * s, 6, 0xFF589E44, false);
                    ClayRenderUtil.addBox(buf, mat, x - 2.1f * s, y + 4.8f * s, z, 1.5f * s, 0.8f * s, 0.8f * s, 0xFF488738);
                    ClayRenderUtil.addCylinderY(buf, mat, x - 3.1f * s, y + 4.4f * s, y + 8.8f * s, z, 0.8f * s, 0.72f * s, 6, 0xFF589E44, false);
                }
                case BOULDER -> {
                    ClayRenderUtil.addClaySphere(buf, mat, x, y + 0.9f * s, z, 2.2f * s, 1.7f * s, 1.9f * s, 5, 7, 0xFFB0A899);
                }
                case FIRE_ORB -> {
                    // Roadside glowing magma flare vents (image 2!)
                    float pulse = 1.0f + (float) Math.sin(time * 5.0f + z * 0.2f) * 0.14f;
                    ClayRenderUtil.addClaySphere(buf, mat, x, y, z, 3.0f * s * pulse, 2.8f * s * pulse, 3.0f * s * pulse, 5, 7, 0xFFFF8811);
                    ClayRenderUtil.addClaySphere(buf, mat, x, y + 0.3f, z, 2.0f * s * pulse, 2.0f * s * pulse, 2.0f * s * pulse, 4, 6, 0xFFFFE152);
                }
            }
        }
    }

    private static void renderBoostRings(BufferBuilder buf, Matrix4f mat, HasteRunState state, float time) {
        double relZ = state.posZ - state.shardStartZ;
        List<ShardGenerator.BoostRing> rings = ShardGenerator.getBoostRings(state, relZ - 20.0, relZ + 200.0);
        for (ShardGenerator.BoostRing ring : rings) {
            boolean hit = state.hitRings.contains(ring.id);
            float pulse = 1.0f + (float) Math.sin(time * 6.0f + ring.id) * 0.04f;
            int col = ring.isLoop ? 0xFF4BE8CC : (hit ? 0x88FFE66E : 0xFFFFD61F);
            int coreCol = ring.isLoop ? 0xFFCEFFF6 : 0xFFFFF6A8;
            float r = (float) ring.radius * pulse;
            float minor = ring.isLoop ? 0.95f : 0.48f;
            ClayRenderUtil.addTorusZ(buf, mat, (float) ring.x, (float) ring.y, (float) ring.z, r, minor, 24, col, true);
            ClayRenderUtil.addTorusZ(buf, mat, (float) ring.x, (float) ring.y, (float) ring.z, r - minor * 0.65f, minor * 0.35f, 20, coreCol, true);
        }
    }

    private static void renderSparks(BufferBuilder buf, Matrix4f mat, HasteRunState state, float time) {
        double relZ = state.posZ - state.shardStartZ;
        List<ShardGenerator.SparkNode> sparks = ShardGenerator.getSparks(state, relZ - 12.0, relZ + 145.0);
        for (ShardGenerator.SparkNode s : sparks) {
            float bob = (float) Math.sin(time * 6.0f + s.id * 0.8f) * 0.38f;
            float y = (float) s.y + bob;
            ClayRenderUtil.addClaySphere(buf, mat, (float) s.x, y, (float) s.z, 0.58f, 0.88f, 0.58f, 3, 4, 0xFF39F3FF);
            ClayRenderUtil.addClaySphere(buf, mat, (float) s.x, y, (float) s.z, 0.85f, 1.1f, 0.85f, 3, 4, 0x5575FAFF);
        }
    }

    private static void renderGiantMachines(PoseStack ps, HasteRunState state, float time) {
        double relZ = state.posZ - state.shardStartZ;
        List<ShardGenerator.GiantMachine> machines = ShardGenerator.getGiantMachines(state, relZ - 45.0, relZ + 260.0);
        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();

        for (ShardGenerator.GiantMachine m : machines) {
            ps.pushPose();
            ps.translate(m.x, m.y, m.z);
            buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            Matrix4f mat = ps.last().pose();
            float s = (float) m.scale;

            switch (m.type) {
                case STARWHEEL_TURBINE -> {
                    // Iconic colossal 10-blade dark iron & glowing orange starwheel (image 1!)
                    ps.mulPose(Axis.ZP.rotationDegrees(time * 16.0f * m.sideSign));
                    Matrix4f rMat = ps.last().pose();
                    ClayRenderUtil.addClaySphere(buf, rMat, 0, 0, 0, 5.2f * s, 5.2f * s, 4.5f * s, 6, 8, 0xFF1F222A);
                    ClayRenderUtil.addClaySphere(buf, rMat, 0, 0, -4.2f * s, 2.8f * s, 2.8f * s, 1.0f * s, 4, 8, 0xFFFF8A1F);
                    for (int b = 0; b < 10; b++) {
                        ps.pushPose();
                        ps.mulPose(Axis.ZP.rotationDegrees(b * 36.0f));
                        Matrix4f bMat = ps.last().pose();
                        ClayRenderUtil.addBox(buf, bMat, 0, 17.5f * s, 0, 1.9f * s, 14.5f * s, 2.1f * s, 0xFF23262F);
                        // Glowing orange hazard ribs along each blade
                        for (int rib = 0; rib < 4; rib++) {
                            ClayRenderUtil.addBox(buf, bMat, 0, (9.0f + rib * 5.8f) * s, -2.15f * s, 1.6f * s, 0.85f * s, 0.25f * s, 0xFFFF8B24);
                        }
                        ps.popPose();
                    }
                }
                case DESERT_RAILGUN -> {
                    // Monumental tilted desert industrial gantry & railgun barrel (image 4!)
                    float side = m.sideSign;
                    // Twin heavy tilted industrial towers with circular fan vents
                    ClayRenderUtil.addBox(buf, mat, 0, 11.0f * s, 0, 6.0f * s, 12.0f * s, 7.0f * s, 0xFF5D534B);
                    ClayRenderUtil.addBox(buf, mat, 0, 21.0f * s, 0, 6.8f * s, 1.2f * s, 7.5f * s, 0xFFCC7A22);
                    ClayRenderUtil.addTorusZ(buf, mat, 0, 14.0f * s, -7.2f * s, 3.6f * s, 0.85f * s, 14, 0xFF2B2C30, false);
                    ClayRenderUtil.addTorusZ(buf, mat, 0, 6.5f * s, -7.2f * s, 3.2f * s, 0.75f * s, 14, 0xFF2B2C30, false);
                    // Giant angled railgun barrel arching over the track
                    ps.pushPose();
                    ps.translate(-side * 14.0f * s, 20.0f * s, 0);
                    ps.mulPose(Axis.ZP.rotationDegrees(side * 28.0f));
                    Matrix4f gMat = ps.last().pose();
                    ClayRenderUtil.addBox(buf, gMat, 0, 0, 0, 24.0f * s, 2.8f * s, 3.2f * s, 0xFF2E3138);
                    ClayRenderUtil.addBox(buf, gMat, 0, 3.0f * s, 0, 22.0f * s, 0.65f * s, 0.9f * s, 0xFFFFCA28);
                    ClayRenderUtil.addClaySphere(buf, gMat, side * 12.0f * s, 0, 0, 2.8f * s, 2.8f * s, 3.5f * s, 4, 8, 0xFF3E6EFF);
                    ps.popPose();
                }
                case ZEBRA_REACTOR -> {
                    // Massive zebra-striped spinning desert reactor dish (image 3!)
                    ClayRenderUtil.addCylinderY(buf, mat, 0, -4.0f * s, 14.0f * s, 0, 9.5f * s, 13.5f * s, 12, 0xFF474950, false);
                    ClayRenderUtil.addCylinderY(buf, mat, 0, 14.0f * s, 18.0f * s, 0, 16.5f * s, 19.0f * s, 14, 0xFFE5E0D5, false);
                    ClayRenderUtil.addCylinderY(buf, mat, 0, 18.0f * s, 20.5f * s, 0, 15.0f * s, 15.0f * s, 12, 0xFF2F5BFF, true);
                    ps.mulPose(Axis.YP.rotationDegrees(time * 24.0f));
                    ClayRenderUtil.addTorusZ(buf, ps.last().pose(), 0, 28.0f * s, 0, 14.0f * s, 1.4f * s, 20, 0xFF353840, false);
                }
                case LAVA_PILLAR -> {
                    // Towering molten lava pillar capped with floating obsidian boulder (image 1!)
                    ClayRenderUtil.addCylinderY(buf, mat, 0, 0, 68.0f * s, 0, 5.2f * s, 4.2f * s, 10, 0xFFFF6D0A, true);
                    ClayRenderUtil.addCylinderY(buf, mat, 0, 0, 68.0f * s, 0, 3.8f * s, 3.0f * s, 8, 0xFFFFDF38, true);
                    float bob = (float) Math.sin(time * 1.4f + m.id) * 1.4f;
                    ClayRenderUtil.addClaySphere(buf, mat, 0, 72.0f * s + bob, 0, 7.2f * s, 4.6f * s, 6.8f * s, 5, 7, 0xFF4A4240);
                }
                case CRYSTAL_SPIRE -> {
                    // Glowing cyan-blue crystal shards framing the volcanic highway (image 1!)
                    ClayRenderUtil.addCylinderY(buf, mat, 0, 0, 18.0f * s, 0, 3.2f * s, 0.2f * s, 5, 0xFF34A8FF, true);
                    ClayRenderUtil.addCylinderY(buf, mat, 3.4f * s, 0, 13.0f * s, -2.0f * s, 2.2f * s, 0.15f * s, 5, 0xFF7BE3FF, true);
                }
            }

            tess.end();
            ps.popPose();
        }
    }

    private static void renderShardFinishGate(BufferBuilder buf, Matrix4f mat, HasteRunState state, float time) {
        double endZ = state.shardStartZ + state.shardLength;
        if (endZ - state.posZ > 260.0 || endZ < state.posZ - 20.0) return;
        double roadX = ShardGenerator.getRoadCenterX(state.seed, state.shardStartX, state.shardLength);
        double roadY = ShardGenerator.getRoadBaseY(state.seed, state.biome, state.shardStartY, state.shardLength);
        float pulse = 1.0f + (float) Math.sin(time * 5.0f) * 0.05f;
        ClayRenderUtil.addTorusZ(buf, mat, (float) roadX, (float) (roadY + 12.0), (float) endZ, 16.0f * pulse, 1.5f, 28, 0xFF45F2FF, true);
        ClayRenderUtil.addTorusZ(buf, mat, (float) roadX, (float) (roadY + 12.0), (float) endZ, 12.5f * pulse, 0.85f, 24, 0xFFFF52D9, true);
        ClayRenderUtil.addClaySphere(buf, mat, (float) roadX, (float) (roadY + 12.0), (float) endZ, 10.5f, 10.5f, 0.45f, 6, 12, 0x5547F3FF);
    }

    private static void renderSkyCracks(BufferBuilder buf, Matrix4f mat, HasteRunState state, float time) {
        // Floating magenta/cyan crystalline dimensional cracks from reference images 1 & 5!
        float anchorX = (float) state.posX;
        float anchorY = (float) state.posY + 26.0f;
        float anchorZ = (float) state.posZ + 115.0f;
        for (int i = 0; i < 6; i++) {
            float side = (i % 2 == 0) ? -1.0f : 1.0f;
            float cx = anchorX + side * (42.0f + i * 7.5f);
            float cy = anchorY + (float) Math.sin(i * 1.7 + time * 0.25) * 14.0f - 8.0f;
            float cz = anchorZ + (i - 2) * 16.0f;
            int col = (i % 2 == 0) ? state.biome.crackPrimary : state.biome.crackSecondary;
            ClayRenderUtil.addBeam(buf, mat, cx, cy, cz, cx + side * 14.0f, cy + 9.0f, cz - 5.0f, 0.42f, col);
            ClayRenderUtil.addBeam(buf, mat, cx + side * 14.0f, cy + 9.0f, cz - 5.0f, cx + side * 24.0f, cy + 3.0f, cz + 6.0f, 0.28f, col);
            ClayRenderUtil.addBeam(buf, mat, cx + side * 6.0f, cy + 4.0f, cz, cx - side * 5.0f, cy + 16.0f, cz + 4.0f, 0.26f, state.biome.crackSecondary);
        }
    }

    private static void renderHoverboardAndScarf(BufferBuilder buf, Matrix4f mat, HasteRunState state, float time) {
        // Flowing multi-segment red/gold Courier scarf trailing behind player
        for (int i = 0; i < state.scarfNodes.length - 1; i++) {
            Vec3 p0 = state.scarfNodes[i];
            Vec3 p1 = state.scarfNodes[i + 1];
            float w = 0.28f * (1.0f - i * 0.08f);
            int col = i % 2 == 0 ? 0xFFFF3B47 : 0xFFFFD83B;
            ClayRenderUtil.addBeam(buf, mat,
                    (float) p0.x, (float) p0.y, (float) p0.z,
                    (float) p1.x, (float) p1.y, (float) p1.z,
                    w, col);
        }

        // Glowing 3D cyan-white Courier's Board Hoverboard beneath player feet (image 5!)
        if (state.boardDeploy > 0.05f) {
            float bx = (float) state.posX;
            float by = (float) state.posY + 0.14f + (float) Math.sin(time * 9.0f) * 0.06f;
            float bz = (float) state.posZ;
            float s = state.boardDeploy;
            // Surfboard elongated rounded core
            ClayRenderUtil.addClaySphere(buf, mat, bx, by, bz, 0.72f * s, 0.14f * s, 2.35f * s, 4, 8, 0xFF47EBFF);
            ClayRenderUtil.addClaySphere(buf, mat, bx, by + 0.05f, bz, 0.48f * s, 0.12f * s, 1.85f * s, 3, 8, 0xFFE8FDFF);
            // Sparkling cyan-white hover wake ribbon behind the board
            ClayRenderUtil.addQuadFlat(buf, mat,
                    bx - 0.52f * s, by, bz - 1.2f * s,
                    bx + 0.52f * s, by, bz - 1.2f * s,
                    bx + 0.12f * s, by + 0.05f, bz - 7.5f * s,
                    bx - 0.12f * s, by + 0.05f, bz - 7.5f * s,
                    0x9979F8FF);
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
        float w = 85.0f;
        float h = 65.0f;
        int alpha = Math.round(135 + 65 * state.collapseWarning);
        int topCol = (alpha << 24) | 0xFF1A5A;
        int botCol = (alpha << 24) | 0x2B0426;
        ClayRenderUtil.addQuad(buf, mat,
                (float) (roadX - w), (float) (roadY - 22.0), (float) wz, botCol,
                (float) (roadX + w), (float) (roadY - 22.0), (float) wz, botCol,
                (float) (roadX + w), (float) (roadY + h), (float) wz, topCol,
                (float) (roadX - w), (float) (roadY + h), (float) wz, topCol);
        // Jagged glowing energy veins across the collapse wall
        for (int i = -4; i <= 4; i++) {
            float vx = (float) roadX + i * 16.0f + (float) Math.sin(time * 3.0f + i) * 3.0f;
            ClayRenderUtil.addBeam(buf, mat, vx, (float) (roadY - 12.0), (float) (wz + 0.5),
                    vx + 5.0f, (float) (roadY + 46.0), (float) (wz + 0.5), 0.7f, 0xCCFF6BE6);
        }
    }
}
