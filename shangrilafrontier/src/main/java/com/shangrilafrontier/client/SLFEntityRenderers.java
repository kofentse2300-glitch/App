package com.shangrilafrontier.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

public final class SLFEntityRenderers {
    public static class SmoothEntityRenderer<T extends Entity> extends EntityRenderer<T> {
        public enum ModelKind {
            GOBLIN, MUD_FROG, CLOWN_SPIDER, VORPAL_BUNNY, RAVENOUS_SNAKE,
            EMUL, VYSACHE, LYCAGON, WEZAEMON, CTARNIDD,
            MUD_GLOB, ABYSSAL_ORB, CLEAR_SKY_BOLT
        }

        private final ModelKind kind;

        public SmoothEntityRenderer(EntityRendererProvider.Context ctx, ModelKind kind) {
            super(ctx);
            this.kind = kind;
            this.shadowRadius = switch (kind) {
                case LYCAGON -> 1.6f;
                case CTARNIDD -> 1.9f;
                case WEZAEMON, RAVENOUS_SNAKE -> 1.0f;
                case MUD_GLOB, ABYSSAL_ORB, CLEAR_SKY_BOLT -> 0.2f;
                default -> 0.5f;
            };
        }

        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return SLFWorldPropRenderer.SMOOTH_TEX;
        }

        @Override
        public void render(T entity, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
            VertexConsumer vc = buf.getBuffer(RenderType.entitySolid(SLFWorldPropRenderer.SMOOTH_TEX));
            float t = (entity.tickCount + pt) * 0.16f;
            float move = (float) Math.min(1.0, entity.getDeltaMovement().horizontalDistance() * 5.0);
            float walk = (float) Math.sin(t * 2.2f) * move;
            ps.pushPose();
            if (entity instanceof LivingEntity) {
                ps.mulPose(Axis.YP.rotationDegrees(180f - yaw));
            }
            int ov = OverlayTexture.NO_OVERLAY;

            switch (kind) {
                case GOBLIN -> {
                    SLFMeshLib.ellipsoid(vc, ps, 0, 0.65f, 0, 0.28f, 0.34f, 0.22f, 6, 8, 0xFF5D8A48, light, ov);
                    SLFMeshLib.ellipsoid(vc, ps, 0, 1.12f, 0.06f, 0.26f, 0.24f, 0.24f, 6, 8, 0xFF6DA054, light, ov);
                    // Pointed curved ears
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(-0.22f, 1.15f, 0), new Vector3f(-0.48f, 1.26f, -0.06f), 0.06f, 0.01f, 5, 0xFF6DA054, light, ov);
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(0.22f, 1.15f, 0), new Vector3f(0.48f, 1.26f, -0.06f), 0.06f, 0.01f, 5, 0xFF6DA054, light, ov);
                    // Animated legs & club arm
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(-0.14f, 0.38f, 0), new Vector3f(-0.14f, 0.0f, walk * 0.24f), 0.09f, 0.07f, 6, 0xFF4F723D, light, ov);
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(0.14f, 0.38f, 0), new Vector3f(0.14f, 0.0f, -walk * 0.24f), 0.09f, 0.07f, 6, 0xFF4F723D, light, ov);
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(0.28f, 0.80f, 0), new Vector3f(0.42f, 0.45f, 0.32f - walk * 0.2f), 0.06f, 0.10f, 6, 0xFF6E4B32, light, ov);
                }
                case MUD_FROG -> {
                    float hop = Math.abs((float) Math.sin(t)) * 0.12f * (0.3f + move);
                    SLFMeshLib.ellipsoid(vc, ps, 0, 0.36f + hop, 0, 0.46f, 0.30f, 0.48f, 7, 10, 0xFF6B6549, light, ov);
                    SLFMeshLib.ellipsoid(vc, ps, -0.22f, 0.62f + hop, 0.26f, 0.12f, 0.12f, 0.12f, 5, 6, 0xFFE8CA58, light, ov);
                    SLFMeshLib.ellipsoid(vc, ps, 0.22f, 0.62f + hop, 0.26f, 0.12f, 0.12f, 0.12f, 5, 6, 0xFFE8CA58, light, ov);
                    SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(-0.34f, 0.28f, -0.2f), new Vector3f(-0.56f, 0.35f, -0.1f), new Vector3f(-0.48f, 0.02f, 0.05f), 0.10f, 0.06f, 5, 6, 0xFF534E38, light, ov);
                    SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(0.34f, 0.28f, -0.2f), new Vector3f(0.56f, 0.35f, -0.1f), new Vector3f(0.48f, 0.02f, 0.05f), 0.10f, 0.06f, 5, 6, 0xFF534E38, light, ov);
                }
                case CLOWN_SPIDER -> {
                    SLFMeshLib.ellipsoid(vc, ps, 0, 0.45f, -0.35f, 0.48f, 0.38f, 0.52f, 7, 10, 0xFFB83B5E, light, ov);
                    SLFMeshLib.ellipsoid(vc, ps, 0, 0.42f, 0.28f, 0.26f, 0.22f, 0.26f, 6, 8, 0xFF282230, light, ov);
                    for (int side = -1; side <= 1; side += 2) {
                        for (int i = 0; i < 4; i++) {
                            float sw = (float) Math.sin(t * 2.5f + i * 1.4f + side) * 0.16f * (0.2f + move);
                            float zBase = -0.15f + i * 0.16f;
                            Vector3f p0 = new Vector3f(side * 0.22f, 0.42f, zBase);
                            Vector3f p1 = new Vector3f(side * 0.72f, 0.85f + sw, zBase + 0.1f);
                            Vector3f p2 = new Vector3f(side * 0.96f, 0.02f, zBase + (i - 1.5f) * 0.22f + sw);
                            SLFMeshLib.bezierCurveTube(vc, ps, p0, p1, p2, 0.06f, 0.025f, 5, 5, i % 2 == 0 ? 0xFF2B2235 : 0xFFE8D858, light, ov);
                        }
                    }
                }
                case VORPAL_BUNNY, EMUL -> {
                    int coat = kind == ModelKind.EMUL ? 0xFF3E78C9 : 0xFF8C4448;
                    int fur = kind == ModelKind.EMUL ? 0xFFF4EFEA : 0xFFECE6E0;
                    SLFMeshLib.ellipsoid(vc, ps, 0, 0.56f, 0, 0.26f, 0.32f, 0.24f, 6, 8, coat, light, ov);
                    SLFMeshLib.ellipsoid(vc, ps, 0, 1.00f, 0.02f, 0.24f, 0.22f, 0.22f, 7, 10, fur, light, ov);
                    // Curved expressive rabbit ears
                    float earBob = (float) Math.sin(t * 1.4f) * 0.08f;
                    SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(-0.12f, 1.15f, 0), new Vector3f(-0.18f, 1.48f, -0.05f), new Vector3f(-0.14f, 1.65f, -0.22f + earBob), 0.07f, 0.025f, 6, 6, fur, light, ov);
                    SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(0.12f, 1.15f, 0), new Vector3f(0.18f, 1.48f, -0.05f), new Vector3f(0.14f, 1.65f, -0.22f - earBob), 0.07f, 0.025f, 6, 6, fur, light, ov);
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(-0.11f, 0.30f, 0), new Vector3f(-0.11f, 0.0f, walk * 0.18f), 0.08f, 0.06f, 6, fur, light, ov);
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(0.11f, 0.30f, 0), new Vector3f(0.11f, 0.0f, -walk * 0.18f), 0.08f, 0.06f, 6, fur, light, ov);
                    if (kind == ModelKind.EMUL) {
                        // Hat / floating collar star
                        SLFMeshLib.ellipsoid(vc, ps, 0, 1.24f, 0, 0.26f, 0.06f, 0.26f, 4, 10, 0xFFE8C15D, light, ov);
                    }
                }
                case VYSACHE -> {
                    // Massive scarred Forge Master bunny
                    SLFMeshLib.ellipsoid(vc, ps, 0, 1.05f, 0, 0.56f, 0.68f, 0.42f, 7, 10, 0xFF3E312B, light, ov);
                    SLFMeshLib.ellipsoid(vc, ps, 0, 1.92f, 0.05f, 0.38f, 0.36f, 0.34f, 7, 10, 0xFFDDD4CA, light, ov);
                    SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(-0.18f, 2.2f, 0), new Vector3f(-0.28f, 2.65f, -0.1f), new Vector3f(-0.22f, 2.95f, -0.35f), 0.10f, 0.03f, 6, 6, 0xFFDDD4CA, light, ov);
                    SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(0.18f, 2.2f, 0), new Vector3f(0.28f, 2.65f, -0.1f), new Vector3f(0.22f, 2.95f, -0.35f), 0.10f, 0.03f, 6, 6, 0xFFDDD4CA, light, ov);
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(-0.55f, 1.45f, 0), new Vector3f(-0.68f, 0.85f, 0.22f), 0.16f, 0.12f, 7, 0xFFDDD4CA, light, ov);
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(0.55f, 1.45f, 0), new Vector3f(0.72f, 0.85f, 0.22f), 0.16f, 0.12f, 7, 0xFFDDD4CA, light, ov);
                    // Forging hammer / blade
                    SLFMeshLib.crescentBlade(vc, ps, 0.65f, 0.24f, 0.06f, 0.2f, 2.2f, 10, 0xFF8CD8FF, light, ov);
                }
                case RAVENOUS_SNAKE -> {
                    for (int i = 0; i < 9; i++) {
                        float segT = i / 8f;
                        float sx = (float) Math.sin(t * 1.6f - i * 0.65f) * 0.65f * segT;
                        float sy = 0.42f + (i < 2 ? (2 - i) * 0.45f : 0f);
                        float sz = 0.9f - i * 0.55f;
                        float rad = 0.46f * (1f - segT * 0.58f);
                        SLFMeshLib.ellipsoid(vc, ps, sx, sy, sz, rad, rad * 0.88f, rad * 1.15f, 6, 8, i % 2 == 0 ? 0xFF3E7A4A : 0xFF284F32, light, ov);
                    }
                    SLFMeshLib.ellipsoid(vc, ps, -0.22f, 1.48f, 1.15f, 0.10f, 0.10f, 0.08f, 4, 6, 0xFFFFD84A, light, ov);
                    SLFMeshLib.ellipsoid(vc, ps, 0.22f, 1.48f, 1.15f, 0.10f, 0.10f, 0.08f, 4, 6, 0xFFFFD84A, light, ov);
                }
                case LYCAGON -> {
                    // Colossal multi-tailed Nightslayer Wolf
                    SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(0, 1.65f, -1.55f), new Vector3f(0, 2.1f, 0.1f), new Vector3f(0, 1.85f, 1.45f), 0.72f, 0.92f, 9, 10, 0xFF1A1E2C, light, ov);
                    // Head & glowing cyan eyes
                    SLFMeshLib.ellipsoid(vc, ps, 0, 2.25f, 1.95f, 0.66f, 0.58f, 0.78f, 7, 10, 0xFF141824, light, ov);
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(0, 2.1f, 2.4f), new Vector3f(0, 1.95f, 3.15f), 0.36f, 0.18f, 8, 0xFF1F2438, light, ov);
                    SLFMeshLib.ellipsoid(vc, ps, -0.28f, 2.38f, 2.55f, 0.10f, 0.08f, 0.08f, 4, 6, 0xFF52E8FF, light, ov);
                    SLFMeshLib.ellipsoid(vc, ps, 0.28f, 2.38f, 2.55f, 0.10f, 0.08f, 0.08f, 4, 6, 0xFF52E8FF, light, ov);
                    // Ears & Mane spikes
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(-0.42f, 2.6f, 1.8f), new Vector3f(-0.62f, 3.4f, 1.5f), 0.18f, 0.03f, 6, 0xFF283048, light, ov);
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(0.42f, 2.6f, 1.8f), new Vector3f(0.62f, 3.4f, 1.5f), 0.18f, 0.03f, 6, 0xFF283048, light, ov);
                    // 4 articulated wolf legs
                    float[][] legs = {{-0.68f, 1.0f}, {0.68f, 1.0f}, {-0.62f, -1.1f}, {0.62f, -1.1f}};
                    for (int i = 0; i < 4; i++) {
                        float phase = walk * (i % 2 == 0 ? 0.5f : -0.5f);
                        SLFMeshLib.bezierCurveTube(vc, ps,
                            new Vector3f(legs[i][0], 1.55f, legs[i][1]),
                            new Vector3f(legs[i][0] * 1.15f, 0.8f, legs[i][1] - 0.18f),
                            new Vector3f(legs[i][0], 0.02f, legs[i][1] + phase), 0.24f, 0.13f, 6, 7, 0xFF1E2438, light, ov);
                    }
                    // Sweeping shadow tails with cyan tips
                    for (int k = -1; k <= 1; k++) {
                        float tw = (float) Math.sin(t + k * 0.9f) * 0.55f;
                        SLFMeshLib.bezierCurveTube(vc, ps,
                            new Vector3f(k * 0.22f, 1.75f, -1.75f),
                            new Vector3f(k * 0.8f + tw, 2.4f, -2.85f),
                            new Vector3f(k * 1.3f - tw * 0.5f, 3.2f, -3.75f),
                            0.22f, 0.05f, 7, 6, k == 0 ? 0xFF4BE4FF : 0xFF1F2740, light, ov);
                    }
                }
                case WEZAEMON -> {
                    // Mechanized Samurai Colossus with curved kabuto & sweeping Clear Sky odachi
                    SLFMeshLib.ellipsoid(vc, ps, 0, 1.45f, 0, 0.62f, 0.78f, 0.44f, 7, 10, 0xFFC5CEE0, light, ov);
                    SLFMeshLib.ellipsoid(vc, ps, 0, 2.38f, 0, 0.36f, 0.36f, 0.36f, 7, 10, 0xFFD9E2F2, light, ov);
                    // Curved crescent kabuto horns
                    SLFMeshLib.crescentBlade(vc, ps, 0.52f, 0.16f, 0.05f, 0.2f, 2.9f, 14, 0xFFF0C65B, light, ov);
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(-0.34f, 0.95f, 0), new Vector3f(-0.38f, 0.0f, walk * 0.35f), 0.18f, 0.13f, 7, 0xFF4E6288, light, ov);
                    SLFMeshLib.taperedTube(vc, ps, new Vector3f(0.34f, 0.95f, 0), new Vector3f(0.38f, 0.0f, -walk * 0.35f), 0.18f, 0.13f, 7, 0xFF4E6288, light, ov);
                    // Floating azure Clear Sky ring
                    ps.pushPose();
                    ps.translate(0, 1.9, -0.55);
                    ps.mulPose(Axis.ZP.rotationDegrees(t * 14f));
                    SLFMeshLib.arch(vc, ps, 1.65f, 1.65f, 0.08f, 16, 6, 0xFF7CD4FF, light, ov);
                    ps.popPose();
                    // Sweeping Odachi
                    ps.pushPose();
                    ps.translate(0.75, 1.45, 0.3);
                    ps.mulPose(Axis.XP.rotationDegrees(-25f + (float) Math.sin(t * 2f) * 18f));
                    SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(0, 0, 0), new Vector3f(0.15f, 1.1f, 0.2f), new Vector3f(0.42f, 2.45f, 0.55f), 0.08f, 0.02f, 10, 6, 0xFFA2D8FF, light, ov);
                    ps.popPose();
                }
                case CTARNIDD -> {
                    float bob = (float) Math.sin(t * 0.9f) * 0.32f;
                    SLFMeshLib.ellipsoid(vc, ps, 0, 3.0f + bob, 0, 1.25f, 1.55f, 1.25f, 9, 12, 0xFF3A5C78, light, ov);
                    SLFMeshLib.ellipsoid(vc, ps, 0, 2.6f + bob, 1.15f, 0.28f, 0.22f, 0.15f, 5, 8, 0xFF9EFFEC, light, ov);
                    // Arcane inversion ring
                    ps.pushPose();
                    ps.translate(0, 3.2f + bob, 0);
                    ps.mulPose(Axis.YP.rotationDegrees(t * 18f));
                    SLFMeshLib.arch(vc, ps, 2.4f, 2.4f, 0.11f, 18, 6, 0xFFB068FF, light, ov);
                    ps.popPose();
                    // 8 undulating Bézier tentacles
                    for (int i = 0; i < 8; i++) {
                        float ang = i * (float) (Math.PI * 0.25);
                        float wave = (float) Math.sin(t * 1.4f + i * 0.9f) * 0.65f;
                        float cx = (float) Math.cos(ang), cz = (float) Math.sin(ang);
                        SLFMeshLib.bezierCurveTube(vc, ps,
                            new Vector3f(cx * 0.7f, 2.1f + bob, cz * 0.7f),
                            new Vector3f(cx * (1.8f + wave * 0.5f), 1.1f, cz * (1.8f + wave * 0.5f)),
                            new Vector3f(cx * (2.6f - wave * 0.4f), 0.12f, cz * (2.6f - wave * 0.4f)),
                            0.24f, 0.05f, 8, 6, i % 2 == 0 ? 0xFF4F889E : 0xFF7D4EA6, light, ov);
                    }
                }
                case MUD_GLOB -> SLFMeshLib.ellipsoid(vc, ps, 0, 0.2f, 0, 0.22f, 0.20f, 0.22f, 5, 8, 0xFF6B5D42, light, ov);
                case ABYSSAL_ORB -> SLFMeshLib.ellipsoid(vc, ps, 0, 0.25f, 0, 0.28f, 0.28f, 0.28f, 6, 8, 0xFFA260FF, light, ov);
                case CLEAR_SKY_BOLT -> SLFMeshLib.ellipsoid(vc, ps, 0, 0.25f, 0, 0.22f, 0.22f, 0.52f, 5, 8, 0xFF88DCFF, light, ov);
            }
            ps.popPose();
        }
    }

    private SLFEntityRenderers() {}
}
