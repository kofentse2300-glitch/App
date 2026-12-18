package com.godshand.client.fx;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

/**
 * Custom OpenGL geometry builders with directional + Fresnel rim shading for sculpted
 * 3D models, planetary globes, blood clot spheres, and realistic volumetric VFX.
 */
public final class MeshPrimitives {
    private static final Vector3f LIGHT_DIR = new Vector3f(0.45f, 0.78f, 0.42f).normalize();

    private MeshPrimitives() {}

    public static void useAdditiveBlend() {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
    }

    public static void useAlphaBlend() {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
    }

    public static void drawSolidBox(BufferBuilder buf, Matrix4f m,
                                    float x0, float y0, float z0,
                                    float x1, float y1, float z1,
                                    float r, float g, float b, float a) {
        // Front (+Z)
        shadedQuad(buf, m, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1, r, g, b, a);
        // Back (-Z)
        shadedQuad(buf, m, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, -1, r, g, b, a);
        // Left (-X)
        shadedQuad(buf, m, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0, r, g, b, a);
        // Right (+X)
        shadedQuad(buf, m, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1, 0, 0, r, g, b, a);
        // Top (+Y)
        shadedQuad(buf, m, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0, 1, 0, r, g, b, a);
        // Bottom (-Y)
        shadedQuad(buf, m, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0, r, g, b, a);
    }

    public static void drawTaperedBox(BufferBuilder buf, Matrix4f m,
                                      float bx0, float bz0, float bx1, float bz1, float y0,
                                      float tx0, float tz0, float tx1, float tz1, float y1,
                                      float r, float g, float b, float a) {
        // Front (+Z)
        shadedQuad(buf, m, bx0, y0, bz1, bx1, y0, bz1, tx1, y1, tz1, tx0, y1, tz1, 0, 0.25f, 0.96f, r, g, b, a);
        // Back (-Z)
        shadedQuad(buf, m, bx1, y0, bz0, bx0, y0, bz0, tx0, y1, tz0, tx1, y1, tz0, 0, 0.25f, -0.96f, r, g, b, a);
        // Left (-X)
        shadedQuad(buf, m, bx0, y0, bz0, bx0, y0, bz1, tx0, y1, tz1, tx0, y1, tz0, -0.96f, 0.25f, 0, r, g, b, a);
        // Right (+X)
        shadedQuad(buf, m, bx1, y0, bz1, bx1, y0, bz0, tx1, y1, tz0, tx1, y1, tz1, 0.96f, 0.25f, 0, r, g, b, a);
        // Top (+Y)
        shadedQuad(buf, m, tx0, y1, tz1, tx1, y1, tz1, tx1, y1, tz0, tx0, y1, tz0, 0, 1, 0, r, g, b, a);
        // Bottom (-Y)
        shadedQuad(buf, m, bx0, y0, bz0, bx1, y0, bz0, bx1, y0, bz1, bx0, y0, bz1, 0, -1, 0, r, g, b, a);
    }

    public static void drawOctahedron(BufferBuilder buf, Matrix4f m, float radius,
                                      float r, float g, float b, float a) {
        float[][] top = {{0, radius, 0}, {0, -radius, 0}};
        float[][] ring = {
                {radius, 0, 0}, {0, 0, radius}, {-radius, 0, 0}, {0, 0, -radius}
        };
        for (int i = 0; i < 4; i++) {
            float[] a1 = ring[i];
            float[] a2 = ring[(i + 1) % 4];
            float nx = (a1[0] + a2[0]) * 0.5f;
            float nz = (a1[2] + a2[2]) * 0.5f;
            float shadeTop = shade(nx, radius * 0.65f, nz);
            float shadeBot = shade(nx, -radius * 0.65f, nz);
            tri(buf, m, top[0], a1, a2, r * shadeTop, g * shadeTop, b * shadeTop, a);
            tri(buf, m, top[1], a2, a1, r * shadeBot, g * shadeBot, b * shadeBot, a);
        }
    }

    public static void drawTorus(BufferBuilder buf, Matrix4f m, float majorR, float minorR,
                                 int majorSegs, int minorSegs,
                                 float r, float g, float b, float a) {
        for (int i = 0; i < majorSegs; i++) {
            double u0 = (Math.PI * 2.0 * i) / majorSegs;
            double u1 = (Math.PI * 2.0 * (i + 1)) / majorSegs;
            float cu0 = (float) Math.cos(u0), su0 = (float) Math.sin(u0);
            float cu1 = (float) Math.cos(u1), su1 = (float) Math.sin(u1);
            for (int j = 0; j < minorSegs; j++) {
                double v0 = (Math.PI * 2.0 * j) / minorSegs;
                double v1 = (Math.PI * 2.0 * (j + 1)) / minorSegs;
                float cv0 = (float) Math.cos(v0), sv0 = (float) Math.sin(v0);
                float cv1 = (float) Math.cos(v1), sv1 = (float) Math.sin(v1);

                float x00 = (majorR + minorR * cv0) * cu0, y00 = minorR * sv0, z00 = (majorR + minorR * cv0) * su0;
                float x10 = (majorR + minorR * cv0) * cu1, y10 = minorR * sv0, z10 = (majorR + minorR * cv0) * su1;
                float x11 = (majorR + minorR * cv1) * cu1, y11 = minorR * sv1, z11 = (majorR + minorR * cv1) * su1;
                float x01 = (majorR + minorR * cv1) * cu0, y01 = minorR * sv1, z01 = (majorR + minorR * cv1) * su0;

                float nx = cv0 * cu0, ny = sv0, nz = cv0 * su0;
                float sh = shade(nx, ny, nz);
                buf.vertex(m, x00, y00, z00).color(r * sh, g * sh, b * sh, a).endVertex();
                buf.vertex(m, x10, y10, z10).color(r * sh, g * sh, b * sh, a).endVertex();
                buf.vertex(m, x11, y11, z11).color(r * sh, g * sh, b * sh, a).endVertex();
                buf.vertex(m, x01, y01, z01).color(r * sh, g * sh, b * sh, a).endVertex();
            }
        }
    }

    public static void drawTexturedSphere(Matrix4f m, ResourceLocation tex, float radius,
                                          int stacks, int slices,
                                          float r, float g, float b, float a,
                                          float wobbleAmp, float time,
                                          boolean lit, float lightX, float lightY, float lightZ) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, tex);
        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int i = 0; i < stacks; i++) {
            float v0 = (float) i / stacks;
            float v1 = (float) (i + 1) / stacks;
            double phi0 = Math.PI * v0;
            double phi1 = Math.PI * v1;

            for (int j = 0; j < slices; j++) {
                float u0 = (float) j / slices;
                float u1 = (float) (j + 1) / slices;
                double th0 = Math.PI * 2.0 * u0;
                double th1 = Math.PI * 2.0 * u1;

                emitSphereVert(buf, m, radius, phi0, th0, u0, v0, r, g, b, a, wobbleAmp, time, lit, lightX, lightY, lightZ);
                emitSphereVert(buf, m, radius, phi1, th0, u0, v1, r, g, b, a, wobbleAmp, time, lit, lightX, lightY, lightZ);
                emitSphereVert(buf, m, radius, phi1, th1, u1, v1, r, g, b, a, wobbleAmp, time, lit, lightX, lightY, lightZ);
                emitSphereVert(buf, m, radius, phi0, th1, u1, v0, r, g, b, a, wobbleAmp, time, lit, lightX, lightY, lightZ);
            }
        }
        tess.end();
    }

    private static void emitSphereVert(BufferBuilder buf, Matrix4f m, float radius,
                                       double phi, double theta, float u, float v,
                                       float r, float g, float b, float a,
                                       float wobbleAmp, float time,
                                       boolean lit, float lx, float ly, float lz) {
        float nx = (float) (Math.sin(phi) * Math.cos(theta));
        float ny = (float) Math.cos(phi);
        float nz = (float) (Math.sin(phi) * Math.sin(theta));
        float disp = radius;
        if (wobbleAmp > 0.0001f) {
            float w = (float) (Math.sin(nx * 5.3 + time * 2.8) * Math.cos(ny * 4.7 - time * 2.1)
                    + Math.sin(nz * 6.2 + time * 3.6) * 0.5);
            disp += wobbleAmp * w;
        }
        float sh = 1.0f;
        if (lit) {
            float dot = nx * lx + ny * ly + nz * lz;
            float ambient = 0.22f;
            float diffuse = Math.max(0.0f, dot) * 0.85f;
            float rim = (float) Math.pow(Math.max(0.0f, 1.0f - Math.abs(nz)), 3.0) * 0.18f;
            sh = Math.min(1.25f, ambient + diffuse + rim);
        }
        buf.vertex(m, nx * disp, ny * disp, nz * disp)
                .uv(u, v)
                .color(Math.min(1.0f, r * sh), Math.min(1.0f, g * sh), Math.min(1.0f, b * sh), a)
                .endVertex();
    }

    public static void drawDisplacedAsteroid(Matrix4f m, ResourceLocation tex, float radius,
                                             int stacks, int slices, long seed,
                                             float glowBoost) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, tex);
        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float s = (seed & 1023L) * 0.013f;

        for (int i = 0; i < stacks; i++) {
            float v0 = (float) i / stacks;
            float v1 = (float) (i + 1) / stacks;
            double phi0 = Math.PI * v0;
            double phi1 = Math.PI * v1;
            for (int j = 0; j < slices; j++) {
                float u0 = (float) j / slices;
                float u1 = (float) (j + 1) / slices;
                double th0 = Math.PI * 2.0 * u0;
                double th1 = Math.PI * 2.0 * u1;

                emitRockVert(buf, m, radius, phi0, th0, u0, v0, s, glowBoost);
                emitRockVert(buf, m, radius, phi1, th0, u0, v1, s, glowBoost);
                emitRockVert(buf, m, radius, phi1, th1, u1, v1, s, glowBoost);
                emitRockVert(buf, m, radius, phi0, th1, u1, v0, s, glowBoost);
            }
        }
        tess.end();
    }

    private static void emitRockVert(BufferBuilder buf, Matrix4f m, float radius,
                                     double phi, double theta, float u, float v, float s, float glowBoost) {
        float nx = (float) (Math.sin(phi) * Math.cos(theta));
        float ny = (float) Math.cos(phi);
        float nz = (float) (Math.sin(phi) * Math.sin(theta));
        float crag = (float) (Math.sin(nx * 3.1 + s) * Math.cos(ny * 2.9 - s)
                + 0.45 * Math.sin(nz * 5.7 + nx * 4.2 + s * 2.0));
        float disp = radius * (0.86f + 0.19f * crag);
        float sh = Math.min(1.4f, 0.52f + Math.max(0.0f, nx * 0.5f + ny * 0.7f + nz * 0.35f) * 0.65f + glowBoost);
        float r = Math.min(1.0f, sh * (1.0f + glowBoost * 0.5f));
        float g = Math.min(1.0f, sh * (0.94f + glowBoost * 0.15f));
        float b = Math.min(1.0f, sh * 0.88f);
        buf.vertex(m, nx * disp, ny * disp, nz * disp).uv(u, v).color(r, g, b, 1.0f).endVertex();
    }

    public static void drawBillboard(PoseStack poseStack, Camera camera,
                                     double wx, double wy, double wz,
                                     float size, float roll,
                                     float r, float g, float b, float a) {
        poseStack.pushPose();
        Vec3 camPos = camera.getPosition();
        poseStack.translate(wx - camPos.x, wy - camPos.y, wz - camPos.z);
        poseStack.mulPose(camera.rotation());
        if (roll != 0.0f) {
            poseStack.mulPose(com.mojang.math.Axis.ZP.rotation(roll));
        }
        Matrix4f m = poseStack.last().pose();
        BufferBuilder buf = Tesselator.getInstance().getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        buf.vertex(m, -size, -size, 0).uv(0, 1).color(r, g, b, a).endVertex();
        buf.vertex(m, size, -size, 0).uv(1, 1).color(r, g, b, a).endVertex();
        buf.vertex(m, size, size, 0).uv(1, 0).color(r, g, b, a).endVertex();
        buf.vertex(m, -size, size, 0).uv(0, 0).color(r, g, b, a).endVertex();
        Tesselator.getInstance().end();
        poseStack.popPose();
    }

    public static void emitBillboardQuad(BufferBuilder buf, Matrix4f worldToCam,
                                         Vec3 camRight, Vec3 camUp,
                                         double rx, double ry, double rz,
                                         float size, float r, float g, float b, float a) {
        double rxx = camRight.x * size, rxy = camRight.y * size, rxz = camRight.z * size;
        double upx = camUp.x * size, upy = camUp.y * size, upz = camUp.z * size;
        buf.vertex(worldToCam, (float) (rx - rxx - upx), (float) (ry - rxy - upy), (float) (rz - rxz - upz)).uv(0, 1).color(r, g, b, a).endVertex();
        buf.vertex(worldToCam, (float) (rx + rxx - upx), (float) (ry + rxy - upy), (float) (rz + rxz - upz)).uv(1, 1).color(r, g, b, a).endVertex();
        buf.vertex(worldToCam, (float) (rx + rxx + upx), (float) (ry + rxy + upy), (float) (rz + rxz + upz)).uv(1, 0).color(r, g, b, a).endVertex();
        buf.vertex(worldToCam, (float) (rx - rxx + upx), (float) (ry - rxy + upy), (float) (rz - rxz + upz)).uv(0, 0).color(r, g, b, a).endVertex();
    }

    public static void emitStreakQuad(BufferBuilder buf, Matrix4f m,
                                      double hx, double hy, double hz,
                                      double tx, double ty, double tz,
                                      Vec3 camPos, float width,
                                      float r, float g, float b, float a) {
        double dx = hx - tx, dy = hy - ty, dz = hz - tz;
        double vx = camPos.x - (hx + tx) * 0.5;
        double vy = camPos.y - (hy + ty) * 0.5;
        double vz = camPos.z - (hz + tz) * 0.5;
        // Cross product dir x toCamera
        double sx = dy * vz - dz * vy;
        double sy = dz * vx - dx * vz;
        double sz = dx * vy - dy * vx;
        double len = Math.sqrt(sx * sx + sy * sy + sz * sz);
        if (len < 1e-5) return;
        double inv = width / len;
        sx *= inv; sy *= inv; sz *= inv;

        buf.vertex(m, (float) (hx - sx), (float) (hy - sy), (float) (hz - sz)).uv(0, 0).color(r, g, b, a).endVertex();
        buf.vertex(m, (float) (hx + sx), (float) (hy + sy), (float) (hz + sz)).uv(1, 0).color(r, g, b, a).endVertex();
        buf.vertex(m, (float) (tx + sx), (float) (ty + sy), (float) (tz + sz)).uv(1, 1).color(r, g, b, a * 0.1f).endVertex();
        buf.vertex(m, (float) (tx - sx), (float) (ty - sy), (float) (tz - sz)).uv(0, 1).color(r, g, b, a * 0.1f).endVertex();
    }

    public static void emitFlatQuadXZ(BufferBuilder buf, Matrix4f m,
                                      float cx, float cy, float cz, float halfSize,
                                      float cosR, float sinR,
                                      float r, float g, float b, float a) {
        float x0 = -halfSize, z0 = -halfSize;
        float x1 = halfSize, z1 = halfSize;
        buf.vertex(m, cx + x0 * cosR - z0 * sinR, cy, cz + x0 * sinR + z0 * cosR).uv(0, 0).color(r, g, b, a).endVertex();
        buf.vertex(m, cx + x1 * cosR - z0 * sinR, cy, cz + x1 * sinR + z0 * cosR).uv(1, 0).color(r, g, b, a).endVertex();
        buf.vertex(m, cx + x1 * cosR - z1 * sinR, cy, cz + x1 * sinR + z1 * cosR).uv(1, 1).color(r, g, b, a).endVertex();
        buf.vertex(m, cx + x0 * cosR - z1 * sinR, cy, cz + x0 * sinR + z1 * cosR).uv(0, 1).color(r, g, b, a).endVertex();
    }

    public static void drawCurvedTendril(BufferBuilder buf, Matrix4f m,
                                         Vec3 from, Vec3 to, Vec3 camPos,
                                         int segments, float baseWidth, float time, float seedPhase,
                                         float r, float g, float b, float a) {
        Vec3 prev = from;
        Vec3 delta = to.subtract(from);
        Vec3 ortho1 = new Vec3(-delta.z, 0.35, delta.x);
        if (ortho1.lengthSqr() < 1e-4) ortho1 = new Vec3(1, 0, 0);
        ortho1 = ortho1.normalize();
        Vec3 ortho2 = delta.cross(ortho1);
        if (ortho2.lengthSqr() < 1e-4) ortho2 = new Vec3(0, 1, 0);
        ortho2 = ortho2.normalize();

        for (int i = 1; i <= segments; i++) {
            float t = (float) i / segments;
            float env = Mth.sin(t * Mth.PI);
            float wave1 = Mth.sin(t * 9.0f - time * 6.5f + seedPhase) * 0.65f * env;
            float wave2 = Mth.cos(t * 7.5f - time * 5.2f + seedPhase * 1.4f) * 0.55f * env;
            Vec3 curr = from.add(delta.scale(t)).add(ortho1.scale(wave1)).add(ortho2.scale(wave2));
            float w = baseWidth * (0.45f + 0.85f * env);
            emitStreakQuad(buf, m, curr.x, curr.y, curr.z, prev.x, prev.y, prev.z, camPos, w, r, g, b, a);
            prev = curr;
        }
    }

    private static void shadedQuad(BufferBuilder buf, Matrix4f m,
                                   float x0, float y0, float z0,
                                   float x1, float y1, float z1,
                                   float x2, float y2, float z2,
                                   float x3, float y3, float z3,
                                   float nx, float ny, float nz,
                                   float r, float g, float b, float a) {
        float sh = shade(nx, ny, nz);
        float cr = Math.min(1.0f, r * sh);
        float cg = Math.min(1.0f, g * sh);
        float cb = Math.min(1.0f, b * sh);
        buf.vertex(m, x0, y0, z0).color(cr, cg, cb, a).endVertex();
        buf.vertex(m, x1, y1, z1).color(cr, cg, cb, a).endVertex();
        buf.vertex(m, x2, y2, z2).color(cr, cg, cb, a).endVertex();
        buf.vertex(m, x3, y3, z3).color(cr, cg, cb, a).endVertex();
    }

    private static void tri(BufferBuilder buf, Matrix4f m,
                            float[] a, float[] b, float[] c,
                            float r, float g, float bl, float al) {
        buf.vertex(m, a[0], a[1], a[2]).color(r, g, bl, al).endVertex();
        buf.vertex(m, b[0], b[1], b[2]).color(r, g, bl, al).endVertex();
        buf.vertex(m, c[0], c[1], c[2]).color(r, g, bl, al).endVertex();
        buf.vertex(m, c[0], c[1], c[2]).color(r, g, bl, al).endVertex();
    }

    private static float shade(float nx, float ny, float nz) {
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len > 1e-5f) {
            nx /= len; ny /= len; nz /= len;
        }
        float dot = nx * LIGHT_DIR.x + ny * LIGHT_DIR.y + nz * LIGHT_DIR.z;
        return 0.42f + Math.max(0.0f, dot) * 0.65f + (ny > 0 ? 0.08f : 0.0f);
    }
}
