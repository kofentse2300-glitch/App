package dev.regen.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.regen.Body;
import dev.regen.entity.Mech;
import dev.regen.entity.RocketArm;
import dev.regen.entity.SeveredPart;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

/** How severed parts, fired arms and the mech are drawn. */
public final class Renderers {
    /** A loose body part wearing its owner's skin, centred on the current position. */
    static void loosePart(PoseStack pose, MultiBufferSource buffers, int light, UUID owner, int part) {
        ResourceLocation skin = DefaultPlayerSkin.getDefaultSkin();
        boolean slim = false;
        var connection = Minecraft.getInstance().getConnection();
        if (owner != null && connection != null) {
            PlayerInfo info = connection.getPlayerInfo(owner);
            if (info != null) {
                skin = info.getSkinLocation();
                slim = "slim".equals(info.getModelName());
            }
        }
        RegenModel model = loose(slim);
        float[] a = Anatomy.bounds(part, slim);
        float cx = (a[0] + a[3]) / 2, cy = (a[1] + a[4]) / 2, cz = (a[2] + a[5]) / 2;
        pose.pushPose();
        pose.translate(-cx / 16, -cy / 16, -cz / 16);
        ModelPart p = model.part(part);
        p.setPos(0, 0, 0);
        p.xRot = p.yRot = p.zRot = 0;
        p.xScale = p.yScale = p.zScale = 1;
        p.visible = true;
        p.render(pose, buffers.getBuffer(RenderType.entityTranslucent(skin)), light, OverlayTexture.NO_OVERLAY);
        VertexConsumer out = Shapes.buffer(buffers);
        // bone and torn flesh at the end that came away
        if (part == Body.HEAD) Anatomy.stump(pose, out, a, a[4], light);
        else Anatomy.stump(pose, out, a, a[1], light);
        if (part == Body.TORSO) Anatomy.stump(pose, out, a, a[4], light);
        pose.popPose();
    }

    private static RegenModel wide, thin, dollWide, dollThin;

    static RegenModel ragdollModel(boolean slim) {
        if (dollWide == null) {
            var models = Minecraft.getInstance().getEntityModels();
            dollWide = new RegenModel(models.bakeLayer(ModelLayers.PLAYER), false);
            dollThin = new RegenModel(models.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        }
        return slim ? dollThin : dollWide;
    }

    private static RegenModel loose(boolean slim) {
        if (wide == null) {
            var models = Minecraft.getInstance().getEntityModels();
            wide = new RegenModel(models.bakeLayer(ModelLayers.PLAYER), false);
            thin = new RegenModel(models.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        }
        return slim ? thin : wide;
    }

    public static class Severed extends EntityRenderer<SeveredPart> {
        public Severed(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius = 0.2f;
        }

        @Override
        public void render(SeveredPart e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            pose.translate(0, 0.15, 0);
            pose.mulPose(Axis.YP.rotationDegrees(e.getId() * 47));
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partial, e.prevSpinZ, e.spinZ)));
            pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partial, e.prevSpinX, e.spinX)));
            pose.scale(0.9375f, -0.9375f, -0.9375f);
            loosePart(pose, buffers, light, e.owner(), e.part());
            pose.popPose();
            super.render(e, yaw, partial, pose, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(SeveredPart e) {
            return DefaultPlayerSkin.getDefaultSkin();
        }
    }

    public static class Arm extends EntityRenderer<RocketArm> {
        public Arm(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(RocketArm e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            var v = e.getDeltaMovement();
            float heading = (float) (Mth.atan2(v.x, v.z) * Mth.RAD_TO_DEG);
            float pitch = (float) (Mth.atan2(v.y, v.horizontalDistance()) * Mth.RAD_TO_DEG);
            float age = e.tickCount + partial;
            pose.pushPose();
            pose.translate(0, 0.2, 0);
            pose.mulPose(Axis.YP.rotationDegrees(heading));
            pose.mulPose(Axis.XP.rotationDegrees(-pitch));
            pose.mulPose(Axis.ZP.rotationDegrees(age * 28));
            pose.mulPose(Axis.XP.rotationDegrees(90));   // fist first
            loosePart(pose, buffers, light, e.owner(), e.part());
            VertexConsumer out = Shapes.buffer(buffers);
            for (int i = 0; i < 7; i++) {   // the jet of blood pushing it along
                float k = Mth.frac(age * 0.19f + i * 0.143f);
                Shapes.cube(pose, out, Mth.sin(i * 3 + age) * k * 3, -7 - k * 16, Mth.cos(i * 5 + age) * k * 3,
                        2.4f * (1 - k), 3.5f * (1 - k), 2.4f * (1 - k), i % 2 == 0 ? Shapes.BLOOD : Shapes.MUSCLE, Shapes.GLOW);
            }
            pose.popPose();
            super.render(e, yaw, partial, pose, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(RocketArm e) {
            return DefaultPlayerSkin.getDefaultSkin();
        }
    }

    public static class Giant extends EntityRenderer<Mech> {
        private final BlockRenderDispatcher blocks;
        private PoseStack pose;
        private MultiBufferSource buffers;
        private int light, piece;
        private float age;

        public Giant(EntityRendererProvider.Context context) {
            super(context);
            blocks = context.getBlockRenderDispatcher();
            shadowRadius = 1.6f;
        }

        /** One block of the body. While assembling, it flies up out of the ground into its place. */
        private void cube(BlockState state, float x, float y, float z, float sx, float sy, float sz, int glow) {
            int k = piece++;
            float t = Mth.clamp((age - k * 1.15f) / 16f, 0, 1);
            if (t <= 0) return;
            float ease = t * t * (3 - 2 * t), rest = 1 - ease;
            float angle = k * 2.4f, radius = 2.2f + (k % 4) * 0.6f;
            pose.pushPose();
            pose.translate(x + Mth.cos(angle) * radius * rest, y * ease + Mth.sin(t * Mth.PI) * 1.2f, z + Mth.sin(angle) * radius * rest);
            if (rest > 0) {
                pose.mulPose(Axis.YP.rotationDegrees(rest * 300));
                pose.mulPose(Axis.XP.rotationDegrees(rest * 200));
            }
            pose.scale(sx, sy, sz);
            pose.translate(-0.5, -0.5, -0.5);
            blocks.renderSingleBlock(state, pose, buffers, glow > 0 ? glow : light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }

        private void joint(float x, float y, float z, float degrees, Runnable inside) {
            pose.pushPose();
            pose.translate(x, y, z);
            pose.mulPose(Axis.XP.rotationDegrees(degrees));
            inside.run();
            pose.popPose();
        }

        @Override
        public void render(Mech e, float yaw, float partial, PoseStack stack, MultiBufferSource buf, int packedLight) {
            pose = stack;
            buffers = buf;
            light = packedLight;
            piece = 0;
            age = e.tickCount + partial;
            BlockState main = e.block(0), second = e.block(1), third = e.block(2), trim = e.block(3);
            float walk = e.walkAnimation.position(partial), speed = Math.min(1, e.walkAnimation.speed(partial));
            float swing = Mth.sin(walk * 0.55f) * speed;
            float punch = e.punching > 0 ? Mth.sin((Mech.PUNCH_TIME - e.punching + partial) / Mech.PUNCH_TIME * Mth.PI) : 0;
            float stomp = 0;
            if (e.stomping > 0) {
                float t = (Mech.STOMP_TIME - e.stomping + partial) / Mech.STOMP_TIME;
                stomp = t < 0.55f ? t / 0.55f : t < 0.65f ? 1 - (t - 0.55f) * 18 : -0.8f * (1 - t) / 0.35f;
            }
            float bob = Math.abs(Mth.cos(walk * 0.55f)) * speed * 0.12f + Mth.sin(age * 0.08f) * 0.03f;

            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot)));
            // legs
            for (int s = -1; s <= 1; s += 2) {
                float hip = swing * s * 32 - (s > 0 ? Math.max(0, stomp) * 55 : 0);
                float knee = Math.max(0, -swing * s) * 40 + (s > 0 ? Math.max(0, stomp) * 70 : 0);
                joint(s * 0.62f, 1.95f, 0, hip, () -> {
                    cube(main, 0, -0.45f, 0, 0.72f, 0.95f, 0.72f, 0);
                    joint(0, -0.95f, 0, knee, () -> {
                        cube(trim, 0, 0, 0.1f, 0.62f, 0.35f, 0.75f, 0);
                        cube(second, 0, -0.45f, 0, 0.85f, 0.85f, 0.85f, 0);
                        cube(third, 0, -0.85f, 0.22f, 1.0f, 0.32f, 1.35f, 0);
                    });
                });
            }
            pose.translate(0, bob - Math.max(0, -stomp) * 0.4f, 0);
            cube(third, 0, 2.05f, 0, 1.5f, 0.5f, 0.95f, 0);
            pose.pushPose();
            pose.translate(0, 2.3f, 0);
            pose.mulPose(Axis.YP.rotationDegrees(punch * (e.punchLeft() ? -22 : 22) + swing * 6));
            pose.mulPose(Axis.XP.rotationDegrees(Math.max(0, -stomp) * 30));
            cube(second, 0, 0.25f, 0, 1.3f, 0.6f, 1.0f, 0);
            cube(main, -0.55f, 0.95f, 0, 1.1f, 1.1f, 1.3f, 0);
            cube(main, 0.55f, 0.95f, 0, 1.1f, 1.1f, 1.3f, 0);
            cube(trim, 0, 1.5f, -0.35f, 1.5f, 0.5f, 0.7f, 0);
            cube(Blocks.SHROOMLIGHT.defaultBlockState(), 0, 0.95f, 0.62f + Mth.sin(age * 0.2f) * 0.02f, 0.5f, 0.5f, 0.2f, Shapes.GLOW);
            // head
            cube(second, 0, 1.9f, 0.05f, 0.85f, 0.75f, 0.85f, 0);
            cube(third, 0, 2.33f, 0, 0.95f, 0.18f, 0.95f, 0);
            cube(Blocks.REDSTONE_BLOCK.defaultBlockState(), -0.2f, 1.95f, 0.48f, 0.2f, 0.12f, 0.06f, Shapes.GLOW);
            cube(Blocks.REDSTONE_BLOCK.defaultBlockState(), 0.2f, 1.95f, 0.48f, 0.2f, 0.12f, 0.06f, Shapes.GLOW);
            // arms
            for (int s = -1; s <= 1; s += 2) {
                boolean punching = punch > 0 && (s > 0) == e.punchLeft();
                float reach = punching ? punch : 0;
                float raise = Math.max(0, stomp) * -150 + Math.min(0, stomp) * 50;
                float shoulder = -swing * s * 30 - reach * 95 + raise;
                cube(third, s * 1.45f, 1.35f, 0, 0.85f, 0.75f, 0.95f, 0);
                joint(s * 1.55f, 1.25f, 0, shoulder, () -> {
                    cube(main, 0, -0.55f, 0, 0.55f, 0.85f, 0.55f, 0);
                    joint(0, -1.0f, 0, -18 + reach * 18, () -> {
                        cube(second, 0, -0.45f - reach * 0.35f, 0, 0.75f, 0.95f, 0.75f, 0);
                        cube(trim, 0, -1.2f - reach * 0.7f, 0, 0.95f, 0.75f, 0.95f, 0);
                    });
                });
            }
            pose.popPose();
            pose.popPose();
            super.render(e, yaw, partial, stack, buf, packedLight);
        }

        @Override
        public ResourceLocation getTextureLocation(Mech e) {
            return net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS;
        }
    }
}
