package dev.regen.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.regen.Body;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

import java.util.HashMap;
import java.util.Map;

/**
 * A limp body: the trunk tumbles through the air, hits the ground, bounces and settles,
 * while every limb swings on its own spring, gets thrown about by the impact and sprawls.
 */
final class Ragdoll {
    static final class Limb {
        float x, z, vx, vz, px, pz;
        final String kind;
        final int side;

        Limb(String name) {
            kind = Models.kind(name) == null ? "tail" : Models.kind(name);
            side = name.contains("right") ? 1 : name.contains("left") ? -1 : (name.hashCode() & 1) * 2 - 1;
        }
    }

    float tilt, prevTilt, tiltSpeed;
    int age, landed, rising;
    boolean snapped, grounded;
    private final Map<String, Limb> limbs = new HashMap<>();
    private final RandomSource random = RandomSource.create();

    Ragdoll(float push) {
        tiltSpeed = push;
        for (String n : new String[]{"head", "right_arm", "left_arm", "right_leg", "left_leg"}) limb(n);
    }

    Limb limb(String name) {
        return limbs.computeIfAbsent(name, Limb::new);
    }

    void step(boolean onGround) {
        age++;
        prevTilt = tilt;
        boolean impact = onGround && !grounded;
        grounded = onGround;
        if (rising > 0) {
            float upright = Math.round(tilt / Mth.TWO_PI) * Mth.TWO_PI;
            tilt += (upright - tilt) * 0.3f;
        } else if (!onGround) {
            tiltSpeed = Mth.clamp(tiltSpeed + Math.signum(tiltSpeed == 0 ? 1 : tiltSpeed) * 0.012f, -0.32f, 0.32f);
            tilt += tiltSpeed;
        } else {
            // fall flat onto the nearest side, with one or two bounces
            float flat = Math.round((tilt + tiltSpeed * 6 - Mth.HALF_PI) / Mth.PI) * Mth.PI + Mth.HALF_PI;
            tiltSpeed += Math.signum(flat - tilt) * 0.065f;
            float next = tilt + tiltSpeed;
            if ((flat - tilt) * (flat - next) <= 0) {
                if (Math.abs(tiltSpeed) > 0.12f) kick(Math.abs(tiltSpeed) * 1.4f);
                next = flat;
                tiltSpeed = Math.abs(tiltSpeed) < 0.1f ? 0 : -tiltSpeed * 0.3f;
            }
            tilt = next;
        }
        if (impact) kick(0.45f);
        for (Limb l : limbs.values()) {
            float tx, tz, n = Mth.sin(age * 0.55f + l.side * 2 + l.kind.length());
            if (!onGround) {
                tx = switch (l.kind) {
                    case "arm" -> -2.3f + n * 0.9f;
                    case "leg" -> l.side * 0.7f + n * 0.6f;
                    case "head" -> -0.4f + n * 0.3f;
                    default -> n * 0.7f;
                };
                tz = switch (l.kind) {
                    case "arm" -> l.side * (1.1f + n * 0.4f);
                    case "leg" -> l.side * 0.3f;
                    case "wing" -> l.side * (0.5f + n * 0.7f);
                    default -> n * 0.25f;
                };
            } else {
                tx = switch (l.kind) {
                    case "arm" -> -0.5f - l.side * 0.9f;
                    case "leg" -> l.side * 0.22f;
                    case "head" -> 0.15f;
                    default -> 0.1f;
                };
                tz = switch (l.kind) {
                    case "arm" -> l.side * 1.2f;
                    case "leg" -> l.side * 0.38f;
                    case "head" -> 0.4f;
                    case "wing" -> l.side * 0.9f;
                    default -> 0;
                };
            }
            l.px = l.x;
            l.pz = l.z;
            l.vx = (l.vx + (tx - l.x) * 0.13f) * 0.8f;
            l.vz = (l.vz + (tz - l.z) * 0.13f) * 0.8f;
            l.x += l.vx;
            l.z += l.vz;
        }
    }

    private void kick(float force) {
        for (Limb l : limbs.values()) {
            l.vx += (random.nextFloat() - 0.5f) * force;
            l.vz += (random.nextFloat() - 0.5f) * force;
        }
    }

    /** Puts the pose stack where a model of this height should be drawn, feet at its origin. */
    void place(PoseStack pose, float yaw, float height, float partial) {
        float t = Mth.lerp(partial, prevTilt, tilt);
        float thick = Math.min(0.2f, height / 4);
        pose.translate(0, thick + (height / 2 - thick) * Math.abs(Mth.cos(t)), 0);
        pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        pose.mulPose(Axis.XP.rotation(t));
        pose.translate(0, -height / 2, 0);
    }

    private static void modelSpace(PoseStack pose, float scale) {
        pose.scale(-scale, -scale, scale);
        pose.translate(0, -1.501, 0);
    }

    private void bend(ModelPart p, String name, float partial) {
        Limb l = limb(name);
        p.xRot += Mth.lerp(partial, l.px, l.x);
        p.zRot += Mth.lerp(partial, l.pz, l.z);
        if (snapped && l.kind.equals("head")) {
            p.zRot += 1.75f;
            p.yRot += 0.6f;
        }
    }

    /** Any mob's model with every limb loose. */
    void drawMob(PoseStack pose, MultiBufferSource buffers, int light, Models.Tree tree, ResourceLocation texture, float scale, float partial) {
        tree.root().getAllParts().forEach(ModelPart::resetPose);
        for (String path : tree.paths()) {
            String name = path.substring(path.lastIndexOf('/') + 1);
            String kind = Models.kind(name);
            String parent = path.substring(0, path.lastIndexOf('/'));
            // tips and joints follow the limb they belong to
            if (kind == null || kind.equals(Models.kind(parent.substring(parent.lastIndexOf('/') + 1)))) continue;
            bend(tree.at(path), name, partial);
        }
        pose.pushPose();
        modelSpace(pose, scale);
        tree.root().render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    /**
     * The player's own body. grow is below 1 for parts that are growing or rotting; rot darkens the skin.
     */
    void drawPlayer(PoseStack pose, MultiBufferSource buffers, int light, ResourceLocation skin, boolean slim,
                    boolean[] gone, float[] grow, int[] scars, float rot, boolean alive, float partial) {
        RegenModel m = Renderers.ragdollModel(slim);
        String[] names = {"head", "body", "right_arm", "left_arm", "right_leg", "left_leg"};
        for (int i = 0; i < Body.PARTS; i++) {
            ModelPart p = m.part(i);
            p.resetPose();
            p.xScale = p.yScale = p.zScale = 1;
            p.visible = true;
            if (i != Body.TORSO) bend(p, names[i], partial);
            if (gone[i]) {
                float s = (grow[i] - 0.7f) / 0.3f;
                p.visible = s > 0;
                p.yScale = Mth.clamp(s, 0.001f, 1);
            }
            ModelPart o = m.overlay(i);
            o.copyFrom(p);
            o.visible = p.visible;
        }
        pose.pushPose();
        modelSpace(pose, 0.9375f);
        VertexConsumer flesh = buffers.getBuffer(RenderType.entityTranslucent(skin));
        float r = 1 - 0.45f * rot, g = 1 - 0.3f * rot, b = 1 - 0.55f * rot;
        for (int i = 0; i < Body.PARTS; i++) {
            m.part(i).render(pose, flesh, light, OverlayTexture.NO_OVERLAY, r, g, b, 1);
            m.overlay(i).render(pose, flesh, light, OverlayTexture.NO_OVERLAY, r, g, b, 1);
        }
        VertexConsumer out = Shapes.buffer(buffers);
        for (int i = 0; i < Body.PARTS; i++) {
            if (!gone[i] && scars[i] == 0) continue;
            ModelPart p = m.part(i);
            p.xScale = p.yScale = p.zScale = 1;
            pose.pushPose();
            p.translateAndRotate(pose);
            if (gone[i]) Anatomy.regrow(pose, out, i, slim, grow[i], age + partial, light, alive);
            else Anatomy.scars(pose, out, i, slim, scars[i], light);
            pose.popPose();
        }
        pose.popPose();
    }
}
