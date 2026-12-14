package dev.regen.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.regen.Body;
import net.minecraft.util.Mth;

import static dev.regen.client.Shapes.*;

/** Draws what is inside a body part while it grows back: bone, then muscle, then skin, fed by cells. */
final class Anatomy {
    /** x0, y0, z0, x1, y1, z1 around the part's joint, in model pixels. */
    static float[] bounds(int part, boolean slim) {
        return switch (part) {
            case Body.HEAD -> new float[]{-4, -8, -4, 4, 0, 4};
            case Body.TORSO -> new float[]{-4, 0, -2, 4, 12, 2};
            case Body.RARM -> new float[]{slim ? -2 : -3, -2, -2, 1, 10, 2};
            case Body.LARM -> new float[]{-1, -2, -2, slim ? 2 : 3, 10, 2};
            default -> new float[]{-2, 0, -2, 2, 12, 2};
        };
    }

    private static float stage(float grow, float from, float to) {
        return Mth.clamp((grow - from) / (to - from), 0, 1);
    }

    /** Raw wound with the bone showing, at the height y. */
    static void stump(PoseStack pose, VertexConsumer out, float[] a, float y, int light) {
        float cx = (a[0] + a[3]) / 2, cz = (a[2] + a[5]) / 2, w = a[3] - a[0], d = a[5] - a[2];
        cube(pose, out, cx, y, cz, w * 0.94f, 0.7f, d * 0.94f, MUSCLE_DARK, light);
        cube(pose, out, cx, y, cz, w * 0.6f, 1.0f, d * 0.6f, MUSCLE, light);
        cube(pose, out, cx, y, cz, 1.3f, 2.0f, 1.3f, BONE, light);
        cube(pose, out, cx + 0.3f, y + 0.6f, cz, 0.6f, 1.2f, 0.6f, BONE, light);
        for (int i = 0; i < 4; i++)
            cube(pose, out, cx + Mth.sin(i * 2.1f) * w * 0.35f, y + 0.6f + (i % 2) * 0.5f, cz + Mth.cos(i * 1.7f) * d * 0.35f,
                    0.6f, 1.4f, 0.6f, i % 2 == 0 ? BLOOD : SINEW, light);
    }

    static void regrow(PoseStack pose, VertexConsumer out, int part, boolean slim, float grow, float age, int light, boolean alive) {
        float[] a = bounds(part, slim);
        float bone = stage(grow, 0.02f, 0.45f), muscle = stage(grow, 0.3f, 0.72f), skin = stage(grow, 0.7f, 1);
        if (skin < 0.98f) {
            if (part == Body.HEAD) skull(pose, out, bone, light);
            else if (part == Body.TORSO) ribs(pose, out, bone, age, light);
            else limb(pose, out, a, part >= Body.RLEG, bone, light);
        }
        if (muscle > 0 && skin < 0.95f) muscles(pose, out, part, a, muscle, skin, age, light);
        if (alive) cells(pose, out, part, a, grow, age);
    }

    private static void limb(PoseStack pose, VertexConsumer out, float[] a, boolean leg, float g, int light) {
        float cx = (a[0] + a[3]) / 2, top = a[1], len = a[4] - a[1], end = top + len * g;
        stump(pose, out, a, top, light);
        // upper bone
        float upper = Math.min(end, top + len * 0.45f);
        box(pose, out, cx - 0.65f, top, -0.65f, cx + 0.65f, upper, 0.65f, BONE, light);
        if (g > 0.45f) cube(pose, out, cx, top + len * 0.47f, 0, 2.1f, 1.3f, 2.1f, BONE, light);
        if (g > 0.5f) {
            float lo = top + len * 0.5f, hi = Math.min(end, top + len * 0.84f);
            box(pose, out, cx - 1.0f, lo, -0.45f, cx - 0.25f, hi, 0.45f, BONE, light);
            box(pose, out, cx + 0.3f, lo, -0.35f, cx + 0.9f, hi, 0.35f, BONE, light);
        }
        if (g > 0.86f) {
            float y = top + len * 0.86f;
            cube(pose, out, cx, y, 0, 2.4f, 0.8f, 1.6f, BONE, light);
            for (int i = 0; i < 4; i++) {
                float x = cx - 1.05f + i * 0.7f;
                if (leg) box(pose, out, x - 0.22f, y + 0.6f, -2.1f, x + 0.22f, y + 1.2f, 0.4f, BONE, light);
                else box(pose, out, x - 0.22f, y + 0.6f, -0.3f, x + 0.22f, y + 0.6f + len * 0.1f * stage(g, 0.86f, 1), 0.3f, BONE, light);
            }
        }
    }

    private static void skull(PoseStack pose, VertexConsumer out, float g, int light) {
        for (int i = 0; i < 3; i++)
            if (g > i * 0.08f) cube(pose, out, 0, -0.5f - i, 0.8f, 1.8f, 0.75f, 1.8f, BONE, light);
        if (g > 0.25f) {   // jaw and teeth
            box(pose, out, -2.6f, -2.6f, -3.2f, 2.6f, -1.6f, 0.5f, BONE, light);
            for (int i = 0; i < 6; i++) box(pose, out, -2.3f + i * 0.85f, -3.1f, -3.2f, -1.85f + i * 0.85f, -2.6f, -2.8f, BONE, light);
        }
        if (g > 0.4f) {
            float top = -3.2f - 4.3f * stage(g, 0.4f, 0.9f);
            box(pose, out, -3.2f, top, -2.6f, 3.2f, -3.2f, 3.2f, BONE, light);
            if (g > 0.6f) {   // eye sockets, nose, then the eyes themselves
                box(pose, out, -2.5f, -5.3f, -2.75f, -0.7f, -3.8f, -2.55f, 0xFF2A0A0A, light);
                box(pose, out, 0.7f, -5.3f, -2.75f, 2.5f, -3.8f, -2.55f, 0xFF2A0A0A, light);
                box(pose, out, -0.35f, -3.9f, -2.75f, 0.35f, -3.2f, -2.55f, 0xFF2A0A0A, light);
            }
            if (g > 0.85f) {
                for (int s = -1; s <= 1; s += 2) {
                    cube(pose, out, s * 1.6f, -4.55f, -2.9f, 1.1f, 1.0f, 0.4f, 0xFFF4F4F4, light);
                    cube(pose, out, s * 1.5f, -4.55f, -3.15f, 0.5f, 0.5f, 0.2f, 0xFF3A6AB0, light);
                }
            }
        }
    }

    private static void ribs(PoseStack pose, VertexConsumer out, float g, float age, int light) {
        // the spine is all that holds the two halves together
        for (int i = 0; i < 9; i++) cube(pose, out, 0, 0.8f + i * 1.3f, 1.0f, 1.5f, 1.0f, 1.3f, BONE, light);
        float[] a = bounds(Body.TORSO, false);
        stump(pose, out, a, 11.6f, light);
        stump(pose, out, a, 0.3f, light);
        box(pose, out, -4, 0.6f, -0.3f, 4, 1.4f, 0.6f, BONE, light);
        int ribs = (int) (g * 5.5f);
        for (int i = 0; i < ribs; i++) {
            float y = 2.2f + i * 1.3f, w = i == 4 ? 2.6f : 3.5f;
            for (int s = -1; s <= 1; s += 2) {
                box(pose, out, Math.min(0, s * w), y, 1.0f, Math.max(0, s * w), y + 0.55f, 1.6f, BONE, light);
                box(pose, out, s * w - 0.3f, y, -1.6f, s * w + 0.3f, y + 0.55f, 1.6f, BONE, light);
                box(pose, out, Math.min(s * 0.5f, s * w), y, -1.8f, Math.max(s * 0.5f, s * w), y + 0.55f, -1.3f, BONE, light);
            }
        }
        if (g > 0.6f) box(pose, out, -0.5f, 2.2f, -1.9f, 0.5f, 7.5f, -1.4f, BONE, light);
        // heart and coils
        float beat = 1 + 0.18f * Math.max(0, Mth.sin(age * 0.45f));
        cube(pose, out, 0.9f, 4.4f, -0.2f, 1.9f * beat, 2.1f * beat, 1.4f * beat, MUSCLE, light);
        if (g > 0.3f) {
            cube(pose, out, -1.7f, 4.4f, 0, 2.2f, 3.6f, 1.8f, ORGAN, light);
            for (int i = 0; i < 6; i++)
                cube(pose, out, Mth.sin(i * 2.4f) * 1.8f, 7.8f + i * 0.55f, Mth.cos(i * 1.9f) * 0.7f, 2.6f, 0.9f, 1.4f, i % 2 == 0 ? GUT : ORGAN, light);
        }
    }

    private static void muscles(PoseStack pose, VertexConsumer out, int part, float[] a, float g, float skin, float age, int light) {
        boolean head = part == Body.HEAD;
        float cx = (a[0] + a[3]) / 2, cz = (a[2] + a[5]) / 2, w = (a[3] - a[0]) / 2, d = (a[5] - a[2]) / 2;
        float len = a[4] - a[1];
        int strands = head || part == Body.TORSO ? 16 : 10;
        for (int i = 0; i < strands; i++) {
            // fibres creep out from the wound one after another
            float k = Mth.clamp(g * 1.6f - (i % 5) * 0.12f, 0, 1);
            if (k <= 0) continue;
            float angle = i * Mth.TWO_PI / strands;
            float x = cx + Mth.clamp(Mth.cos(angle) * 1.35f, -1, 1) * w * 0.8f;
            float z = cz + Mth.clamp(Mth.sin(angle) * 1.35f, -1, 1) * d * 0.8f;
            float thick = 0.45f + 0.35f * g;
            // whatever the new skin has already covered is no longer drawn
            float y0 = head ? a[4] - len * k * 0.95f : a[1] + len * skin;
            float y1 = head ? a[4] - len * skin : a[1] + len * k * 0.95f;
            if (y1 - y0 < 0.4f) continue;
            int color = i % 4 == 0 ? SINEW : i % 2 == 0 ? MUSCLE : MUSCLE_DARK;
            box(pose, out, x - thick, y0, z - thick, x + thick, y1, z + thick, color, light);
            float tip = head ? y0 : y1;
            cube(pose, out, x, tip, z, 0.5f + 0.2f * Mth.sin(age * 0.7f + i), 0.9f, 0.5f, CELL, light);
        }
    }

    /** Small glowing cells that swirl in, split in two and join the growing edge. */
    private static void cells(PoseStack pose, VertexConsumer out, int part, float[] a, float grow, float age) {
        float len = a[4] - a[1], cx = (a[0] + a[3]) / 2, cz = (a[2] + a[5]) / 2;
        boolean upward = part == Body.HEAD;
        float front = upward ? a[4] - len * grow : a[1] + len * grow;
        for (int i = 0; i < 14; i++) {
            float life = Mth.frac(age * 0.045f + i * 0.37f);
            float angle = i * 2.4f + age * 0.11f;
            float radius = (1 - life) * 5 + 1;
            float x = cx + Mth.cos(angle) * radius, z = cz + Mth.sin(angle) * radius;
            float y = front + Mth.sin(i * 5.3f + age * 0.08f) * (1 - life) * 4;
            float size = 0.25f + 0.4f * life, split = life > 0.55f ? (life - 0.55f) * 1.8f : 0;
            pose.pushPose();
            pose.translate(x / 16, y / 16, z / 16);
            pose.mulPose(Axis.YP.rotationDegrees(age * 9 + i * 40));
            cube(pose, out, -split, 0, 0, size, size, size, i % 3 == 0 ? CELL_BRIGHT : CELL, GLOW);
            if (split > 0) cube(pose, out, split, 0, 0, size, size, size, CELL, GLOW);
            pose.popPose();
        }
    }

    /** Pale raised lines left where a part has grown back. */
    static void scars(PoseStack pose, VertexConsumer out, int part, boolean slim, int count, int light) {
        float[] a = bounds(part, slim);
        float len = a[4] - a[1], out1 = 0.32f;
        if (count > 0 && part >= Body.RARM) {   // the join line
            float y = a[1] + len * 0.2f;
            for (int i = 0; i < 6; i++) {
                float x0 = a[0] + (a[3] - a[0]) * i / 6f, x1 = a[0] + (a[3] - a[0]) * (i + 1) / 6f, j = (i % 2) * 0.55f;
                box(pose, out, x0, y + j, a[2] - out1, x1, y + j + 0.4f, a[2] - out1 + 0.06f, SCAR, light);
                box(pose, out, x0, y + j, a[5] + out1 - 0.06f, x1, y + j + 0.4f, a[5] + out1, SCAR, light);
            }
            box(pose, out, a[0] - out1, y, a[2], a[0] - out1 + 0.06f, y + 0.4f, a[5], SCAR_DARK, light);
            box(pose, out, a[3] + out1 - 0.06f, y, a[2], a[3] + out1, y + 0.4f, a[5], SCAR_DARK, light);
        }
        for (int i = 0; i < count; i++) {
            int seed = part * 31 + i * 17 + 5;
            float x = a[0] + 1 + (seed * 7 % 11) / 11f * (a[3] - a[0] - 2);
            float y = a[1] + 1.5f + (seed * 5 % 13) / 13f * (len - 3);
            float z = i % 2 == 0 ? a[2] - out1 : a[5] + out1;
            pose.pushPose();
            pose.translate(x / 16, y / 16, z / 16);
            pose.mulPose(Axis.ZP.rotationDegrees((seed * 23 % 120) - 60));
            cube(pose, out, 0, 0, 0, 0.4f, 2.8f, 0.08f, SCAR_DARK, light);
            for (int k = -1; k <= 1; k++) cube(pose, out, 0, k * 0.9f, 0, 1.3f, 0.25f, 0.1f, SCAR, light);
            pose.popPose();
        }
    }
}
