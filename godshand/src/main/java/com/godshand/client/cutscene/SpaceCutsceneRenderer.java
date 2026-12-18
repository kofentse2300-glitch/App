package com.godshand.client.cutscene;

import com.godshand.client.fx.MeshPrimitives;
import com.godshand.client.fx.ProceduralTextures;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.util.Random;

/**
 * Full-screen cinematic 3D outer-space cutscene triggered when pressing R with God's Hand.
 * Renders a curved Minecraft planet globe from an oblique orbital angle, twinkling deep-space
 * starfield, nebula veil, drifting clouds, atmospheric Fresnel rim, celestial summoning ring,
 * and the molten asteroid plunging from deep space into the world.
 */
public final class SpaceCutsceneRenderer {
    public static final int START_TICK = 18;
    public static final int END_TICK = 80;

    private static final int STAR_COUNT = 380;
    private static final float[] STAR_X = new float[STAR_COUNT];
    private static final float[] STAR_Y = new float[STAR_COUNT];
    private static final float[] STAR_Z = new float[STAR_COUNT];
    private static final float[] STAR_S = new float[STAR_COUNT];
    private static final float[] STAR_T = new float[STAR_COUNT];

    static {
        Random r = new Random(90210L);
        for (int i = 0; i < STAR_COUNT; i++) {
            double theta = r.nextDouble() * Math.PI * 2.0;
            double phi = Math.acos(2.0 * r.nextDouble() - 1.0);
            float dist = 38.0f + r.nextFloat() * 16.0f;
            STAR_X[i] = (float) (Math.sin(phi) * Math.cos(theta)) * dist;
            STAR_Y[i] = (float) Math.cos(phi) * dist;
            STAR_Z[i] = (float) (Math.sin(phi) * Math.sin(theta)) * dist;
            STAR_S[i] = 0.08f + r.nextFloat() * 0.22f;
            STAR_T[i] = r.nextFloat();
        }
    }

    private SpaceCutsceneRenderer() {}

    public static void render(int width, int height, float elapsedTicks, long seed) {
        if (elapsedTicks < START_TICK || elapsedTicks > END_TICK) return;
        ProceduralTextures.ensureInitialized();

        float progress = Mth.clamp((elapsedTicks - START_TICK) / (END_TICK - START_TICK), 0.0f, 1.0f);
        float fadeIn = Mth.clamp(progress / 0.12f, 0.0f, 1.0f);
        float fadeOut = Mth.clamp((1.0f - progress) / 0.10f, 0.0f, 1.0f);
        float alpha = Math.min(fadeIn, fadeOut);
        float ease = progress * progress * (3.0f - 2.0f * progress);

        // Save Minecraft's GUI projection matrix
        Matrix4f oldProj = new Matrix4f(RenderSystem.getProjectionMatrix());
        PoseStack mv = RenderSystem.getModelViewStack();

        // 1. Full-screen deep-space void backdrop (gradient + nebula glow)
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        MeshPrimitives.useAlphaBlend();
        drawSpaceBackdrop(width, height, alpha, progress);

        // 2. Switch to dedicated 3D perspective camera for the orbital diorama
        float aspect = (float) Math.max(1, width) / (float) Math.max(1, height);
        float fov = Mth.lerp(ease, 50.0f, 38.0f);
        Matrix4f persp = new Matrix4f().perspective((float) Math.toRadians(fov), aspect, 0.1f, 140.0f);
        RenderSystem.setProjectionMatrix(persp, VertexSorting.DISTANCE_TO_ORIGIN);

        mv.pushPose();
        mv.setIdentity();
        RenderSystem.applyModelViewMatrix();

        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();

        PoseStack pose = new PoseStack();
        // Smooth sweeping orbital camera: starts high pulling out from space, dives behind meteor into planet!
        float camX = Mth.lerp(ease, -14.0f, -2.5f);
        float camY = Mth.lerp(ease, 7.5f, 3.2f);
        float camZ = Mth.lerp(ease, 20.5f, 12.2f);
        if (progress > 0.78f) {
            float dive = (progress - 0.78f) / 0.22f;
            float diveE = dive * dive;
            camX = Mth.lerp(diveE, camX, 0.4f);
            camY = Mth.lerp(diveE, camY, 0.2f);
            camZ = Mth.lerp(diveE, camZ, 5.2f);
        }
        // Subtle shake as meteor hits atmosphere
        if (progress > 0.65f) {
            float shake = (progress - 0.65f) / 0.35f * 0.25f;
            camX += (float) Math.sin(elapsedTicks * 11.0f) * shake;
            camY += (float) Math.cos(elapsedTicks * 14.3f) * shake;
        }

        // Camera orientation looking obliquely toward the Minecraft planet
        pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(ease, 16.0f, 8.0f)));
        pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(ease, -26.0f, -12.0f)));
        pose.translate(-camX, -camY, -camZ);

        // Starfield (depth write off so stars sit infinitely behind planet)
        RenderSystem.depthMask(false);
        drawStars(pose, elapsedTicks, alpha);
        drawDistantSun(pose, alpha);

        // Curved Minecraft Planet globe positioned lower-right for dramatic oblique angle
        RenderSystem.depthMask(true);
        pose.pushPose();
        pose.translate(4.8f, -4.6f, -6.5f);
        pose.mulPose(Axis.ZP.rotationDegrees(-18.0f));
        pose.mulPose(Axis.XP.rotationDegrees(22.0f));
        pose.mulPose(Axis.YP.rotationDegrees(elapsedTicks * 0.55f + 120.0f));

        float planetRadius = 7.4f;
        // Solid planet surface
        MeshPrimitives.useAlphaBlend();
        MeshPrimitives.drawTexturedSphere(
                pose.last().pose(), ProceduralTextures.PLANET_ALBEDO,
                planetRadius, 28, 44,
                1.0f, 1.0f, 1.0f, alpha,
                0.0f, 0.0f,
                true, -0.72f, 0.55f, 0.42f
        );

        // Drifting volumetric cloud shell
        RenderSystem.depthMask(false);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(elapsedTicks * 0.9f));
        MeshPrimitives.drawTexturedSphere(
                pose.last().pose(), ProceduralTextures.PLANET_CLOUDS,
                planetRadius * 1.028f, 22, 36,
                1.0f, 1.0f, 1.0f, alpha * 0.85f,
                0.0f, 0.0f,
                true, -0.72f, 0.55f, 0.42f
        );
        pose.popPose();

        // Atmospheric Fresnel cyan-gold rim glow
        MeshPrimitives.useAdditiveBlend();
        MeshPrimitives.drawTexturedSphere(
                pose.last().pose(), ProceduralTextures.SOFT_GLOW,
                planetRadius * 1.095f, 20, 32,
                0.28f, 0.68f, 1.0f, alpha * 0.36f,
                0.0f, 0.0f,
                false, 0, 1, 0
        );
        // Second outer warm atmospheric rim scattering
        MeshPrimitives.drawTexturedSphere(
                pose.last().pose(), ProceduralTextures.SOFT_GLOW,
                planetRadius * 1.15f, 16, 24,
                0.15f, 0.45f, 0.95f, alpha * 0.16f,
                0.0f, 0.0f,
                false, 0, 1, 0
        );
        pose.popPose();

        // Impact entry site on the upper-left curve of the Minecraft planet
        float impactX = 1.65f, impactY = 1.35f, impactZ = -2.35f;

        // Celestial golden summoning tether ring around the orbital meteor launch point
        float startX = -15.5f, startY = 11.2f, startZ = -1.2f;
        float meteorT = Mth.clamp((progress - 0.05f) / 0.83f, 0.0f, 1.0f);
        float meteorEase = meteorT * meteorT * (0.45f + 0.55f * meteorT);
        float mx = Mth.lerp(meteorEase, startX, impactX);
        float my = Mth.lerp(meteorEase, startY, impactY);
        float mz = Mth.lerp(meteorEase, startZ, impactZ);

        // Summoning sigil ring in deep space pulling the asteroid forward
        if (progress < 0.72f) {
            float sigilAlpha = alpha * Mth.clamp(1.0f - (progress - 0.45f) / 0.27f, 0.0f, 1.0f);
            pose.pushPose();
            pose.translate(startX + 1.2f, startY - 0.8f, startZ + 0.2f);
            pose.mulPose(Axis.YP.rotationDegrees(42.0f));
            pose.mulPose(Axis.XP.rotationDegrees(-24.0f));
            pose.mulPose(Axis.ZP.rotationDegrees(elapsedTicks * 3.8f));
            drawTexturedQuad(pose.last().pose(), ProceduralTextures.SIGIL, 5.2f, 1.0f, 0.76f, 0.28f, sigilAlpha * 0.85f);
            pose.popPose();
        }

        // Golden gravity tether rays from space ring to asteroid
        if (progress < 0.65f) {
            float rayA = alpha * (1.0f - progress / 0.65f) * 0.55f;
            drawTetherBeam(pose, startX, startY, startZ, mx, my, mz, 0.28f, 1.0f, 0.78f, 0.30f, rayA);
        }

        // Fiery plasma trail & debris tail behind the plummeting asteroid
        float entryHeat = Mth.clamp((progress - 0.36f) / 0.52f, 0.0f, 1.0f);
        drawAsteroidTail(pose, mx, my, mz, startX, startY, startZ, elapsedTicks, alpha, entryHeat);

        // Solid jagged molten asteroid rock
        RenderSystem.depthMask(true);
        MeshPrimitives.useAlphaBlend();
        pose.pushPose();
        pose.translate(mx, my, mz);
        pose.mulPose(Axis.XP.rotationDegrees(elapsedTicks * 5.2f));
        pose.mulPose(Axis.YP.rotationDegrees(elapsedTicks * 7.8f));
        float asteroidRadius = Mth.lerp(meteorEase, 1.45f, 1.15f);
        MeshPrimitives.drawDisplacedAsteroid(
                pose.last().pose(), ProceduralTextures.ASTEROID_ROCK,
                asteroidRadius, 16, 24, seed, entryHeat * 0.85f
        );
        pose.popPose();

        // Incandescent atmospheric bow-shock plasma halo around asteroid head
        RenderSystem.depthMask(false);
        MeshPrimitives.useAdditiveBlend();
        pose.pushPose();
        pose.translate(mx, my, mz);
        pose.mulPose(Axis.YP.rotationDegrees(18.0f));
        drawTexturedQuad(pose.last().pose(), ProceduralTextures.SOFT_GLOW,
                asteroidRadius * (2.2f + entryHeat * 2.2f), 1.0f, 0.54f, 0.16f, alpha * (0.45f + entryHeat * 0.55f));
        drawTexturedQuad(pose.last().pose(), ProceduralTextures.SOFT_GLOW,
                asteroidRadius * (1.25f + entryHeat * 1.1f), 1.0f, 0.94f, 0.76f, alpha * (0.40f + entryHeat * 0.60f));
        pose.popPose();

        // Impact bloom on planet surface as asteroid strikes the atmosphere & earth!
        if (progress > 0.72f) {
            float hitP = (progress - 0.72f) / 0.28f;
            float ringSize = 0.8f + hitP * 11.5f;
            pose.pushPose();
            pose.translate(impactX, impactY, impactZ);
            pose.mulPose(Axis.YP.rotationDegrees(-22.0f));
            pose.mulPose(Axis.XP.rotationDegrees(62.0f));
            drawTexturedQuad(pose.last().pose(), ProceduralTextures.SHOCK_RING, ringSize,
                    1.0f, 0.62f, 0.22f, alpha * (1.0f - hitP * 0.3f));
            pose.mulPose(Axis.ZP.rotationDegrees(35.0f));
            drawTexturedQuad(pose.last().pose(), ProceduralTextures.SHOCK_RING, ringSize * 0.72f,
                    1.0f, 0.96f, 0.84f, alpha * (1.0f - hitP * 0.2f));
            pose.popPose();

            pose.pushPose();
            pose.translate(impactX, impactY, impactZ + 0.3f);
            drawTexturedQuad(pose.last().pose(), ProceduralTextures.SOFT_GLOW,
                    2.0f + hitP * 14.0f, 1.0f, 0.78f, 0.36f, Math.min(1.0f, hitP * 1.4f));
            pose.popPose();
        }

        // Restore Minecraft GUI matrix & render state
        mv.popPose();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setProjectionMatrix(oldProj, VertexSorting.ORTHOGRAPHIC_Z);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        MeshPrimitives.useAlphaBlend();
        RenderSystem.enableCull();

        // 3. Cinematic widescreen letterbox bars & culminating white-gold impact flash
        drawLetterboxAndFlash(width, height, alpha, progress);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    private static void drawSpaceBackdrop(int w, int h, float alpha, float progress) {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        // Deep obsidian cosmos gradient
        float topR = 0.01f, topG = 0.01f, topB = 0.04f;
        float botR = 0.04f, botG = 0.02f, botB = 0.08f;
        buf.vertex(0, h, 0).color(botR, botG, botB, alpha).endVertex();
        buf.vertex(w, h, 0).color(botR * 1.2f, botG * 1.4f, botB * 1.3f, alpha).endVertex();
        buf.vertex(w, 0, 0).color(topR, topG, topB, alpha).endVertex();
        buf.vertex(0, 0, 0).color(topR, topG, topB + 0.02f, alpha).endVertex();
        tess.end();

        // Soft nebula glow wash across upper-left cosmos
        MeshPrimitives.useAdditiveBlend();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, ProceduralTextures.SOFT_GLOW);
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float nx = w * 0.28f;
        float ny = h * 0.30f;
        float ns = Math.max(w, h) * 0.55f;
        buf.vertex(nx - ns, ny + ns, 0).uv(0, 1).color(0.28f, 0.14f, 0.42f, alpha * 0.35f).endVertex();
        buf.vertex(nx + ns, ny + ns, 0).uv(1, 1).color(0.28f, 0.14f, 0.42f, alpha * 0.35f).endVertex();
        buf.vertex(nx + ns, ny - ns, 0).uv(1, 0).color(0.28f, 0.14f, 0.42f, alpha * 0.35f).endVertex();
        buf.vertex(nx - ns, ny - ns, 0).uv(0, 0).color(0.28f, 0.14f, 0.42f, alpha * 0.35f).endVertex();

        float gx = w * 0.72f, gy = h * 0.65f, gs = Math.max(w, h) * (0.45f + progress * 0.15f);
        buf.vertex(gx - gs, gy + gs, 0).uv(0, 1).color(0.08f, 0.22f, 0.48f, alpha * 0.26f).endVertex();
        buf.vertex(gx + gs, gy + gs, 0).uv(1, 1).color(0.08f, 0.22f, 0.48f, alpha * 0.26f).endVertex();
        buf.vertex(gx + gs, gy - gs, 0).uv(1, 0).color(0.08f, 0.22f, 0.48f, alpha * 0.26f).endVertex();
        buf.vertex(gx - gs, gy - gs, 0).uv(0, 0).color(0.08f, 0.22f, 0.48f, alpha * 0.26f).endVertex();
        tess.end();
    }

    private static void drawStars(PoseStack pose, float time, float alpha) {
        MeshPrimitives.useAdditiveBlend();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, ProceduralTextures.SOFT_GLOW);
        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        Matrix4f m = pose.last().pose();

        for (int i = 0; i < STAR_COUNT; i++) {
            float twinkle = 0.65f + 0.35f * Mth.sin(time * 0.25f + i * 1.7f);
            float sz = STAR_S[i] * (0.85f + 0.3f * twinkle);
            float temp = STAR_T[i];
            float r = Mth.lerp(temp, 0.72f, 1.0f);
            float g = Mth.lerp(temp, 0.85f, 0.94f);
            float b = Mth.lerp(temp, 1.0f, 0.78f);
            float a = alpha * twinkle * 0.9f;
            float sx = STAR_X[i], sy = STAR_Y[i], szz = STAR_Z[i];
            buf.vertex(m, sx - sz, sy - sz, szz).uv(0, 1).color(r, g, b, a).endVertex();
            buf.vertex(m, sx + sz, sy - sz, szz).uv(1, 1).color(r, g, b, a).endVertex();
            buf.vertex(m, sx + sz, sy + sz, szz).uv(1, 0).color(r, g, b, a).endVertex();
            buf.vertex(m, sx - sz, sy + sz, szz).uv(0, 0).color(r, g, b, a).endVertex();
        }
        tess.end();
    }

    private static void drawDistantSun(PoseStack pose, float alpha) {
        pose.pushPose();
        pose.translate(-22.0f, 14.0f, -26.0f);
        drawTexturedQuad(pose.last().pose(), ProceduralTextures.SOFT_GLOW, 9.5f, 1.0f, 0.85f, 0.55f, alpha * 0.45f);
        drawTexturedQuad(pose.last().pose(), ProceduralTextures.SOFT_GLOW, 3.2f, 1.0f, 0.98f, 0.92f, alpha * 0.95f);
        pose.popPose();
    }

    private static void drawTetherBeam(PoseStack pose, float x0, float y0, float z0,
                                       float x1, float y1, float z1, float width,
                                       float r, float g, float b, float a) {
        MeshPrimitives.useAdditiveBlend();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, ProceduralTextures.STREAK);
        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        Matrix4f m = pose.last().pose();
        buf.vertex(m, x1, y1 - width, z1).uv(0, 0).color(r, g, b, a).endVertex();
        buf.vertex(m, x1, y1 + width, z1).uv(1, 0).color(r, g, b, a).endVertex();
        buf.vertex(m, x0, y0 + width * 1.8f, z0).uv(1, 1).color(r, g, b, a * 0.25f).endVertex();
        buf.vertex(m, x0, y0 - width * 1.8f, z0).uv(0, 1).color(r, g, b, a * 0.25f).endVertex();
        tess.end();
    }

    private static void drawAsteroidTail(PoseStack pose, float mx, float my, float mz,
                                         float sx, float sy, float sz,
                                         float elapsed, float alpha, float heat) {
        MeshPrimitives.useAdditiveBlend();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, ProceduralTextures.SOFT_GLOW);
        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        Matrix4f m = pose.last().pose();

        float dx = sx - mx, dy = sy - my, dz = sz - mz;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len > 0.01f) {
            dx /= len; dy /= len; dz /= len;
        }
        int puffs = 22;
        for (int i = 0; i < puffs; i++) {
            float t = (float) i / puffs;
            float dist = t * (7.5f + heat * 6.5f);
            float wobble = (float) Math.sin(elapsed * 0.7f + i * 0.9f) * 0.25f * t;
            float px = mx + dx * dist + wobble;
            float py = my + dy * dist + wobble * 0.6f;
            float pz = mz + dz * dist;
            float size = (1.15f + t * 2.1f) * (0.75f + heat * 0.45f);
            float fade = (1.0f - t) * alpha * (0.35f + heat * 0.5f);
            float g = Mth.lerp(t, 0.72f, 0.16f);
            float b = Mth.lerp(t, 0.34f, 0.06f);
            buf.vertex(m, px - size, py - size, pz).uv(0, 1).color(1.0f, g, b, fade).endVertex();
            buf.vertex(m, px + size, py - size, pz).uv(1, 1).color(1.0f, g, b, fade).endVertex();
            buf.vertex(m, px + size, py + size, pz).uv(1, 0).color(1.0f, g, b, fade).endVertex();
            buf.vertex(m, px - size, py + size, pz).uv(0, 0).color(1.0f, g, b, fade).endVertex();
        }
        tess.end();
    }

    private static void drawTexturedQuad(Matrix4f m, net.minecraft.resources.ResourceLocation tex,
                                         float halfSize, float r, float g, float b, float a) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, tex);
        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        buf.vertex(m, -halfSize, -halfSize, 0).uv(0, 1).color(r, g, b, a).endVertex();
        buf.vertex(m, halfSize, -halfSize, 0).uv(1, 1).color(r, g, b, a).endVertex();
        buf.vertex(m, halfSize, halfSize, 0).uv(1, 0).color(r, g, b, a).endVertex();
        buf.vertex(m, -halfSize, halfSize, 0).uv(0, 0).color(r, g, b, a).endVertex();
        tess.end();
    }

    private static void drawLetterboxAndFlash(int w, int h, float alpha, float progress) {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        float barH = h * 0.11f * alpha;
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        // Top black bar
        buf.vertex(0, barH, 0).color(0, 0, 0, 0.94f).endVertex();
        buf.vertex(w, barH, 0).color(0, 0, 0, 0.94f).endVertex();
        buf.vertex(w, 0, 0).color(0, 0, 0, 0.94f).endVertex();
        buf.vertex(0, 0, 0).color(0, 0, 0, 0.94f).endVertex();
        // Bottom black bar
        buf.vertex(0, h, 0).color(0, 0, 0, 0.94f).endVertex();
        buf.vertex(w, h, 0).color(0, 0, 0, 0.94f).endVertex();
        buf.vertex(w, h - barH, 0).color(0, 0, 0, 0.94f).endVertex();
        buf.vertex(0, h - barH, 0).color(0, 0, 0, 0.94f).endVertex();

        // Blinding white-amber flash transitioning right into world impact frames!
        if (progress > 0.88f) {
            float flash = (progress - 0.88f) / 0.12f;
            float fa = flash * flash * 0.92f;
            buf.vertex(0, h, 0).color(1.0f, 0.88f, 0.65f, fa).endVertex();
            buf.vertex(w, h, 0).color(1.0f, 0.88f, 0.65f, fa).endVertex();
            buf.vertex(w, 0, 0).color(1.0f, 0.88f, 0.65f, fa).endVertex();
            buf.vertex(0, 0, 0).color(1.0f, 0.88f, 0.65f, fa).endVertex();
        }
        tess.end();
    }
}
