package dev.saint.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.saint.entity.SpireEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Draws the diamond spires as true cones with faceted, glowing sides. */
public class SpireRenderer extends EntityRenderer<SpireEntity> {
    public SpireRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        shadowRadius = 0;
    }

    @Override
    public ResourceLocation getTextureLocation(SpireEntity e) {
        return FormLayer.WHITE;
    }

    private static float hash(int i) {
        float x = Mth.sin(i * 12.9898f) * 43758.547f;
        return x - (float) Math.floor(x);
    }

    @Override
    public void render(SpireEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        float t = e.age + pt;
        int life = e.life();
        float grow = Mth.clamp(t / 4f, 0, 1);
        grow = 1 - (1 - grow) * (1 - grow) * (1 - grow);
        if (t > 4 && t < 9) grow += Mth.sin((t - 4) / 5f * Mth.PI) * 0.06f;
        float shrink = Mth.clamp((life - t) / 8f, 0, 1);
        float h = e.height() * grow * shrink;
        float r = e.radius() * (0.55f + 0.45f * grow) * (0.4f + 0.6f * shrink);
        if (h < 0.05f) return;
        ps.pushPose();
        cone(ps, buf.getBuffer(RenderType.entityTranslucentEmissive(FormLayer.WHITE)), r, h, 0.50f, 0.92f, 1f, 0.72f, 0, 16);
        cone(ps, buf.getBuffer(RenderType.entityTranslucentEmissive(FormLayer.WHITE)), r * 0.55f, h * 1.02f, 0.9f, 1f, 1f, 0.95f, 5, 16);
        ps.popPose();
    }

    private static void cone(PoseStack ps, VertexConsumer vc, float r, float h, float cr, float cg, float cb, float ca, int seed, int n) {
        Matrix4f m = ps.last().pose();
        Matrix3f nm = ps.last().normal();
        float tilt = r / h;
        for (int i = 0; i < n; i++) {
            float a0 = (float) (i * Math.PI * 2 / n), a1 = (float) ((i + 1) * Math.PI * 2 / n);
            float r0 = r * (0.86f + 0.28f * hash(i + seed)), r1 = r * (0.86f + 0.28f * hash(i + 1 + seed));
            if (i + 1 == n) r1 = r * (0.86f + 0.28f * hash(seed));
            float x0 = Mth.cos(a0) * r0, z0 = Mth.sin(a0) * r0, x1 = Mth.cos(a1) * r1, z1 = Mth.sin(a1) * r1;
            float am = (a0 + a1) * 0.5f;
            float shade = 0.62f + 0.38f * (0.5f + 0.5f * Mth.cos(am - 0.8f));
            float nx = Mth.cos(am), nz = Mth.sin(am), ny = tilt;
            float len = Mth.sqrt(nx * nx + ny * ny + nz * nz);
            nx /= len;
            ny /= len;
            nz /= len;
            float tipJit = 0.06f * (hash(i + seed + 40) - 0.5f);
            side(vc, m, nm, x0, 0, z0, x1, 0, z1, tipJit, h, tipJit, cr * shade, cg * shade, cb * shade, ca, nx, ny, nz);
        }
        // a glowing ring at the foot
        float rr = r * 1.15f;
        for (int i = 0; i < n; i++) {
            float a0 = (float) (i * Math.PI * 2 / n), a1 = (float) ((i + 1) * Math.PI * 2 / n);
            quad(vc, m, nm, Mth.cos(a0) * rr, 0.02f, Mth.sin(a0) * rr, Mth.cos(a1) * rr, 0.02f, Mth.sin(a1) * rr,
                    Mth.cos(a1) * r * 0.6f, 0.02f, Mth.sin(a1) * r * 0.6f, Mth.cos(a0) * r * 0.6f, 0.02f, Mth.sin(a0) * r * 0.6f,
                    0.8f, 1f, 1f, 0.5f * ca);
        }
    }

    private static void side(VertexConsumer vc, Matrix4f m, Matrix3f nm, float x0, float y0, float z0, float x1, float y1, float z1, float ax, float ay, float az,
                             float r, float g, float b, float a, float nx, float ny, float nz) {
        v(vc, m, nm, x0, y0, z0, r, g, b, a, 0, 1, nx, ny, nz);
        v(vc, m, nm, x1, y1, z1, r, g, b, a, 1, 1, nx, ny, nz);
        v(vc, m, nm, ax, ay, az, r * 1.2f, g * 1.1f, b, a, 1, 0, nx, ny, nz);
        v(vc, m, nm, ax, ay, az, r * 1.2f, g * 1.1f, b, a, 0, 0, nx, ny, nz);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f nm, float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3,
                             float r, float g, float b, float a) {
        v(vc, m, nm, x0, y0, z0, r, g, b, a, 0, 0, 0, 1, 0);
        v(vc, m, nm, x1, y1, z1, r, g, b, a, 1, 0, 0, 1, 0);
        v(vc, m, nm, x2, y2, z2, r, g, b, a, 1, 1, 0, 1, 0);
        v(vc, m, nm, x3, y3, z3, r, g, b, a, 0, 1, 0, 1, 0);
    }

    private static void v(VertexConsumer vc, Matrix4f m, Matrix3f nm, float x, float y, float z, float r, float g, float b, float a, float u, float vv, float nx, float ny, float nz) {
        vc.vertex(m, x, y, z).color(Mth.clamp(r, 0, 1), Mth.clamp(g, 0, 1), Mth.clamp(b, 0, 1), a).uv(u, vv).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(nm, nx, ny, nz).endVertex();
    }
}
