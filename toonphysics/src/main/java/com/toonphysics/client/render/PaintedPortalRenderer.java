package com.toonphysics.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.toonphysics.core.CartoonMath;
import com.toonphysics.core.DoodleKind;
import com.toonphysics.entity.PaintedPortalEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Renders Painted Tunnels and Painted Doors as rich sculpted 3D cel-shaded archways:
 *  - Tunnel: 11 protruding 3D beveled voussoir arch stones, golden star keystone, twin stone
 *    pilasters, dripping cobalt paint accents, and 7 strictly-clipped parallax receding
 *    arched interior rings with a bright studio/daylight vanishing glow (NO portal swirl!).
 *  - Door: 3D arched walnut frame, glowing studio interior backing, and a paneled cartoon
 *    door leaf with iron hinges, glossy spherical brass doorknob & 3D star crest that
 *    smoothly swings open when the player walks near!
 */
public class PaintedPortalRenderer extends EntityRenderer<PaintedPortalEntity> {
    public PaintedPortalRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(PaintedPortalEntity entity, float yaw, float partialTicks, PoseStack ps,
                       MultiBufferSource buffer, int packedLight) {
        boolean isDoor = entity.getDoodleKind() == DoodleKind.DOOR;
        boolean trap = entity.isCoyoteTrap();
        boolean toPocket = entity.leadsToPocket();
        float w = entity.getPortalWidth();
        float h = entity.getPortalHeight();
        float hw = w * 0.5F;
        float t = entity.tickCount + partialTicks;
        float pop = t < 11.0F ? CartoonMath.ease(t / 11.0F, CartoonMath.Easing.ELASTIC) : 1.0F;

        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        Vec3 center = entity.position().add(0, h * 0.5, 0);
        Vec3 rel = cam.subtract(center);
        double dist = rel.length();
        double rad = Math.toRadians(entity.getFacing().toYRot());
        double localX = rel.x * Math.cos(rad) + rel.z * Math.sin(rad);
        double localY = rel.y;
        float px = CartoonMath.clamp((float) (localX * 0.095), -0.34F, 0.34F);
        float py = CartoonMath.clamp((float) (localY * 0.075), -0.24F, 0.24F);

        ps.pushPose();
        ps.translate(0.0, 0.02, 0.0);
        ps.mulPose(Axis.YP.rotationDegrees(-entity.getFacing().toYRot()));
        ps.scale(pop, pop, 0.45F + 0.55F * pop);

        if (isDoor) {
            renderCartoonDoor(hw, h, t, dist, trap, toPocket, ps, buffer, packedLight);
        } else {
            renderCartoonTunnel(hw, h, t, px, py, trap, toPocket, ps, buffer, packedLight);
        }

        ps.popPose();
        super.render(entity, yaw, partialTicks, ps, buffer, packedLight);
    }

    private void renderCartoonTunnel(float hw, float h, float t, float px, float py,
                                     boolean trap, boolean toPocket,
                                     PoseStack ps, MultiBufferSource buf, int light) {
        float ol = 0.022F;
        float archCenterY = h - hw * 0.92F;
        float innerR = hw * 0.84F;
        int full = LightTexture.FULL_BRIGHT;

        // 1. Deep black/cobalt arched tunnel interior + 7 concentric receding parallax arch rings!
        VertexConsumer flat = buf.getBuffer(RenderType.entityCutoutNoCull(RenderHelper3D.WHITE));
        drawArchFill(ps, flat, 0, 0, archCenterY, innerR + 0.02F, 0.008F, 16,
                trap ? 0xFF1F1620 : 0xFF0E1322, full);

        int rings = 6;
        for (int i = 1; i <= rings; i++) {
            float u = (float) i / (rings + 1);
            float shrink = 1.0F - u * 0.72F;
            float r = innerR * shrink;
            float maxShift = Math.max(0.0F, innerR - r - 0.03F);
            float ox = CartoonMath.clamp(-px * u * 1.4F, -maxShift, maxShift);
            float oy = CartoonMath.clamp(-py * u * 1.1F, -0.02F, (archCenterY * (1.0F - shrink)) * 0.65F);
            float baseY = Math.max(0.01F, u * 0.22F + oy * 0.5F);
            float cy = baseY + (archCenterY - baseY) * shrink + 0.08F * u;
            float z = 0.012F + i * 0.006F;

            int col;
            if (trap) {
                col = (i % 2 == 0) ? 0xFF2B1B24 : 0xFF3E1F28;
            } else if (toPocket) {
                // Bright inviting cartoon cobalt-to-sky studio tunnel glow!
                int[] pal = {0xFF142142, 0xFF1B346E, 0xFF214CA3, 0xFF2E6BD6, 0xFF569BFF, 0xFFBCE6FF};
                col = pal[i - 1];
            } else {
                // Classic Roadrunner cliff-cut daylight tunnel!
                int[] pal = {0xFF161C2B, 0xFF202A3E, 0xFF2F3E58, 0xFF47607E, 0xFF7CB4E8, 0xFFD9F3FF};
                col = pal[i - 1];
            }
            drawArchFill(ps, flat, ox, baseY, cy, r, z, 14, col, full);
        }

        // Converging road stripe / studio checker runway inside tunnel bottom
        if (!trap) {
            for (int d = 0; d < 4; d++) {
                float u = 0.12F + d * 0.19F;
                float sw = 0.075F * (1.0F - u * 0.72F);
                float sh = 0.075F * (1.0F - u * 0.55F);
                float dy = 0.06F + u * 0.42F;
                float dx = -px * u * 1.1F;
                RenderHelper3D.quad(ps.last().pose(), ps.last().normal(), flat,
                        dx - sw, dy, 0.056F, dx + sw, dy, 0.056F,
                        dx + sw * 0.72F, dy + sh, 0.056F, dx - sw * 0.72F, dy + sh, 0.056F,
                        0, 0, 1, 1.0F, 0.88F, 0.25F, 1.0F, full, false);
            }
        } else {
            // Subtle floating golden warning star on a Coyote Trap wall
            ps.pushPose();
            ps.translate(0, h * 0.52F, 0.075F);
            ps.mulPose(Axis.ZP.rotationDegrees(t * 9.0F));
            RenderHelper3D.star3D(ps, buf, 0, 0, 0, 0.22F, 0.095F, 0.025F, 0xFFE52B2B, full, 0.016F);
            ps.popPose();
        }

        // 2. Sculpted 3D twin stone pilasters & chunky base plinths
        int stoneA = trap ? 0xFFB83232 : 0xFFD9C7A3;
        int stoneB = trap ? 0xFF8C2222 : 0xFFC2AC82;
        int accent = trap ? 0xFFFFC11E : 0xFF1D4ED8;
        for (int side : new int[]{-1, 1}) {
            float sx = side * (innerR + 0.14F);
            // Plinth foot
            RenderHelper3D.box(ps, buf, sx - 0.19F, 0.0F, -0.02F, sx + 0.19F, 0.22F, 0.22F, stoneB, light, ol);
            // Stacked 3D pillar blocks
            int blocks = 4;
            float bh = (archCenterY - 0.22F) / blocks;
            for (int b = 0; b < blocks; b++) {
                float by = 0.22F + b * bh;
                float bw = (b % 2 == 0) ? 0.155F : 0.142F;
                float bz = (b % 2 == 0) ? 0.185F : 0.165F;
                RenderHelper3D.box(ps, buf, sx - bw, by, -0.02F, sx + bw, by + bh - 0.012F, bz,
                        (b % 2 == 0) ? stoneA : stoneB, light, ol);
            }
            // Impost cap
            RenderHelper3D.box(ps, buf, sx - 0.195F, archCenterY - 0.03F, -0.02F, sx + 0.195F, archCenterY + 0.11F, 0.225F, stoneB, light, ol);
        }

        // 3. 11 sculpted 3D beveled voussoir arch stones + giant golden star keystone!
        int stones = 11;
        float midR = innerR + 0.155F;
        for (int i = 0; i < stones; i++) {
            double ang = Math.PI - (Math.PI * (i + 0.5)) / stones;
            boolean key = (i == stones / 2);
            float vx = (float) Math.cos(ang) * midR;
            float vy = archCenterY + (float) Math.sin(ang) * midR;
            float rotDeg = (float) Math.toDegrees(ang) - 90.0F;
            ps.pushPose();
            ps.translate(vx, vy, 0.0F);
            ps.mulPose(Axis.ZP.rotationDegrees(rotDeg));
            float sw = key ? 0.19F : 0.155F;
            float sh = key ? 0.23F : 0.175F;
            float sd = key ? 0.255F : ((i % 2 == 0) ? 0.205F : 0.175F);
            int scol = key ? accent : ((i % 2 == 0) ? stoneA : stoneB);
            RenderHelper3D.box(ps, buf, -sw, -sh, -0.02F, sw, sh, sd, scol, light, ol);
            if (key) {
                RenderHelper3D.star3D(ps, buf, 0, 0.01F, sd + 0.028F, 0.135F, 0.058F, 0.022F, 0xFFFFC11E, full, 0.014F);
            }
            ps.popPose();
        }

        // 4. Playful wet dripping cobalt paint drops on the side!
        float drip = 0.04F * (float) Math.sin(t * 0.18F);
        RenderHelper3D.sphere(ps, buf, -innerR - 0.16F, archCenterY + 0.02F - drip, 0.235F, 0.042F, 0.068F, 0.032F, 6, 4, accent, light, 0.012F);
        RenderHelper3D.sphere(ps, buf, innerR + 0.19F, archCenterY + 0.35F + drip, 0.22F, 0.036F, 0.058F, 0.028F, 6, 4, accent, light, 0.012F);
    }

    private void renderCartoonDoor(float hw, float h, float t, double dist, boolean trap, boolean toPocket,
                                   PoseStack ps, MultiBufferSource buf, int light) {
        float ol = 0.022F;
        int full = LightTexture.FULL_BRIGHT;
        int frameCol = 0xFF4A2E1B;
        int woodCol = trap ? 0xFFB83232 : 0xFFE04826;
        int panelCol = trap ? 0xFF8C2222 : 0xFFB83218;
        int gold = 0xFFFFC11E;
        int iron = 0xFF282C34;

        // 1. Glowing sky-studio opening behind the door leaf
        VertexConsumer flat = buf.getBuffer(RenderType.entityCutoutNoCull(RenderHelper3D.WHITE));
        int glowCol = toPocket ? 0xFF569BFF : 0xFFAEE2FF;
        RenderHelper3D.quad(ps.last().pose(), ps.last().normal(), flat,
                -hw + 0.08F, 0.0F, 0.012F, hw - 0.08F, 0.0F, 0.012F,
                hw - 0.08F, h - 0.10F, 0.012F, -hw + 0.08F, h - 0.10F, 0.012F,
                0, 0, 1, ((glowCol >>> 16) & 0xFF) / 255.0F, ((glowCol >>> 8) & 0xFF) / 255.0F, (glowCol & 0xFF) / 255.0F, 1.0F, full, false);

        // 2. Chunky 3D walnut door frame
        RenderHelper3D.box(ps, buf, -hw - 0.08F, 0.0F, -0.02F, -hw + 0.09F, h + 0.08F, 0.19F, frameCol, light, ol);
        RenderHelper3D.box(ps, buf, hw - 0.09F, 0.0F, -0.02F, hw + 0.08F, h + 0.08F, 0.19F, frameCol, light, ol);
        RenderHelper3D.box(ps, buf, -hw - 0.14F, h - 0.09F, -0.02F, hw + 0.14F, h + 0.14F, 0.23F, frameCol, light, ol);
        RenderHelper3D.star3D(ps, buf, 0, h + 0.03F, 0.255F, 0.115F, 0.050F, 0.020F, gold, full, 0.014F);

        // 3. Hinged 3D cartoon door leaf — smoothly swings open as player approaches!
        float openFactor = trap ? 0.0F : CartoonMath.clamp((float) ((3.1 - dist) / 1.55), 0.0F, 1.0F);
        float openDeg = -104.0F * CartoonMath.ease(openFactor, CartoonMath.Easing.EASE_IN_OUT);
        float leafW = (hw - 0.08F) * 2.0F;
        float leafH = h - 0.09F;

        ps.pushPose();
        ps.translate(-hw + 0.08F, 0.01F, 0.08F);
        ps.mulPose(Axis.YP.rotationDegrees(openDeg));
        // Main chunky slab
        RenderHelper3D.box(ps, buf, 0.0F, 0.0F, -0.045F, leafW, leafH, 0.055F, woodCol, light, ol);
        // Twin raised decorative panels
        RenderHelper3D.box(ps, buf, 0.14F, 0.16F, 0.045F, leafW - 0.14F, 0.86F, 0.085F, panelCol, light, ol * 0.65F);
        RenderHelper3D.box(ps, buf, 0.14F, 1.06F, 0.045F, leafW - 0.14F, leafH - 0.18F, 0.085F, panelCol, light, ol * 0.65F);
        // Twin heavy iron strap hinges on left edge
        RenderHelper3D.box(ps, buf, -0.02F, 0.34F, 0.048F, 0.28F, 0.44F, 0.092F, iron, light, ol * 0.55F);
        RenderHelper3D.box(ps, buf, -0.02F, leafH - 0.44F, 0.048F, 0.28F, leafH - 0.34F, 0.092F, iron, light, ol * 0.55F);
        // Brass escutcheon plate & chunky glossy spherical doorknob!
        RenderHelper3D.frustumZ(ps, buf, leafW - 0.18F, 0.96F, 0.05F, 0.075F, 0.085F, 0.075F, 10, gold, gold, false, true, light, ol * 0.45F);
        RenderHelper3D.sphere(ps, buf, leafW - 0.18F, 0.96F, 0.155F, 0.078F, 0.078F, 0.072F, 9, 7, gold, light, ol * 0.7F);
        // Golden star crest in upper panel
        RenderHelper3D.star3D(ps, buf, leafW * 0.5F, 1.46F, 0.105F, 0.15F, 0.065F, 0.022F, gold, full, 0.014F);
        ps.popPose();
    }

    /** Draws a filled flat arch shape (rectangular legs + semicircular crown) facing +Z. */
    private static void drawArchFill(PoseStack ps, VertexConsumer vc, float cx, float baseY,
                                     float archCenterY, float r, float z, int segs, int argb, int light) {
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        float cr = ((argb >>> 16) & 0xFF) / 255.0F;
        float cg = ((argb >>> 8) & 0xFF) / 255.0F;
        float cb = (argb & 0xFF) / 255.0F;
        if (archCenterY > baseY) {
            RenderHelper3D.quad(m, n, vc, cx - r, baseY, z, cx + r, baseY, z,
                    cx + r, archCenterY, z, cx - r, archCenterY, z, 0, 0, 1, cr, cg, cb, 1.0F, light, false);
        }
        for (int i = 0; i < segs; i++) {
            double a0 = (Math.PI * i) / segs;
            double a1 = (Math.PI * (i + 1)) / segs;
            float x0 = cx + (float) Math.cos(a0) * r;
            float y0 = archCenterY + (float) Math.sin(a0) * r;
            float x1 = cx + (float) Math.cos(a1) * r;
            float y1 = archCenterY + (float) Math.sin(a1) * r;
            RenderHelper3D.quad(m, n, vc, cx, archCenterY, z, x0, y0, z, x1, y1, z, cx, archCenterY, z,
                    0, 0, 1, cr, cg, cb, 1.0F, light, false);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(PaintedPortalEntity entity) {
        return RenderHelper3D.WHITE;
    }
}
