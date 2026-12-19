package com.tacticalarmory.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tacticalarmory.TacticalArmoryMod;
import com.tacticalarmory.client.anim.FirstPersonAnimController;
import com.tacticalarmory.gun.GunItem;
import com.tacticalarmory.gun.GunSpec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class GunItemRenderer extends BlockEntityWithoutLevelRenderer {
    private static final GunItemRenderer INSTANCE = new GunItemRenderer();

    private static final ResourceLocation TEX_METAL = new ResourceLocation(TacticalArmoryMod.MOD_ID, "textures/entity/gun_metal.png");
    private static final ResourceLocation TEX_POLYMER = new ResourceLocation(TacticalArmoryMod.MOD_ID, "textures/entity/gun_polymer.png");
    private static final ResourceLocation TEX_WOOD = new ResourceLocation(TacticalArmoryMod.MOD_ID, "textures/entity/gun_wood.png");
    private static final ResourceLocation TEX_OPTIC = new ResourceLocation(TacticalArmoryMod.MOD_ID, "textures/entity/optic_lens.png");
    private static final ResourceLocation TEX_FLASH = new ResourceLocation(TacticalArmoryMod.MOD_ID, "textures/entity/muzzle_flash.png");

    private GunItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    public static GunItemRenderer getInstance() {
        return INSTANCE;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        if (!(stack.getItem() instanceof GunItem gun)) return;
        ps.pushPose();
        if (ctx == ItemDisplayContext.GUI) {
            ps.translate(0.5, 0.48, 0.5);
            ps.mulPose(Axis.YP.rotationDegrees(110));
            ps.mulPose(Axis.ZP.rotationDegrees(-12));
            ps.scale(1.15F, 1.15F, 1.15F);
        } else if (ctx == ItemDisplayContext.GROUND || ctx == ItemDisplayContext.FIXED) {
            ps.translate(0.5, 0.5, 0.5);
            ps.mulPose(Axis.YP.rotationDegrees(90));
            ps.scale(0.85F, 0.85F, 0.85F);
        } else {
            ps.translate(0.5, 0.5, 0.5);
        }
        renderGunModel(gun.spec, ps, buf, light, overlay, 0.0F, 0.0F, 0.0F, 0.0F);
        ps.popPose();
    }

    public void renderFirstPerson(GunSpec spec, PoseStack ps, MultiBufferSource buf, int light, FirstPersonAnimController.Pose pose) {
        ps.pushPose();
        ps.translate(pose.tx, pose.ty, pose.tz);
        ps.mulPose(Axis.YP.rotationDegrees(pose.ry));
        ps.mulPose(Axis.XP.rotationDegrees(pose.rx));
        ps.mulPose(Axis.ZP.rotationDegrees(pose.rz));
        renderGunModel(spec, ps, buf, light, OverlayTexture.NO_OVERLAY, pose.magDropY, pose.magTiltDeg, pose.actionPullZ, pose.flashScale);
        ps.popPose();
    }

    public void renderGunModel(GunSpec spec, PoseStack ps, MultiBufferSource buf, int light, int overlay,
                               float magDropY, float magTiltDeg, float actionPullZ, float flashScale) {
        VertexConsumer metal = buf.getBuffer(RenderType.entitySolid(TEX_METAL));
        VertexConsumer poly = buf.getBuffer(RenderType.entitySolid(TEX_POLYMER));
        VertexConsumer wood = buf.getBuffer(RenderType.entitySolid(TEX_WOOD));
        VertexConsumer optic = buf.getBuffer(RenderType.entityTranslucent(TEX_OPTIC));

        float muzzleZ = -0.62F;
        switch (spec) {
            case M4A1 -> {
                drawM4A1(ps, metal, poly, optic, light, overlay, magDropY, magTiltDeg, actionPullZ);
                muzzleZ = -0.66F;
            }
            case GLOCK19 -> {
                drawGlock19(ps, metal, poly, light, overlay, magDropY, magTiltDeg, actionPullZ);
                muzzleZ = -0.27F;
            }
            case REMINGTON870 -> {
                drawRemington870(ps, metal, poly, wood, light, overlay, magDropY, actionPullZ);
                muzzleZ = -0.72F;
            }
            case M24 -> {
                drawM24(ps, metal, poly, optic, light, overlay, magDropY, magTiltDeg, actionPullZ);
                muzzleZ = -0.84F;
            }
        }

        if (flashScale > 0.05F) {
            VertexConsumer flash = buf.getBuffer(RenderType.entityTranslucent(TEX_FLASH));
            ps.pushPose();
            ps.translate(0.0F, 0.032F, muzzleZ);
            float s = (0.14F + flashScale * 0.16F) * (spec == GunSpec.GLOCK19 ? 0.72F : 1.0F);
            ps.mulPose(Axis.ZP.rotationDegrees(flashScale * 47.0F));
            drawFlashQuad(ps, flash, -s, -s, 0.0F, s, s, 0.0F);
            ps.mulPose(Axis.YP.rotationDegrees(90.0F));
            drawFlashQuad(ps, flash, -s * 0.85F, -s * 0.45F, 0.0F, s * 0.85F, s * 0.45F, 0.0F);
            ps.popPose();
        }
    }

    private void drawM4A1(PoseStack ps, VertexConsumer metal, VertexConsumer poly, VertexConsumer optic,
                          int light, int ov, float magDropY, float magTilt, float boltPull) {
        // Upper & lower receiver
        box(ps, metal, light, ov, -0.028F, 0.005F, -0.18F, 0.028F, 0.068F, 0.12F, 180, 186, 195);
        box(ps, poly, light, ov, -0.026F, -0.032F, -0.09F, 0.026F, 0.008F, 0.10F, 92, 95, 102);
        // Picatinny top rail
        for (float z = -0.34F; z <= 0.10F; z += 0.045F) {
            box(ps, metal, light, ov, -0.018F, 0.068F, z, 0.018F, 0.076F, z + 0.025F, 120, 125, 134);
        }
        // Handguard shroud + quad rail
        box(ps, poly, light, ov, -0.030F, 0.004F, -0.44F, 0.030F, 0.060F, -0.18F, 84, 88, 94);
        // Free-float barrel + muzzle brake
        box(ps, metal, light, ov, -0.012F, 0.020F, -0.60F, 0.012F, 0.044F, -0.44F, 145, 150, 160);
        box(ps, metal, light, ov, -0.016F, 0.016F, -0.65F, 0.016F, 0.048F, -0.60F, 95, 98, 105);
        // Collapsible tactical stock + buffer tube
        box(ps, metal, light, ov, -0.016F, 0.018F, 0.12F, 0.016F, 0.048F, 0.30F, 118, 122, 130);
        box(ps, poly, light, ov, -0.022F, -0.055F, 0.24F, 0.022F, 0.060F, 0.36F, 76, 80, 86);
        // Pistol grip + angled foregrip
        box(ps, poly, light, ov, -0.018F, -0.135F, 0.05F, 0.018F, -0.025F, 0.105F, 72, 76, 82);
        box(ps, poly, light, ov, -0.017F, -0.055F, -0.34F, 0.017F, 0.004F, -0.29F, 72, 76, 82);
        // Charging handle / reciprocating bolt
        box(ps, metal, light, ov, -0.022F, 0.052F, 0.08F + boltPull, 0.022F, 0.068F, 0.13F + boltPull, 210, 216, 224);
        // Holographic sight housing + glass lens
        box(ps, metal, light, ov, -0.024F, 0.076F, -0.06F, 0.024F, 0.088F, 0.03F, 70, 74, 80);
        box(ps, metal, light, ov, -0.024F, 0.088F, -0.05F, -0.018F, 0.130F, 0.02F, 70, 74, 80);
        box(ps, metal, light, ov, 0.018F, 0.088F, -0.05F, 0.024F, 0.130F, 0.02F, 70, 74, 80);
        box(ps, metal, light, ov, -0.024F, 0.126F, -0.05F, 0.024F, 0.134F, 0.02F, 70, 74, 80);
        box(ps, optic, light, ov, -0.018F, 0.089F, -0.02F, 0.018F, 0.125F, -0.014F, 120, 220, 255);
        // Animated detachable STANAG magazine
        ps.pushPose();
        ps.translate(0.0F, magDropY, -0.10F);
        ps.mulPose(Axis.XP.rotationDegrees(-magTilt));
        box(ps, metal, light, ov, -0.018F, -0.165F, -0.032F, 0.018F, -0.022F, 0.036F, 112, 116, 122);
        ps.popPose();
    }

    private void drawGlock19(PoseStack ps, VertexConsumer metal, VertexConsumer poly,
                             int light, int ov, float magDropY, float magTilt, float slidePull) {
        // Polymer lower frame
        box(ps, poly, light, ov, -0.020F, -0.018F, -0.22F, 0.020F, 0.016F, 0.06F, 78, 82, 88);
        // Grip + trigger guard
        box(ps, poly, light, ov, -0.019F, -0.145F, 0.005F, 0.019F, -0.010F, 0.065F, 70, 74, 80);
        box(ps, poly, light, ov, -0.008F, -0.058F, -0.065F, 0.008F, -0.018F, 0.005F, 70, 74, 80);
        // Reciprocating steel slide
        ps.pushPose();
        ps.translate(0.0F, 0.0F, slidePull * 0.75F);
        box(ps, metal, light, ov, -0.022F, 0.016F, -0.245F, 0.022F, 0.056F, 0.068F, 165, 172, 182);
        // Iron sights
        box(ps, metal, light, ov, -0.015F, 0.056F, 0.042F, 0.015F, 0.068F, 0.060F, 240, 245, 250);
        box(ps, metal, light, ov, -0.005F, 0.056F, -0.238F, 0.005F, 0.068F, -0.220F, 255, 195, 90);
        ps.popPose();
        // Exposed barrel inside ejection port
        box(ps, metal, light, ov, -0.010F, 0.026F, -0.262F, 0.010F, 0.046F, -0.20F, 100, 104, 112);
        // Detachable magazine
        ps.pushPose();
        ps.translate(0.0F, magDropY, 0.032F);
        ps.mulPose(Axis.XP.rotationDegrees(-magTilt));
        box(ps, metal, light, ov, -0.014F, -0.155F, -0.022F, 0.014F, -0.022F, 0.022F, 118, 122, 130);
        ps.popPose();
    }

    private void drawRemington870(PoseStack ps, VertexConsumer metal, VertexConsumer poly, VertexConsumer wood,
                                 int light, int ov, float magDropY, float pumpPull) {
        // Heavy receiver
        box(ps, metal, light, ov, -0.028F, 0.005F, -0.18F, 0.028F, 0.068F, 0.12F, 145, 150, 158);
        // Walnut buttstock
        box(ps, wood, light, ov, -0.024F, -0.068F, 0.12F, 0.024F, 0.052F, 0.36F, 200, 180, 160);
        box(ps, wood, light, ov, -0.022F, -0.095F, 0.30F, 0.022F, 0.040F, 0.38F, 180, 160, 140);
        // Long barrel + under-barrel magazine tube
        box(ps, metal, light, ov, -0.015F, 0.032F, -0.71F, 0.015F, 0.062F, -0.18F, 150, 156, 164);
        box(ps, metal, light, ov, -0.013F, 0.004F, -0.60F, 0.013F, 0.028F, -0.18F, 115, 120, 128);
        // Sliding pump forend (walnut!)
        ps.pushPose();
        ps.translate(0.0F, 0.0F, pumpPull * 1.15F + Math.abs(magDropY) * 0.25F);
        box(ps, wood, light, ov, -0.030F, -0.018F, -0.44F, 0.030F, 0.030F, -0.25F, 210, 185, 160);
        ps.popPose();
        // Bead front sight
        box(ps, metal, light, ov, -0.005F, 0.062F, -0.695F, 0.005F, 0.072F, -0.680F, 255, 200, 80);
    }

    private void drawM24(PoseStack ps, VertexConsumer metal, VertexConsumer poly, VertexConsumer optic,
                         int light, int ov, float magDropY, float magTilt, float boltPull) {
        // Olive/dark tactical chassis stock
        box(ps, poly, light, ov, -0.028F, -0.036F, -0.34F, 0.028F, 0.028F, 0.24F, 92, 98, 86);
        box(ps, poly, light, ov, -0.024F, -0.068F, 0.24F, 0.024F, 0.038F, 0.42F, 86, 92, 82);
        // Cheek riser
        box(ps, poly, light, ov, -0.020F, 0.038F, 0.26F, 0.020F, 0.062F, 0.36F, 72, 76, 70);
        // Steel receiver & long fluted barrel + suppressor brake
        box(ps, metal, light, ov, -0.024F, 0.026F, -0.18F, 0.024F, 0.066F, 0.14F, 155, 160, 170);
        box(ps, metal, light, ov, -0.013F, 0.032F, -0.78F, 0.013F, 0.056F, -0.18F, 140, 145, 155);
        box(ps, metal, light, ov, -0.019F, 0.026F, -0.84F, 0.019F, 0.062F, -0.78F, 95, 98, 106);
        // Animated bolt handle cycling
        ps.pushPose();
        ps.translate(0.0F, 0.0F, boltPull * 1.1F);
        box(ps, metal, light, ov, 0.024F, 0.042F, 0.02F, 0.068F, 0.056F, 0.038F, 215, 220, 228);
        ps.popPose();
        // Elevated telescopic sniper scope + mount rings + lenses
        box(ps, metal, light, ov, -0.016F, 0.066F, -0.08F, 0.016F, 0.095F, -0.05F, 80, 84, 90);
        box(ps, metal, light, ov, -0.016F, 0.066F, 0.04F, 0.016F, 0.095F, 0.07F, 80, 84, 90);
        box(ps, metal, light, ov, -0.022F, 0.095F, -0.22F, 0.022F, 0.138F, 0.14F, 105, 110, 118);
        box(ps, metal, light, ov, -0.030F, 0.087F, -0.32F, 0.030F, 0.146F, -0.22F, 95, 100, 108);
        box(ps, optic, light, ov, -0.022F, 0.096F, -0.322F, 0.022F, 0.137F, -0.318F, 100, 200, 255);
        // Folding bipod legs tucked forward
        box(ps, metal, light, ov, -0.028F, -0.065F, -0.50F, -0.018F, -0.025F, -0.32F, 90, 94, 100);
        box(ps, metal, light, ov, 0.018F, -0.065F, -0.50F, 0.028F, -0.025F, -0.32F, 90, 94, 100);
        // Animated box magazine
        ps.pushPose();
        ps.translate(0.0F, magDropY, -0.08F);
        ps.mulPose(Axis.XP.rotationDegrees(-magTilt));
        box(ps, metal, light, ov, -0.018F, -0.115F, -0.045F, 0.018F, -0.032F, 0.045F, 115, 118, 126);
        ps.popPose();
    }

    private static void box(PoseStack ps, VertexConsumer vc, int light, int ov,
                            float x0, float y0, float z0, float x1, float y1, float z1,
                            int r, int g, int b) {
        PoseStack.Pose pose = ps.last();
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        // Top (+Y) slightly brighter, bottom darker for crisp 3D depth reading
        quad(vc, m, n, light, ov, x0,y1,z1, x1,y1,z1, x1,y1,z0, x0,y1,z0, 0,1,0, Math.min(255,r+20), Math.min(255,g+20), Math.min(255,b+20));
        quad(vc, m, n, light, ov, x0,y0,z0, x1,y0,z0, x1,y0,z1, x0,y0,z1, 0,-1,0, Math.max(0,r-35), Math.max(0,g-35), Math.max(0,b-35));
        quad(vc, m, n, light, ov, x0,y0,z1, x1,y0,z1, x1,y1,z1, x0,y1,z1, 0,0,1, r, g, b);
        quad(vc, m, n, light, ov, x1,y0,z0, x0,y0,z0, x0,y1,z0, x1,y1,z0, 0,0,-1, Math.max(0,r-15), Math.max(0,g-15), Math.max(0,b-15));
        quad(vc, m, n, light, ov, x0,y0,z0, x0,y0,z1, x0,y1,z1, x0,y1,z0, -1,0,0, Math.max(0,r-20), Math.max(0,g-20), Math.max(0,b-20));
        quad(vc, m, n, light, ov, x1,y0,z1, x1,y0,z0, x1,y1,z0, x1,y1,z1, 1,0,0, Math.min(255,r+10), Math.min(255,g+10), Math.min(255,b+10));
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f n, int light, int ov,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float nx, float ny, float nz, int r, int g, int b) {
        vc.vertex(m, x0,y0,z0).color(r,g,b,255).uv(0,1).overlayCoords(ov).uv2(light).normal(n, nx,ny,nz).endVertex();
        vc.vertex(m, x1,y1,z1).color(r,g,b,255).uv(1,1).overlayCoords(ov).uv2(light).normal(n, nx,ny,nz).endVertex();
        vc.vertex(m, x2,y2,z2).color(r,g,b,255).uv(1,0).overlayCoords(ov).uv2(light).normal(n, nx,ny,nz).endVertex();
        vc.vertex(m, x3,y3,z3).color(r,g,b,255).uv(0,0).overlayCoords(ov).uv2(light).normal(n, nx,ny,nz).endVertex();
    }

    private static void drawFlashQuad(PoseStack ps, VertexConsumer vc, float x0, float y0, float z, float x1, float y1, float z2) {
        PoseStack.Pose pose = ps.last();
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        int full = LightTexture.FULL_BRIGHT;
        int ov = OverlayTexture.NO_OVERLAY;
        vc.vertex(m, x0,y0,z).color(255,255,255,240).uv(0,1).overlayCoords(ov).uv2(full).normal(n, 0,0,1).endVertex();
        vc.vertex(m, x1,y0,z).color(255,255,255,240).uv(1,1).overlayCoords(ov).uv2(full).normal(n, 0,0,1).endVertex();
        vc.vertex(m, x1,y1,z2).color(255,255,255,240).uv(1,0).overlayCoords(ov).uv2(full).normal(n, 0,0,1).endVertex();
        vc.vertex(m, x0,y1,z2).color(255,255,255,240).uv(0,0).overlayCoords(ov).uv2(full).normal(n, 0,0,1).endVertex();
    }
}
