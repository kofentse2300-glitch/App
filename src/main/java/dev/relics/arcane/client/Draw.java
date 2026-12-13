package dev.relics.arcane.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.relics.arcane.ArcaneRelics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Small mesh toolkit: lit solid shapes and additive glowing shapes. */
public final class Draw {
    public static final ResourceLocation WHITE = new ResourceLocation(ArcaneRelics.ID, "textures/white.png");

    public static VertexConsumer solid(MultiBufferSource b) { return b.getBuffer(RenderType.entitySolid(WHITE)); }
    public static VertexConsumer glow(MultiBufferSource b) { return b.getBuffer(RenderType.lightning()); }

    private static void sv(VertexConsumer v, Matrix4f m, Matrix3f n, Vec3 p, Vec3 nv, int rgb, int light, float u, float w) {
        v.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, 255)
                .uv(u, w).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                .normal(n, (float) nv.x, (float) nv.y, (float) nv.z).endVertex();
    }

    public static void quad(PoseStack s, VertexConsumer v, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int rgb, int light) {
        Vec3 nv = b.subtract(a).cross(c.subtract(a)).normalize();
        Matrix4f m = s.last().pose();
        Matrix3f n = s.last().normal();
        sv(v, m, n, a, nv, rgb, light, 0, 0);
        sv(v, m, n, b, nv, rgb, light, 1, 0);
        sv(v, m, n, c, nv, rgb, light, 1, 1);
        sv(v, m, n, d, nv, rgb, light, 0, 1);
    }

    /** Glowing quad, drawn from both sides. */
    public static void gquad(PoseStack s, VertexConsumer v, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int rgb, int alpha) {
        Matrix4f m = s.last().pose();
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, bl = rgb & 255;
        for (Vec3 p : new Vec3[]{a, b, c, d, d, c, b, a})
            v.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(r, g, bl, alpha).endVertex();
    }

    public static void box(PoseStack s, VertexConsumer v, double x0, double y0, double z0, double x1, double y1, double z1, int rgb, int light) {
        Vec3 a = new Vec3(x0, y0, z0), b = new Vec3(x1, y0, z0), c = new Vec3(x1, y1, z0), d = new Vec3(x0, y1, z0);
        Vec3 e = new Vec3(x0, y0, z1), f = new Vec3(x1, y0, z1), g = new Vec3(x1, y1, z1), h = new Vec3(x0, y1, z1);
        quad(s, v, a, d, c, b, rgb, light);
        quad(s, v, e, f, g, h, rgb, light);
        quad(s, v, a, e, h, d, rgb, light);
        quad(s, v, b, c, g, f, rgb, light);
        quad(s, v, d, h, g, c, rgb, light);
        quad(s, v, a, b, f, e, rgb, light);
    }

    public static void cube(PoseStack s, VertexConsumer v, double r, int rgb, int light) {
        box(s, v, -r, -r, -r, r, r, r, rgb, light);
    }

    /** Eight-sided crystal. */
    public static void gem(PoseStack s, VertexConsumer v, double r, double h, int rgb, int light) {
        Vec3 top = new Vec3(0, h, 0), bot = new Vec3(0, -h, 0);
        Vec3[] ring = {new Vec3(r, 0, 0), new Vec3(0, 0, r), new Vec3(-r, 0, 0), new Vec3(0, 0, -r)};
        for (int i = 0; i < 4; i++) {
            Vec3 a = ring[i], b = ring[(i + 1) % 4];
            int shade = i % 2 == 0 ? rgb : darker(rgb);
            quad(s, v, a, top, top, b, shade, light);
            quad(s, v, b, bot, bot, a, shade, light);
        }
    }

    /** Glowing sphere made of latitude strips. */
    public static void sphere(PoseStack s, VertexConsumer v, double r, int rgb, int alpha, int lat, int lon, boolean dome) {
        for (int i = dome ? lat / 2 : 0; i < lat; i++) {
            double a0 = -Math.PI / 2 + Math.PI * i / lat, a1 = -Math.PI / 2 + Math.PI * (i + 1) / lat;
            for (int j = 0; j < lon; j++) {
                double b0 = Math.PI * 2 * j / lon, b1 = Math.PI * 2 * (j + 1) / lon;
                gquad(s, v, pt(r, a0, b0), pt(r, a0, b1), pt(r, a1, b1), pt(r, a1, b0), rgb, alpha);
            }
        }
    }

    public static Vec3 pt(double r, double lat, double lon) {
        return new Vec3(r * Math.cos(lat) * Math.cos(lon), r * Math.sin(lat), r * Math.cos(lat) * Math.sin(lon));
    }

    /** Flat glowing ring in the XZ plane. */
    public static void ring(PoseStack s, VertexConsumer v, double inner, double outer, int rgb, int alpha, int parts) {
        for (int i = 0; i < parts; i++) {
            double a = Math.PI * 2 * i / parts, b = Math.PI * 2 * (i + 1) / parts;
            gquad(s, v, new Vec3(Math.cos(a) * inner, 0, Math.sin(a) * inner), new Vec3(Math.cos(a) * outer, 0, Math.sin(a) * outer),
                    new Vec3(Math.cos(b) * outer, 0, Math.sin(b) * outer), new Vec3(Math.cos(b) * inner, 0, Math.sin(b) * inner), rgb, alpha);
        }
    }

    public static int darker(int rgb) {
        return ((rgb >> 16 & 255) * 3 / 4) << 16 | ((rgb >> 8 & 255) * 3 / 4) << 8 | (rgb & 255) * 3 / 4;
    }

    public static final int FULL = LightTexture.FULL_BRIGHT;
}
