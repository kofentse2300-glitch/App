package dev.relics.arcane.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.relics.arcane.entity.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** One renderer for all the magic effects. */
public class EffectRenderer<T extends RelicEntity> extends EntityRenderer<T> {
    public EffectRenderer(EntityRendererProvider.Context ctx) { super(ctx); }

    @Override public ResourceLocation getTextureLocation(T e) { return Draw.WHITE; }

    // effects are far bigger than their hitboxes, so never cull them
    @Override public boolean shouldRender(T e, Frustum f, double x, double y, double z) { return true; }

    @Override
    public void render(T e, float yaw, float partial, PoseStack s, MultiBufferSource buf, int light) {
        float t = e.tickCount + partial;
        s.pushPose();
        if (e instanceof FragmentEntity p) {
            float shrink = Math.max(0, Math.min(1, (p.remaining() - partial) / 20f));
            s.translate(0, p.thickness() / 2, 0);
            s.mulPose(new org.joml.Quaternionf(p.lastRotation).slerp(p.rotation, partial));
            s.scale(shrink, shrink, shrink);
            float w = p.width(), h = p.height(), d = p.depth();
            s.translate(-w / 2, -h / 2, -d / 2);
            BlockPiece.draw(s, buf, p.state(), p.blockPosition(), 0, 0, 0, w, h, d, light);
        }
        else if (e instanceof SeveredEntity body) {
            var frame = body.frame(body.tickCount + partial);
            s.translate(frame.pivot().x + frame.move().x, frame.pivot().y + frame.move().y, frame.pivot().z + frame.move().z);
            s.mulPose(frame.turn());
            s.translate(-frame.pivot().x, -frame.pivot().y, -frame.pivot().z);
            var blocks = Minecraft.getInstance().getBlockRenderer();
            var shown = body.surface();
            int step = Math.max(1, shown.size() / 1400);
            int lit = net.minecraft.client.renderer.LightTexture.pack(4, 15);
            for (int k = 0; k < shown.size(); k += step) {
                int i = shown.get(k);
                var o = body.offsets().get(i);
                s.pushPose();
                s.translate(o.getX(), o.getY(), o.getZ());
                blocks.renderSingleBlock(body.states().get(i), s, buf, lit, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
                s.popPose();
            }
        }
        else if (e instanceof SlashEntity) slash(e, partial, s, buf);
        else if (e instanceof GlobeEntity) {
            s.translate(0, .25, 0);
            s.mulPose(Axis.YP.rotationDegrees(t * 18));
            s.mulPose(Axis.XP.rotationDegrees(t * 11));
            Draw.gem(s, Draw.solid(buf), .18, .24, 0x70E8FF, Draw.FULL);
            Draw.sphere(s, Draw.glow(buf), .4, 0x50C8FF, 60, 8, 12, false);
        } else if (e instanceof DomeEntity) dome(e, t, s, buf);
        else if (e instanceof SingularityEntity) hole(e, t, s, buf);
        else if (e instanceof ShockwaveEntity) {
            double r = 2 + t * 0.9;
            if (r <= e.size() + 2) {
                VertexConsumer g = Draw.glow(buf);
                int a = (int) Math.max(0, 200 * (1 - r / (e.size() + 2)));
                s.translate(0, .15, 0);
                Draw.ring(s, g, r - 1.2, r, 0xFFA040, a, 48);
                for (int i = 0; i < 48; i++) {      // a low wall of light riding the ring
                    double p = Math.PI * 2 * i / 48, q = Math.PI * 2 * (i + 1) / 48;
                    Draw.gquad(s, g, new Vec3(Math.cos(p) * r, 0, Math.sin(p) * r), new Vec3(Math.cos(q) * r, 0, Math.sin(q) * r),
                            new Vec3(Math.cos(q) * r, 1.4, Math.sin(q) * r), new Vec3(Math.cos(p) * r, 1.4, Math.sin(p) * r), 0xFF7020, a / 2);
                }
            }
        } else if (e instanceof StasisEntity) {
            VertexConsumer g = Draw.glow(buf);
            double r = Math.min(e.size(), t * 2);
            Draw.sphere(s, g, r, 0xFFD040, 14, 16, 24, false);
            for (int k = 0; k < 3; k++) {          // clock rings and hands
                s.pushPose(); s.translate(0, 1 + k * 3, 0); s.mulPose(Axis.YP.rotationDegrees((float) Math.floor(t / 10) * (k % 2 == 0 ? 30 : -30)));
                Draw.ring(s, g, r * .6 - k, r * .6 - k + .25, 0xFFE070, 120, 48);
                for (int h = 0; h < 12; h++) {
                    s.mulPose(Axis.YP.rotationDegrees(30));
                    Draw.gquad(s, g, new Vec3(r * .6 - k - 1, 0, -.1), new Vec3(r * .6 - k, 0, -.1), new Vec3(r * .6 - k, 0, .1), new Vec3(r * .6 - k - 1, 0, .1), 0xFFE070, 150);
                }
                s.popPose();
            }
        } else if (e instanceof BeamEntity) beam(e, t, partial, s, buf);
        else if (e instanceof MeteorEntity) {
            s.mulPose(Axis.YP.rotationDegrees(t * 23));
            s.mulPose(Axis.ZP.rotationDegrees(t * 31));
            double r = e.size() * .28;
            VertexConsumer v = Draw.solid(buf);
            Draw.cube(s, v, r, 0x3A2018, Draw.FULL);
            s.mulPose(Axis.XP.rotationDegrees(45));
            s.mulPose(Axis.YP.rotationDegrees(45));
            Draw.cube(s, v, r * .9, 0x5A2A14, Draw.FULL);
            VertexConsumer g = Draw.glow(buf);
            Draw.sphere(s, g, r * 1.9, 0xFF6010, 80, 8, 10, false);
            Draw.sphere(s, g, r * 2.6, 0xFF3000, 35, 8, 10, false);
        } else if (e instanceof BoulderEntity b) {
            s.mulPose(Axis.YP.rotationDegrees(t * (b.angle() == 0 ? 2 : 17)));
            if (b.angle() != 0) s.mulPose(Axis.XP.rotationDegrees(t * 13));
            var blocks = Minecraft.getInstance().getBlockRenderer();
            for (int i = 0; i < b.states().size(); i++) {
                var o = b.offsets().get(i);
                s.pushPose();
                s.translate(o.getX() - .5, o.getY() - .5, o.getZ() - .5);
                blocks.renderSingleBlock(b.states().get(i), s, buf, light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
                s.popPose();
            }
            if (b.angle() == 0) Draw.ring(s, Draw.glow(buf), b.size() + 1.2, b.size() + 1.45, 0x40FFB0, 140, 32);
        }
        s.popPose();
    }

    private void slash(T e, float partial, PoseStack s, MultiBufferSource buf) {
        Vec3 f = e.getDeltaMovement().normalize();
        Vec3 right = f.cross(new Vec3(0, 1, 0));
        right = right.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : right.normalize();
        Vec3 up = right.cross(f);
        double a = Math.toRadians(e.angle());
        Vec3 side = right.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
        double half = e.size() / 2 * Math.min(1, (e.tickCount + partial) / 3);
        VertexConsumer g = Draw.glow(buf);
        int n = 16;
        // three stacked crescents: white edge, violet body, fading trail
        double[][] layers = {{0.0, 0.5, 0xF5E0FF, 230}, {0.5, 1.6, 0xA040FF, 170}, {2.1, 3.5, 0x5010A0, 80}};
        for (double[] l : layers) {
            for (int i = 0; i < n; i++) {
                double u0 = -1 + 2.0 * i / n, u1 = -1 + 2.0 * (i + 1) / n;
                double w0 = 1 - u0 * u0, w1 = 1 - u1 * u1;
                Vec3 a0 = side.scale(u0 * half).add(f.scale(w0 * half * .35 - l[0]));
                Vec3 a1 = side.scale(u1 * half).add(f.scale(w1 * half * .35 - l[0]));
                Draw.gquad(s, g, a0, a1, a1.subtract(f.scale(l[1] * w1)), a0.subtract(f.scale(l[1] * w0)), (int) l[2], (int) l[3]);
            }
        }
    }

    private void dome(T e, float t, PoseStack s, MultiBufferSource buf) {
        double open = Math.min(1, t / 10);
        double r = e.size() * (1 - Math.pow(1 - open, 3));
        boolean imploding = e.angle() != 0;
        if (imploding) r *= .75 + .25 * Math.sin(t * 2);
        VertexConsumer g = Draw.glow(buf);
        int col = imploding ? 0xFF4060 : 0x50C8FF;
        Draw.sphere(s, g, r, col, 22, 16, 24, true);
        s.mulPose(Axis.YP.rotationDegrees(t * 2));
        for (int i = 0; i < 8; i++) {              // glowing ribs
            double lon = Math.PI * 2 * i / 8;
            for (int j = 0; j < 12; j++) {
                double a0 = Math.PI / 2 * j / 12, a1 = Math.PI / 2 * (j + 1) / 12;
                Draw.gquad(s, g, Draw.pt(r, a0, lon), Draw.pt(r, a0, lon + .02), Draw.pt(r, a1, lon + .02), Draw.pt(r, a1, lon), 0xBEF5FF, 190);
            }
        }
        s.translate(0, .1, 0);
        Draw.ring(s, g, r - .3, r + .15, 0xBEF5FF, 200, 48);
    }

    private void hole(T e, float t, PoseStack s, MultiBufferSource buf) {
        double r = e.size() * .5;
        s.pushPose();
        s.mulPose(Axis.YP.rotationDegrees(t * 9));
        VertexConsumer v = Draw.solid(buf);
        // several rotated cubes read as a ragged black sphere
        for (int i = 0; i < 6; i++) {
            s.mulPose(Axis.XP.rotationDegrees(31));
            s.mulPose(Axis.YP.rotationDegrees(47));
            Draw.cube(s, v, r * .62, 0x000000, 0);
        }
        s.popPose();
        VertexConsumer g = Draw.glow(buf);
        Draw.sphere(s, g, r * 1.15, 0x7018C0, 60, 10, 16, false);
        s.mulPose(Axis.ZP.rotationDegrees(18));
        for (int k = 0; k < 4; k++) {
            s.pushPose();
            s.mulPose(Axis.YP.rotationDegrees(t * (14 - k * 3)));
            Draw.ring(s, g, r * (1.4 + k * .55), r * (1.8 + k * .55), k < 2 ? 0xE070FF : 0x6020C0, 150 - k * 28, 11 + k * 4);
            s.popPose();
        }
    }

    private void beam(T e, float t, float partial, PoseStack s, MultiBufferSource buf) {
        Player o = e.owner();
        if (o == null) return;
        Vec3 eye = o.getEyePosition(partial);
        Vec3 look = o.getViewVector(partial);
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        right = right.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : right.normalize();
        Vec3 up = right.cross(look);
        Vec3 here = e.getPosition(partial);
        Vec3 from = eye.add(look.scale(1.2)).add(right.scale(.35)).add(up.scale(-.3)).subtract(here);
        Vec3 to = eye.add(look.scale(e.size())).subtract(here);
        VertexConsumer g = Draw.glow(buf);
        double[][] layers = {{.07, 0xFFFFFF, 255}, {.2, 0x50DCF5, 140}, {.42, 0x4060FF, 60}};
        for (double[] l : layers) {
            double w = l[0] * (1 + Math.sin(t * 2.5) * .15);
            for (int i = 0; i < 6; i++) {
                double a = Math.PI * i / 6 + t * .4;
                Vec3 off = right.scale(Math.cos(a) * w).add(up.scale(Math.sin(a) * w));
                Draw.gquad(s, g, from.add(off.scale(.4)), to.add(off), to.subtract(off), from.subtract(off.scale(.4)), (int) l[1], (int) l[2] / 2);
            }
        }
        s.translate(to.x, to.y, to.z);
        Draw.sphere(s, g, .7 + Math.sin(t * 3) * .15, 0x90F0FF, 110, 8, 10, false);
    }
}
