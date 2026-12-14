package dev.regen.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.regen.Regenesis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Flat-coloured boxes, measured in model pixels, for bone, muscle, cells and scars. */
final class Shapes {
    static final int BONE = 0xFFE9E1C9, MARROW = 0xFF8E2A22, MUSCLE = 0xFFA81E1E, MUSCLE_DARK = 0xFF7A1014,
            SINEW = 0xFFD98C84, CELL = 0xFFFF8E9E, CELL_BRIGHT = 0xFFFFD9DE, SCAR = 0xFFC9857C, SCAR_DARK = 0xFF8F4E4A,
            ORGAN = 0xFFB4545C, GUT = 0xFFCC7F7A, BLOOD = 0xFF6E0406;
    static final int GLOW = 0xF000F0;
    private static final ResourceLocation WHITE = new ResourceLocation(Regenesis.ID, "textures/white.png");

    static VertexConsumer buffer(MultiBufferSource buffers) {
        return buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
    }

    static void box(PoseStack pose, VertexConsumer out, float x0, float y0, float z0, float x1, float y1, float z1, int color, int light) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        float a = x0 / 16, b = y0 / 16, c = z0 / 16, d = x1 / 16, e = y1 / 16, f = z1 / 16;
        face(out, m, n, color, light, 0, -1, 0, a, b, c, d, b, c, d, b, f, a, b, f);
        face(out, m, n, color, light, 0, 1, 0, a, e, f, d, e, f, d, e, c, a, e, c);
        face(out, m, n, color, light, 0, 0, -1, a, e, c, d, e, c, d, b, c, a, b, c);
        face(out, m, n, color, light, 0, 0, 1, a, b, f, d, b, f, d, e, f, a, e, f);
        face(out, m, n, color, light, -1, 0, 0, a, b, c, a, b, f, a, e, f, a, e, c);
        face(out, m, n, color, light, 1, 0, 0, d, e, c, d, e, f, d, b, f, d, b, c);
    }

    /** A box of the given size around a point. */
    static void cube(PoseStack pose, VertexConsumer out, float x, float y, float z, float sx, float sy, float sz, int color, int light) {
        box(pose, out, x - sx / 2, y - sy / 2, z - sz / 2, x + sx / 2, y + sy / 2, z + sz / 2, color, light);
    }

    private static void face(VertexConsumer out, Matrix4f m, Matrix3f n, int color, int light, float nx, float ny, float nz, float... p) {
        for (int i = 0; i < 4; i++)
            out.vertex(m, p[i * 3], p[i * 3 + 1], p[i * 3 + 2])
                    .color(color >> 16 & 255, color >> 8 & 255, color & 255, color >>> 24)
                    .uv(i == 1 || i == 2 ? 1 : 0, i > 1 ? 1 : 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                    .normal(n, nx, ny, nz).endVertex();
    }
}
