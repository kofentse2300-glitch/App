package com.shangrilafrontier.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Remade UV-textured, cel-shaded 3D entity, NPC, and Colossus boss renderers.
 * Features expressive anime eyes, layered outfits, multi-jointed limbs, breathing/walk/attack/hurt
 * animations, and world-space interaction labels over Emul and Vysache.
 */
public final class SLFEntityRenderers {

    public enum ModelKind {
        GOBLIN, MUD_FROG, CLOWN_SPIDER, VORPAL_BUNNY, EMUL, VYSACHE,
        RAVENOUS_SNAKE, LYCAGON, WEZAEMON, CTARNIDD,
        MUD_GLOB, ABYSSAL_ORB, CLEAR_SKY_BOLT
    }

    public static <T extends Entity> EntityRendererProvider<T> make(ModelKind kind) {
        return ctx -> new SLFModelRenderer<>(ctx, kind);
    }

    private static class SLFModelRenderer<T extends Entity> extends EntityRenderer<T> {
        private final ModelKind kind;

        SLFModelRenderer(EntityRendererProvider.Context ctx, ModelKind kind) {
            super(ctx);
            this.kind = kind;
            this.shadowRadius = switch (kind) {
                case LYCAGON, CTARNIDD -> 1.85f;
                case WEZAEMON -> 1.15f;
                case VYSACHE -> 0.85f;
                case RAVENOUS_SNAKE -> 0.72f;
                case MUD_GLOB, ABYSSAL_ORB, CLEAR_SKY_BOLT -> 0.25f;
                default -> 0.52f;
            };
        }

        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return SLFMeshLib.ATLAS_TEX;
        }

        @Override
        public void render(T entity, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
            VertexConsumer vc = buf.getBuffer(RenderType.entitySolid(SLFMeshLib.ATLAS_TEX));
            float t = (entity.tickCount + pt) * 0.14f;
            float move = (float) Math.min(1.0, entity.getDeltaMovement().horizontalDistance() * 6.5);
            float walk = Mth.sin(t * 1.9f) * move;
            float breath = (float) Math.sin(t * 0.55f) * 0.04f;
            int ov = OverlayTexture.NO_OVERLAY;
            float attackSwing = 0f;
            if (entity instanceof LivingEntity le) {
                if (le.hurtTime > 0) ov = OverlayTexture.pack(OverlayTexture.u(0f), OverlayTexture.v(true));
                attackSwing = le.getAttackAnim(pt);
            }

            ps.pushPose();
            // Face the direction the entity is moving/looking
            float bodyYaw = yaw;
            if (entity instanceof LivingEntity le) {
                bodyYaw = Mth.lerp(pt, le.yBodyRotO, le.yBodyRot);
            }
            ps.mulPose(Axis.YP.rotationDegrees(180f - bodyYaw));
            // Squash-and-stretch recoil on hit or attack lunge
            if (attackSwing > 0.01f) {
                float lunge = Mth.sin(attackSwing * (float) Math.PI);
                ps.translate(0, lunge * 0.12, lunge * 0.35);
                ps.mulPose(Axis.XP.rotationDegrees(lunge * 18f));
            }

            switch (kind) {
                case GOBLIN -> renderGoblin(vc, ps, t, walk, breath, move, light, ov);
                case MUD_FROG -> renderMudFrog(vc, ps, t, breath, move, light, ov);
                case CLOWN_SPIDER -> renderClownSpider(vc, ps, t, move, light, ov);
                case VORPAL_BUNNY -> renderBunny(vc, ps, t, walk, breath, move, false, light, ov);
                case EMUL -> renderBunny(vc, ps, t, walk, breath, move, true, light, ov);
                case VYSACHE -> renderVysache(vc, ps, t, walk, breath, light, ov);
                case RAVENOUS_SNAKE -> renderSnake(vc, ps, t, light, ov);
                case LYCAGON -> renderLycagon(vc, ps, t, walk, breath, light, ov);
                case WEZAEMON -> renderWezaemon(vc, ps, t, walk, breath, light, ov);
                case CTARNIDD -> renderCtarnidd(vc, ps, t, light, ov);
                case MUD_GLOB -> SLFMeshLib.ellipsoid(vc, ps, 0, 0.24f, 0, 0.24f, 0.22f, 0.24f, 6, 9, 0xFF7D6B4A, SLFMeshLib.Mat.BARK, light, ov);
                case ABYSSAL_ORB -> {
                    SLFMeshLib.ellipsoid(vc, ps, 0, 0.28f, 0, 0.26f, 0.26f, 0.26f, 7, 10, 0xFFD08AFF, SLFMeshLib.Mat.RUNE_VIOLET, 0xF000F0, ov);
                    ps.pushPose();
                    ps.translate(0, 0.28, 0);
                    ps.mulPose(Axis.YP.rotationDegrees(t * 45f));
                    SLFMeshLib.ring(vc, ps, 0.42f, 0.42f, 0.04f, 14, 5, 0xFF7CEEFF, SLFMeshLib.Mat.CRYSTAL, 0xF000F0, ov);
                    ps.popPose();
                }
                case CLEAR_SKY_BOLT -> {
                    ps.pushPose();
                    ps.translate(0, 0.28, 0);
                    ps.mulPose(Axis.ZP.rotationDegrees(t * 60f));
                    SLFMeshLib.beveledBlade(vc, ps, new Vector3f(0, -0.4f, 0), new Vector3f(0, 0, 0), new Vector3f(0, 0.65f, 0), 0.14f, 0.20f, 0.05f, 6, 0xFF66C8FF, 0xFFFFFFFF, SLFMeshLib.Mat.CRYSTAL, 0xF000F0, ov);
                    ps.popPose();
                }
            }
            ps.popPose();

            // World-space floating NPC interaction banner above Emul & Vysache
            if (kind == ModelKind.EMUL || kind == ModelKind.VYSACHE) {
                boolean near = Minecraft.getInstance().player != null
                    && Minecraft.getInstance().player.distanceTo(entity) < 18.0;
                if (near) {
                    String title = kind == ModelKind.EMUL ? "\u00a7e! \u00a7fEmul \u00a7b[F / RMB Talk]" : "\u00a76\u2692 \u00a7fVysache \u00a7b[F / RMB Forge]";
                    float labelY = kind == ModelKind.EMUL ? 2.15f : 3.45f;
                    renderFloatingLabel(ps, buf, title, labelY, light);
                }
            }
        }

        private void renderFloatingLabel(PoseStack ps, MultiBufferSource buf, String text, float y, int light) {
            Font font = this.getFont();
            ps.pushPose();
            ps.translate(0, y, 0);
            ps.mulPose(this.entityRenderDispatcher.cameraOrientation());
            ps.scale(-0.025f, -0.025f, 0.025f);
            Matrix4f m = ps.last().pose();
            float halfW = font.width(text) / 2f;
            font.drawInBatch(text, -halfW, 0, 0xFFFFFFFF, false, m, buf, Font.DisplayMode.NORMAL, 0xA0080C16, light);
            ps.popPose();
        }

        private void renderGoblin(VertexConsumer vc, PoseStack ps, float t, float walk, float breath, float move, int light, int ov) {
            // Legs
            SLFMeshLib.taperedTube(vc, ps, new Vector3f(-0.15f, 0.42f, 0), new Vector3f(-0.15f, 0.02f, walk * 0.28f), 0.10f, 0.075f, 7, 0xFF5D8A46, SLFMeshLib.Mat.CLAY, light, ov);
            SLFMeshLib.taperedTube(vc, ps, new Vector3f(0.15f, 0.42f, 0), new Vector3f(0.15f, 0.02f, -walk * 0.28f), 0.10f, 0.075f, 7, 0xFF5D8A46, SLFMeshLib.Mat.CLAY, light, ov);
            // Torso + tattered leather loincloth + belt
            SLFMeshLib.ellipsoid(vc, ps, 0, 0.66f + breath, 0, 0.28f, 0.30f, 0.22f, 7, 10, 0xFF6BA052, SLFMeshLib.Mat.CLAY, light, ov);
            SLFMeshLib.ellipsoid(vc, ps, 0, 0.46f, 0, 0.30f, 0.12f, 0.24f, 5, 8, 0xFF6B4834, SLFMeshLib.Mat.CLOTH, light, ov);
            // Head + snout + tusks + pointed ears + glowing amber anime eyes
            SLFMeshLib.ellipsoid(vc, ps, 0, 1.08f + breath, 0.05f, 0.26f, 0.23f, 0.25f, 8, 12, 0xFF78B458, SLFMeshLib.Mat.CLAY, light, ov);
            SLFMeshLib.animeEye(vc, ps, -0.10f, 1.12f + breath, 0.26f, 0.065f, 0xFFFFB830, light, ov);
            SLFMeshLib.animeEye(vc, ps, 0.10f, 1.12f + breath, 0.26f, 0.065f, 0xFFFFB830, light, ov);
            SLFMeshLib.taperedTube(vc, ps, new Vector3f(-0.22f, 1.12f + breath, 0), new Vector3f(-0.56f, 1.24f + breath, -0.06f), 0.07f, 0.015f, 6, 0xFF6BA052, SLFMeshLib.Mat.CLAY, light, ov);
            SLFMeshLib.taperedTube(vc, ps, new Vector3f(0.22f, 1.12f + breath, 0), new Vector3f(0.56f, 1.24f + breath, -0.06f), 0.07f, 0.015f, 6, 0xFF6BA052, SLFMeshLib.Mat.CLAY, light, ov);
            // Snarling tusks
            SLFMeshLib.taperedTube(vc, ps, new Vector3f(-0.08f, 0.96f + breath, 0.24f), new Vector3f(-0.08f, 1.04f + breath, 0.29f), 0.025f, 0.008f, 5, 0xFFFFFAF0, SLFMeshLib.Mat.CLAY, light, ov);
            SLFMeshLib.taperedTube(vc, ps, new Vector3f(0.08f, 0.96f + breath, 0.24f), new Vector3f(0.08f, 1.04f + breath, 0.29f), 0.025f, 0.008f, 5, 0xFFFFFAF0, SLFMeshLib.Mat.CLAY, light, ov);
            // Arms + wooden spiked club
            SLFMeshLib.taperedTube(vc, ps, new Vector3f(-0.28f, 0.80f + breath, 0), new Vector3f(-0.38f, 0.44f, 0.12f + walk * 0.2f), 0.075f, 0.06f, 6, 0xFF6BA052, SLFMeshLib.Mat.CLAY, light, ov);
            SLFMeshLib.taperedTube(vc, ps, new Vector3f(0.28f, 0.80f + breath, 0), new Vector3f(0.40f, 0.56f, 0.22f - walk * 0.25f), 0.075f, 0.06f, 6, 0xFF6BA052, SLFMeshLib.Mat.CLAY, light, ov);
            SLFMeshLib.taperedTube(vc, ps, new Vector3f(0.40f, 0.54f, 0.20f), new Vector3f(0.48f, 0.98f, 0.58f), 0.055f, 0.12f, 7, 0xFF8C6244, SLFMeshLib.Mat.BARK, light, ov);
        }

        private void renderMudFrog(VertexConsumer vc, PoseStack ps, float t, float breath, float move, int light, int ov) {
            float hop = Math.abs((float) Math.sin(t)) * 0.16f * (0.2f + move);
            float puff = 1f + (float) Math.sin(t * 1.4f) * 0.18f;
            // Broad toad body
            SLFMeshLib.ellipsoid(vc, ps, 0, 0.36f + hop, 0, 0.52f, 0.32f, 0.54f, 8, 12, 0xFF7D7856, SLFMeshLib.Mat.LEAVES, light, ov);
            // Inflating golden throat sac
            SLFMeshLib.ellipsoid(vc, ps, 0, 0.26f + hop, 0.38f, 0.28f * puff, 0.20f * puff, 0.22f * puff, 6, 9, 0xFFE6D48E, SLFMeshLib.Mat.CLAY, light, ov);
            // Expressive protruding frog eyes
            SLFMeshLib.animeEye(vc, ps, -0.26f, 0.66f + hop, 0.28f, 0.11f, 0xFFFFC838, light, ov);
            SLFMeshLib.animeEye(vc, ps, 0.26f, 0.66f + hop, 0.28f, 0.11f, 0xFFFFC838, light, ov);
            // Muscular bent hind legs
            SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(-0.36f, 0.30f + hop, -0.22f), new Vector3f(-0.68f, 0.42f + hop, -0.05f), new Vector3f(-0.56f, 0.04f, 0.12f), 0.13f, 0.07f, 6, 7, 0xFF5D583C, SLFMeshLib.Mat.LEAVES, light, ov);
            SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(0.36f, 0.30f + hop, -0.22f), new Vector3f(0.68f, 0.42f + hop, -0.05f), new Vector3f(0.56f, 0.04f, 0.12f), 0.13f, 0.07f, 6, 7, 0xFF5D583C, SLFMeshLib.Mat.LEAVES, light, ov);
        }

        private void renderClownSpider(VertexConsumer vc, PoseStack ps, float t, float move, int light, int ov) {
            // Harlequin striped crimson/cream abdomen + violet cephalothorax
            SLFMeshLib.ellipsoid(vc, ps, 0, 0.48f, -0.38f, 0.54f, 0.44f, 0.58f, 8, 12, 0xFFD93C66, SLFMeshLib.Mat.CLOTH, light, ov);
            SLFMeshLib.ellipsoid(vc, ps, 0, 0.52f, -0.38f, 0.55f, 0.12f, 0.16f, 5, 10, 0xFFFFE470, SLFMeshLib.Mat.GOLD, light, ov);
            SLFMeshLib.ellipsoid(vc, ps, 0, 0.44f, 0.30f, 0.30f, 0.24f, 0.30f, 7, 10, 0xFF342442, SLFMeshLib.Mat.ABYSS, light, ov);
            // Four gleaming clown-mask eyes
            SLFMeshLib.animeEye(vc, ps, -0.14f, 0.50f, 0.54f, 0.07f, 0xFFFF4868, light, ov);
            SLFMeshLib.animeEye(vc, ps, 0.14f, 0.50f, 0.54f, 0.07f, 0xFFFF4868, light, ov);
            SLFMeshLib.animeEye(vc, ps, -0.24f, 0.46f, 0.46f, 0.045f, 0xFF56E4FF, light, ov);
            SLFMeshLib.animeEye(vc, ps, 0.24f, 0.46f, 0.46f, 0.045f, 0xFF56E4FF, light, ov);
            // 8 segmented harlequin curved legs
            for (int side = -1; side <= 1; side += 2) {
                for (int i = 0; i < 4; i++) {
                    float sw = (float) Math.sin(t * 2.8f + i * 1.4f + side) * 0.18f * (0.25f + move);
                    float zBase = -0.18f + i * 0.18f;
                    int legCol = i % 2 == 0 ? 0xFF30243C : 0xFFF4DC64;
                    SLFMeshLib.bezierCurveTube(vc, ps,
                        new Vector3f(side * 0.24f, 0.44f, zBase),
                        new Vector3f(side * 0.80f, 0.94f + sw, zBase + 0.10f),
                        new Vector3f(side * 1.06f, 0.02f, zBase + (i - 1.5f) * 0.26f + sw),
                        0.068f, 0.024f, 6, 6, legCol, SLFMeshLib.Mat.LACQUER, light, ov);
                }
            }
        }

        private void renderBunny(VertexConsumer vc, PoseStack ps, float t, float walk, float breath, float move, boolean isEmul, int light, int ov) {
            float bob = isEmul ? Math.abs((float) Math.sin(t * 0.9f)) * 0.05f : Math.abs((float) Math.sin(t * 2.0f)) * 0.10f * move;
            int coat = isEmul ? 0xFFCC3248 : 0xFF9C3E46;
            int fur = isEmul ? 0xFFFFF8F2 : 0xFFF2ECE6;
            // Feet & boots
            SLFMeshLib.ellipsoid(vc, ps, -0.12f, 0.08f, walk * 0.15f + 0.04f, 0.10f, 0.08f, 0.15f, 5, 7, 0xFF3E2A28, SLFMeshLib.Mat.CLOTH, light, ov);
            SLFMeshLib.ellipsoid(vc, ps, 0.12f, 0.08f, -walk * 0.15f + 0.04f, 0.10f, 0.08f, 0.15f, 5, 7, 0xFF3E2A28, SLFMeshLib.Mat.CLOTH, light, ov);
            SLFMeshLib.taperedTube(vc, ps, new Vector3f(-0.12f, 0.34f + bob, 0), new Vector3f(-0.12f, 0.10f, walk * 0.14f), 0.09f, 0.075f, 7, fur, SLFMeshLib.Mat.BUNNY_FUR, light, ov);
            SLFMeshLib.taperedTube(vc, ps, new Vector3f(0.12f, 0.34f + bob, 0), new Vector3f(0.12f, 0.10f, -walk * 0.14f), 0.09f, 0.075f, 7, fur, SLFMeshLib.Mat.BUNNY_FUR, light, ov);
            // Tail puff
            SLFMeshLib.ellipsoid(vc, ps, 0, 0.36f + bob, -0.26f, 0.13f, 0.13f, 0.13f, 6, 8, 0xFFFFFFFF, SLFMeshLib.Mat.BUNNY_FUR, light, ov);
            // Stylish waistcoat torso + white shirt front + gold buttons
            SLFMeshLib.ellipsoid(vc, ps, 0, 0.60f + bob + breath, 0, 0.28f, 0.34f, 0.24f, 8, 12, coat, SLFMeshLib.Mat.CLOTH, light, ov);
            SLFMeshLib.ellipsoid(vc, ps, 0, 0.62f + bob + breath, 0.17f, 0.14f, 0.26f, 0.09f, 6, 8, 0xFFFFFDF8, SLFMeshLib.Mat.CLOTH, light, ov);
            SLFMeshLib.ellipsoid(vc, ps, 0, 0.80f + bob + breath, 0.21f, 0.10f, 0.06f, 0.05f, 4, 6, isEmul ? 0xFF3E88E2 : 0xFFFFCC4C, SLFMeshLib.Mat.GOLD, light, ov);
            // Waving arms (Emul greets the player!)
            float wave = isEmul ? (float) Math.sin(t * 2.2f) * 0.32f : walk * 0.3f;
            SLFMeshLib.taperedTube(vc, ps, new Vector3f(-0.27f, 0.72f + bob, 0), new Vector3f(-0.38f, 0.50f + bob, 0.14f - wave * 0.4f), 0.07f, 0.06f, 6, fur, SLFMeshLib.Mat.BUNNY_FUR, light, ov);
            SLFMeshLib.taperedTube(vc, ps, new Vector3f(0.27f, 0.72f + bob, 0), new Vector3f(0.42f, isEmul ? 0.94f + bob + wave * 0.22f : 0.48f + bob, 0.18f), 0.07f, 0.06f, 6, fur, SLFMeshLib.Mat.BUNNY_FUR, light, ov);
            // Fluffy round head + big ruby anime eyes + pink nose
            SLFMeshLib.ellipsoid(vc, ps, 0, 1.06f + bob + breath, 0.02f, 0.27f, 0.25f, 0.25f, 8, 12, fur, SLFMeshLib.Mat.BUNNY_FUR, light, ov);
            SLFMeshLib.animeEye(vc, ps, -0.10f, 1.08f + bob + breath, 0.24f, 0.075f, isEmul ? 0xFFE63058 : 0xFFD92B3A, light, ov);
            SLFMeshLib.animeEye(vc, ps, 0.10f, 1.08f + bob + breath, 0.24f, 0.075f, isEmul ? 0xFFE63058 : 0xFFD92B3A, light, ov);
            SLFMeshLib.ellipsoid(vc, ps, 0, 0.99f + bob + breath, 0.26f, 0.042f, 0.032f, 0.03f, 4, 6, 0xFFFF90B0, SLFMeshLib.Mat.CLAY, light, ov);
            // Expressive curved bunny ears with pink inner lining
            float earBob = (float) Math.sin(t * 1.5f) * 0.09f;
            SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(-0.14f, 1.24f + bob, 0), new Vector3f(-0.22f, 1.58f + bob, -0.05f), new Vector3f(-0.16f, 1.78f + bob, -0.22f + earBob), 0.075f, 0.028f, 6, 7, fur, SLFMeshLib.Mat.BUNNY_FUR, light, ov);
            SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(0.14f, 1.24f + bob, 0), new Vector3f(0.22f, 1.58f + bob, -0.05f), new Vector3f(0.16f, 1.78f + bob, -0.22f - earBob), 0.075f, 0.028f, 6, 7, fur, SLFMeshLib.Mat.BUNNY_FUR, light, ov);
            SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(-0.14f, 1.26f + bob, 0.04f), new Vector3f(-0.20f, 1.54f + bob, -0.01f), new Vector3f(-0.15f, 1.68f + bob, -0.15f + earBob), 0.04f, 0.015f, 5, 5, 0xFFFFA8C0, SLFMeshLib.Mat.CLAY, light, ov);
            SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(0.14f, 1.26f + bob, 0.04f), new Vector3f(0.20f, 1.54f + bob, -0.01f), new Vector3f(0.15f, 1.68f + bob, -0.15f - earBob), 0.04f, 0.015f, 5, 5, 0xFFFFA8C0, SLFMeshLib.Mat.CLAY, light, ov);
            if (isEmul) {
                // Emul's iconic mini top hat with gold band & Vorpal emblem
                SLFMeshLib.ellipsoid(vc, ps, 0, 1.30f + bob, 0.02f, 0.25f, 0.035f, 0.25f, 4, 12, 0xFF282230, SLFMeshLib.Mat.CLOTH, light, ov);
                SLFMeshLib.taperedTube(vc, ps, new Vector3f(0, 1.31f + bob, 0.02f), new Vector3f(0, 1.56f + bob, 0.02f), 0.14f, 0.16f, 10, 0xFF2A2434, SLFMeshLib.Mat.CLOTH, light, ov);
                SLFMeshLib.ellipsoid(vc, ps, 0, 1.36f + bob, 0.02f, 0.155f, 0.038f, 0.155f, 4, 10, 0xFFFFCF5E, SLFMeshLib.Mat.GOLD, light, ov);
            } else {
                // Vorpal Bunny mini cleaver blade!
                SLFMeshLib.beveledBlade(vc, ps, new Vector3f(0.42f, 0.48f + bob, 0.18f), new Vector3f(0.44f, 0.72f + bob, 0.40f), new Vector3f(0.40f, 0.88f + bob, 0.56f), 0.07f, 0.11f, 0.02f, 6, 0xFF566276, 0xFFFFFFFF, SLFMeshLib.Mat.STEEL, light, ov);
            }
        }

        private void renderVysache(VertexConsumer vc, PoseStack ps, float t, float walk, float breath, int light, int ov) {
            // Towering scarred Boss of Rabituza in dark kimono, golden sash, eyepatch & giant forge hammer!
            SLFMeshLib.taperedTube(vc, ps, new Vector3f(-0.28f, 0.65f, 0), new Vector3f(-0.30f, 0.04f, walk * 0.2f), 0.22f, 0.17f, 8, 0xFFEDE4D8, SLFMeshLib.Mat.BUNNY_FUR, light, ov);
            SLFMeshLib.taperedTube(vc, ps, new Vector3f(0.28f, 0.65f, 0), new Vector3f(0.30f, 0.04f, -walk * 0.2f), 0.22f, 0.17f, 8, 0xFFEDE4D8, SLFMeshLib.Mat.BUNNY_FUR, light, ov);
            SLFMeshLib.ellipsoid(vc, ps, 0, 1.24f + breath, 0, 0.62f, 0.76f, 0.46f, 9, 12, 0xFF3E302C, SLFMeshLib.Mat.CLOTH, light, ov);
            // White chest fur & golden obi sash
            SLFMeshLib.ellipsoid(vc, ps, 0, 1.48f + breath, 0.28f, 0.34f, 0.42f, 0.24f, 6, 9, 0xFFF2ECE4, SLFMeshLib.Mat.BUNNY_FUR, light, ov);
            SLFMeshLib.ellipsoid(vc, ps, 0, 0.96f + breath, 0, 0.65f, 0.16f, 0.48f, 5, 12, 0xFFE8B84E, SLFMeshLib.Mat.GOLD, light, ov);
            // Scarred head + eyepatch + glowing amber eye + swept-back ears
            SLFMeshLib.ellipsoid(vc, ps, 0, 2.22f + breath, 0.06f, 0.42f, 0.40f, 0.38f, 8, 12, 0xFFE6DDD2, SLFMeshLib.Mat.BUNNY_FUR, light, ov);
            SLFMeshLib.animeEye(vc, ps, 0.16f, 2.26f + breath, 0.40f, 0.085f, 0xFFFFB830, light, ov);
            // Black eyepatch strap across left eye
            SLFMeshLib.ellipsoid(vc, ps, -0.16f, 2.26f + breath, 0.40f, 0.12f, 0.11f, 0.05f, 4, 8, 0xFF1A161E, SLFMeshLib.Mat.CLOTH, light, ov);
            SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(-0.20f, 2.52f + breath, 0), new Vector3f(-0.34f, 2.98f + breath, -0.14f), new Vector3f(-0.26f, 3.22f + breath, -0.45f), 0.11f, 0.03f, 7, 7, 0xFFE6DDD2, SLFMeshLib.Mat.BUNNY_FUR, light, ov);
            SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(0.20f, 2.52f + breath, 0), new Vector3f(0.34f, 2.98f + breath, -0.14f), new Vector3f(0.26f, 3.22f + breath, -0.45f), 0.11f, 0.03f, 7, 7, 0xFFE6DDD2, SLFMeshLib.Mat.BUNNY_FUR, light, ov);
            // Muscular arms + giant glowing forge hammer
            SLFMeshLib.taperedTube(vc, ps, new Vector3f(-0.62f, 1.62f + breath, 0), new Vector3f(-0.78f, 0.94f, 0.28f), 0.18f, 0.14f, 8, 0xFFE6DDD2, SLFMeshLib.Mat.BUNNY_FUR, light, ov);
            SLFMeshLib.taperedTube(vc, ps, new Vector3f(0.62f, 1.62f + breath, 0), new Vector3f(0.84f, 1.02f, 0.34f), 0.18f, 0.14f, 8, 0xFFE6DDD2, SLFMeshLib.Mat.BUNNY_FUR, light, ov);
            SLFMeshLib.taperedTube(vc, ps, new Vector3f(0.84f, 0.42f, 0.45f), new Vector3f(0.84f, 2.18f, 0.45f), 0.07f, 0.07f, 6, 0xFF6E4B32, SLFMeshLib.Mat.BARK, light, ov);
            SLFMeshLib.box(vc, ps, 0.84f, 2.22f, 0.45f, 0.28f, 0.26f, 0.48f, 0xFF9AC8EE, SLFMeshLib.Mat.STEEL, light, ov);
            SLFMeshLib.box(vc, ps, 0.84f, 2.22f, 0.94f, 0.24f, 0.22f, 0.05f, 0xFFFFD874, SLFMeshLib.Mat.GOLD, 0xF000F0, ov);
        }

        private void renderSnake(VertexConsumer vc, PoseStack ps, float t, int light, int ov) {
            for (int i = 0; i < 12; i++) {
                float segT = i / 11f;
                float sx = (float) Math.sin(t * 1.6f - i * 0.62f) * 0.72f * segT;
                float sy = 0.42f + (i < 3 ? (3 - i) * 0.42f : 0f);
                float sz = 1.15f - i * 0.52f;
                float rad = 0.48f * (1f - segT * 0.62f);
                SLFMeshLib.ellipsoid(vc, ps, sx, sy, sz, rad * (i == 1 ? 1.45f : 1f), rad * 0.88f, rad * 1.15f, 7, 10,
                    i % 2 == 0 ? 0xFF448E54 : 0xFF285838, SLFMeshLib.Mat.ABYSS, light, ov);
            }
            SLFMeshLib.animeEye(vc, ps, -0.24f, 1.82f, 1.42f, 0.11f, 0xFFFFD84A, light, ov);
            SLFMeshLib.animeEye(vc, ps, 0.24f, 1.82f, 1.42f, 0.11f, 0xFFFFD84A, light, ov);
            // Flicking forked crimson tongue
            float flick = Math.max(0f, (float) Math.sin(t * 2.8f));
            if (flick > 0.2f) {
                SLFMeshLib.taperedTube(vc, ps, new Vector3f(0, 1.56f, 1.55f), new Vector3f(0, 1.52f, 1.55f + flick * 0.65f), 0.03f, 0.015f, 5, 0xFFFF3A58, SLFMeshLib.Mat.CRIMSON_METAL, 0xF000F0, ov);
            }
        }

        private void renderLycagon(VertexConsumer vc, PoseStack ps, float t, float walk, float breath, int light, int ov) {
            // Giant Nightslayer Shadow Wolf Colossus!
            SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(0, 1.85f, -1.75f), new Vector3f(0, 2.35f + breath, 0.1f), new Vector3f(0, 2.05f + breath, 1.65f), 0.80f, 1.05f, 10, 12, 0xFF1C2236, SLFMeshLib.Mat.WOLF_FUR, light, ov);
            // Glowing cyan spectral chest ribs / Lycagon markings
            for (int r = 0; r < 3; r++) {
                SLFMeshLib.ring(vc, ps, 0.88f, 0.82f, 0.06f, 16, 6, 0xFF56EEFF, SLFMeshLib.Mat.RUNE_CYAN, 0xF000F0, ov);
            }
            // Wolf head, hinged snarling snout, fangs & burning cyan eyes
            SLFMeshLib.ellipsoid(vc, ps, 0, 2.52f + breath, 2.15f, 0.74f, 0.64f, 0.88f, 8, 12, 0xFF161B2B, SLFMeshLib.Mat.WOLF_FUR, light, ov);
            SLFMeshLib.taperedTube(vc, ps, new Vector3f(0, 2.40f + breath, 2.65f), new Vector3f(0, 2.26f + breath, 3.55f), 0.42f, 0.20f, 9, 0xFF202840, SLFMeshLib.Mat.WOLF_FUR, light, ov);
            // Glowing fangs
            SLFMeshLib.taperedTube(vc, ps, new Vector3f(-0.20f, 2.22f + breath, 3.30f), new Vector3f(-0.20f, 1.98f + breath, 3.32f), 0.05f, 0.01f, 5, 0xFFFFFFFF, SLFMeshLib.Mat.CLAY, 0xF000F0, ov);
            SLFMeshLib.taperedTube(vc, ps, new Vector3f(0.20f, 2.22f + breath, 3.30f), new Vector3f(0.20f, 1.98f + breath, 3.32f), 0.05f, 0.01f, 5, 0xFFFFFFFF, SLFMeshLib.Mat.CLAY, 0xF000F0, ov);
            SLFMeshLib.animeEye(vc, ps, -0.32f, 2.68f + breath, 2.86f, 0.14f, 0xFF42F0FF, light, ov);
            SLFMeshLib.animeEye(vc, ps, 0.32f, 2.68f + breath, 2.86f, 0.14f, 0xFF42F0FF, light, ov);
            // Pointed wolf ears + jagged obsidian mane spikes
            SLFMeshLib.taperedTube(vc, ps, new Vector3f(-0.48f, 2.95f + breath, 1.95f), new Vector3f(-0.74f, 3.92f + breath, 1.62f), 0.22f, 0.035f, 7, 0xFF28324E, SLFMeshLib.Mat.WOLF_FUR, light, ov);
            SLFMeshLib.taperedTube(vc, ps, new Vector3f(0.48f, 2.95f + breath, 1.95f), new Vector3f(0.74f, 3.92f + breath, 1.62f), 0.22f, 0.035f, 7, 0xFF28324E, SLFMeshLib.Mat.WOLF_FUR, light, ov);
            for (int s = -2; s <= 2; s++) {
                SLFMeshLib.taperedTube(vc, ps, new Vector3f(s * 0.28f, 2.80f + breath, 1.2f), new Vector3f(s * 0.42f, 3.85f + breath, 0.4f), 0.18f, 0.03f, 6, 0xFF1F2844, SLFMeshLib.Mat.WOLF_FUR, light, ov);
            }
            // 4 articulated legs
            float[][] legs = {{-0.76f, 1.15f}, {0.76f, 1.15f}, {-0.68f, -1.25f}, {0.68f, -1.25f}};
            for (int i = 0; i < 4; i++) {
                float phase = walk * (i % 2 == 0 ? 0.65f : -0.65f);
                SLFMeshLib.bezierCurveTube(vc, ps,
                    new Vector3f(legs[i][0], 1.75f, legs[i][1]),
                    new Vector3f(legs[i][0] * 1.16f, 0.90f, legs[i][1] - 0.22f),
                    new Vector3f(legs[i][0], 0.04f, legs[i][1] + phase),
                    0.28f, 0.16f, 7, 8, 0xFF1F2740, SLFMeshLib.Mat.WOLF_FUR, light, ov);
                SLFMeshLib.ellipsoid(vc, ps, legs[i][0], 0.12f, legs[i][1] + phase + 0.12f, 0.22f, 0.12f, 0.28f, 5, 7, 0xFF42F0FF, SLFMeshLib.Mat.RUNE_CYAN, 0xF000F0, ov);
            }
            // 5 sweeping shadow-flame tails
            for (int k = -2; k <= 2; k++) {
                float tw = (float) Math.sin(t + k * 0.85f) * 0.68f;
                SLFMeshLib.bezierCurveTube(vc, ps,
                    new Vector3f(k * 0.20f, 1.92f, -1.95f),
                    new Vector3f(k * 0.85f + tw, 2.75f, -3.25f),
                    new Vector3f(k * 1.35f - tw * 0.5f, 3.65f, -4.25f),
                    0.26f, 0.055f, 8, 7, k == 0 ? 0xFF56EEFF : 0xFF202A48, SLFMeshLib.Mat.WOLF_FUR, k == 0 ? 0xF000F0 : light, ov);
            }
        }

        private void renderWezaemon(VertexConsumer vc, PoseStack ps, float t, float walk, float breath, int light, int ov) {
            // Mechanized Tombguard Samurai Colossus in ivory lacquered o-yoroi armor
            SLFMeshLib.taperedTube(vc, ps, new Vector3f(-0.36f, 1.05f, 0), new Vector3f(-0.40f, 0.02f, walk * 0.35f), 0.21f, 0.15f, 8, 0xFF4A628E, SLFMeshLib.Mat.LACQUER, light, ov);
            SLFMeshLib.taperedTube(vc, ps, new Vector3f(0.36f, 1.05f, 0), new Vector3f(0.40f, 0.02f, -walk * 0.35f), 0.21f, 0.15f, 8, 0xFF4A628E, SLFMeshLib.Mat.LACQUER, light, ov);
            SLFMeshLib.ellipsoid(vc, ps, 0, 1.56f + breath, 0, 0.68f, 0.84f, 0.48f, 9, 12, 0xFFD2DCEB, SLFMeshLib.Mat.LACQUER, light, ov);
            // Layered samurai shoulder armor (sode)
            SLFMeshLib.box(vc, ps, -0.82f, 1.98f + breath, 0, 0.28f, 0.40f, 0.36f, 0xFFDDE6F5, SLFMeshLib.Mat.LACQUER, light, ov);
            SLFMeshLib.box(vc, ps, 0.82f, 1.98f + breath, 0, 0.28f, 0.40f, 0.36f, 0xFFDDE6F5, SLFMeshLib.Mat.LACQUER, light, ov);
            // Head + curved golden kabuto horns + glowing cyan visor slit
            SLFMeshLib.ellipsoid(vc, ps, 0, 2.58f + breath, 0, 0.40f, 0.40f, 0.40f, 8, 12, 0xFFE2E9F5, SLFMeshLib.Mat.LACQUER, light, ov);
            SLFMeshLib.box(vc, ps, 0, 2.58f + breath, 0.34f, 0.26f, 0.06f, 0.08f, 0xFF7CEEFF, SLFMeshLib.Mat.RUNE_CYAN, 0xF000F0, ov);
            ps.pushPose();
            ps.translate(0, 2.75f + breath, 0.20f);
            SLFMeshLib.crescentBlade(vc, ps, 0.42f, 0.18f, 0.055f, 0.15f, 2.98f, 16, 0xFFFFCF5E, SLFMeshLib.Mat.GOLD, 0xF000F0, ov);
            ps.popPose();
            // Billowing tattered crimson samurai scarf
            float sc = (float) Math.sin(t * 2.0f) * 0.45f;
            SLFMeshLib.bezierCurveTube(vc, ps, new Vector3f(0, 2.25f + breath, -0.25f), new Vector3f(sc, 2.05f, -1.25f), new Vector3f(-sc * 0.7f, 1.55f, -2.35f), 0.22f, 0.05f, 7, 6, 0xFFC93246, SLFMeshLib.Mat.CLOTH, light, ov);
            // Rotating floating azure Clear Sky ring
            ps.pushPose();
            ps.translate(0, 2.05, -0.68);
            ps.mulPose(Axis.ZP.rotationDegrees(t * 18f));
            SLFMeshLib.ring(vc, ps, 1.95f, 1.95f, 0.09f, 24, 6, 0xFF7CEEFF, SLFMeshLib.Mat.RUNE_CYAN, 0xF000F0, ov);
            ps.popPose();
            // Massive drawn Clear Sky Odachi
            ps.pushPose();
            ps.translate(0.92, 1.52 + breath, 0.28);
            ps.mulPose(Axis.XP.rotationDegrees(-28f + (float) Math.sin(t * 2.2f) * 20f));
            SLFMeshLib.beveledBlade(vc, ps, new Vector3f(0, 0, 0), new Vector3f(0.18f, 1.25f, 0.22f), new Vector3f(0.48f, 2.75f, 0.58f), 0.12f, 0.16f, 0.04f, 12, 0xFF70C8FF, 0xFFFFFFFF, SLFMeshLib.Mat.CRYSTAL, 0xF000F0, ov);
            ps.popPose();
        }

        private void renderCtarnidd(VertexConsumer vc, PoseStack ps, float t, int light, int ov) {
            float bob = (float) Math.sin(t * 0.9f) * 0.38f;
            // Massive indigo-violet abyssal cephalopod mantle + glowing turquoise veins
            SLFMeshLib.ellipsoid(vc, ps, 0, 3.25f + bob, 0, 1.45f, 1.75f, 1.45f, 10, 14, 0xFF3E5E82, SLFMeshLib.Mat.ABYSS, light, ov);
            // Glowing kraken eye
            SLFMeshLib.animeEye(vc, ps, 0, 2.75f + bob, 1.38f, 0.34f, 0xFFFFD85C, light, ov);
            // Rotating inverted-gravity arcane magic ring
            ps.pushPose();
            ps.translate(0, 3.45f + bob, 0);
            ps.mulPose(Axis.XP.rotationDegrees(76f));
            ps.mulPose(Axis.ZP.rotationDegrees(t * 22f));
            SLFMeshLib.ring(vc, ps, 2.75f, 2.75f, 0.12f, 24, 6, 0xFFBC74FF, SLFMeshLib.Mat.RUNE_VIOLET, 0xF000F0, ov);
            ps.mulPose(Axis.YP.rotationDegrees(t * -18f));
            SLFMeshLib.ring(vc, ps, 2.15f, 2.15f, 0.08f, 20, 6, 0xFF6CF2E8, SLFMeshLib.Mat.RUNE_CYAN, 0xF000F0, ov);
            ps.popPose();
            // 8 undulating Bézier tentacles
            for (int i = 0; i < 8; i++) {
                float ang = i * (float) (Math.PI * 0.25);
                float wave = (float) Math.sin(t * 1.4f + i * 0.9f) * 0.72f;
                float cx = (float) Math.cos(ang), cz = (float) Math.sin(ang);
                SLFMeshLib.bezierCurveTube(vc, ps,
                    new Vector3f(cx * 0.80f, 2.25f + bob, cz * 0.80f),
                    new Vector3f(cx * (2.05f + wave * 0.5f), 1.15f, cz * (2.05f + wave * 0.5f)),
                    new Vector3f(cx * (2.95f - wave * 0.4f), 0.10f, cz * (2.95f - wave * 0.4f)),
                    0.28f, 0.06f, 9, 7,
                    i % 2 == 0 ? 0xFF4F8CA8 : 0xFF8C52B8, SLFMeshLib.Mat.ABYSS, light, ov);
            }
        }
    }

    private SLFEntityRenderers() {}
}
