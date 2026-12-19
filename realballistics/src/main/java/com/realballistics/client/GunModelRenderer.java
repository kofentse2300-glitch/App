package com.realballistics.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.realballistics.RealBallistics;
import com.realballistics.item.GunItem;
import com.realballistics.item.GunType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Single-draw-call multi-part 3D tactical firearm renderer using a 4x4 textured PBR-style palette atlas.
 * Engineered for crisp silhouettes and blazing FPS on Zalith Launcher.
 */
public class GunModelRenderer extends BlockEntityWithoutLevelRenderer {
    public static final ResourceLocation PALETTE =
            new ResourceLocation(RealBallistics.MOD_ID, "textures/misc/gun_palette.png");

    // Palette tile indices (4x4 grid)
    private static final int T_GUNMETAL = 0;
    private static final int T_BARREL = 1;
    private static final int T_POLYMER = 2;
    private static final int T_BOLT = 3;
    private static final int T_RAIL = 4;
    private static final int T_BRASS = 5;
    private static final int T_WOOD = 6;
    private static final int T_TAN = 7;
    private static final int T_GLASS = 8;
    private static final int T_REDDOT = 9;
    private static final int T_FLASH = 10;
    private static final int T_CARBON = 11;
    private static final int T_CHROME = 12;
    private static final int T_IRON = 13;
    private static final int T_SHELL = 14;
    private static final int T_SCRATCH = 15;

    private static GunModelRenderer instance;

    // Live animation hooks updated by FirstPersonAnimator
    public static float animBoltSlide = 0.0f;    // 0..1 rearward blowback / pistol slide
    public static float animPumpOffset = 0.0f;   // 0..1 shotgun pump rack
    public static float animMagDrop = 0.0f;      // 0..1 magazine detach drop
    public static float animMagTilt = 0.0f;      // degrees magazine tilt during reload
    public static float animMuzzleFlash = 0.0f;  // 0..1 flash burst

    public GunModelRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet modelSet) {
        super(dispatcher, modelSet);
    }

    public static GunModelRenderer getInstance() {
        if (instance == null) {
            Minecraft mc = Minecraft.getInstance();
            instance = new GunModelRenderer(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels());
        }
        return instance;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffer, int light, int overlay) {
        if (!(stack.getItem() instanceof GunItem gunItem)) return;
        boolean fp = context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                || context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
        renderGun(gunItem.getGunType(), pose, buffer, light, overlay,
                fp ? animBoltSlide : 0.0f,
                fp ? animPumpOffset : 0.0f,
                fp ? animMagDrop : 0.0f,
                fp ? animMagTilt : 0.0f,
                fp ? animMuzzleFlash : 0.0f);
    }

    public static void renderGun(GunType type, PoseStack pose, MultiBufferSource buffer,
                                 int light, int overlay,
                                 float boltSlide, float pumpOffset, float magDrop,
                                 float magTilt, float muzzleFlash) {
        pose.pushPose();
        // Normalize origin around receiver grip center pointing down -Z (Minecraft forward)
        pose.translate(0.5, 0.5, 0.5);

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(PALETTE));
        switch (type) {
            case M4A1 -> renderM4A1(pose, vc, light, overlay, boltSlide, magDrop, magTilt, muzzleFlash);
            case M9A3 -> renderM9A3(pose, vc, light, overlay, boltSlide, magDrop, magTilt, muzzleFlash);
            case M870 -> renderM870(pose, vc, light, overlay, boltSlide, pumpOffset, magDrop, muzzleFlash);
        }

        pose.popPose();
    }

    private static void renderM4A1(PoseStack pose, VertexConsumer vc, int light, int overlay,
                                   float bolt, float magDrop, float magTilt, float flash) {
        // Upper & lower receiver
        box(pose, vc, -0.055f, -0.045f, -0.22f, 0.055f, 0.055f, 0.14f, T_GUNMETAL, light, overlay);
        box(pose, vc, -0.048f, -0.085f, -0.06f, 0.048f, -0.042f, 0.12f, T_GUNMETAL, light, overlay);
        // Dust cover / ejection port detail
        box(pose, vc, 0.052f, -0.01f, -0.09f, 0.062f, 0.032f, 0.02f, T_IRON, light, overlay);
        // Reciprocating bolt carrier visible inside ejection port
        box(pose, vc, 0.045f, -0.005f, -0.085f + bolt * 0.065f, 0.058f, 0.028f, -0.015f + bolt * 0.065f, T_BOLT, light, overlay);
        // Charging handle
        box(pose, vc, -0.036f, 0.035f, 0.12f + bolt * 0.055f, 0.036f, 0.055f, 0.165f + bolt * 0.055f, T_BOLT, light, overlay);

        // Top Picatinny rail
        box(pose, vc, -0.034f, 0.055f, -0.21f, 0.034f, 0.070f, 0.13f, T_RAIL, light, overlay);

        // Holographic / Red-Dot Optic
        box(pose, vc, -0.042f, 0.070f, -0.02f, 0.042f, 0.092f, 0.07f, T_IRON, light, overlay); // base
        box(pose, vc, -0.044f, 0.092f, -0.01f, -0.034f, 0.155f, 0.055f, T_TAN, light, overlay); // left hood
        box(pose, vc, 0.034f, 0.092f, -0.01f, 0.044f, 0.155f, 0.055f, T_TAN, light, overlay);   // right hood
        box(pose, vc, -0.044f, 0.148f, -0.01f, 0.044f, 0.160f, 0.055f, T_TAN, light, overlay);  // top hood
        // Optic glass lens + glowing red dot center
        box(pose, vc, -0.034f, 0.094f, 0.018f, 0.034f, 0.146f, 0.022f, T_GLASS, 0x00F000F0, overlay);
        box(pose, vc, -0.0045f, 0.116f, 0.023f, 0.0045f, 0.125f, 0.026f, T_REDDOT, 0x00F000F0, overlay);

        // Handguard (free-float M-LOK / carbon style)
        box(pose, vc, -0.046f, -0.038f, -0.50f, 0.046f, 0.048f, -0.22f, T_CARBON, light, overlay);
        box(pose, vc, -0.028f, 0.048f, -0.49f, 0.028f, 0.062f, -0.22f, T_RAIL, light, overlay);
        // Front flip sight post
        box(pose, vc, -0.016f, 0.062f, -0.48f, 0.016f, 0.098f, -0.46f, T_IRON, light, overlay);

        // Vertical tactical foregrip
        box(pose, vc, -0.026f, -0.175f, -0.37f, 0.026f, -0.038f, -0.31f, T_POLYMER, light, overlay);

        // Outer barrel & flash hider / muzzle brake
        box(pose, vc, -0.020f, -0.005f, -0.72f, 0.020f, 0.035f, -0.50f, T_BARREL, light, overlay);
        box(pose, vc, -0.028f, -0.013f, -0.78f, 0.028f, 0.043f, -0.71f, T_SCRATCH, light, overlay);

        // Buffer tube & collapsible crane stock
        box(pose, vc, -0.028f, -0.015f, 0.14f, 0.028f, 0.040f, 0.36f, T_BARREL, light, overlay);
        box(pose, vc, -0.042f, -0.075f, 0.25f, 0.042f, 0.048f, 0.44f, T_POLYMER, light, overlay);
        box(pose, vc, -0.045f, -0.105f, 0.41f, 0.045f, 0.052f, 0.46f, T_IRON, light, overlay); // buttpad

        // Pistol grip (angled)
        pose.pushPose();
        pose.translate(0, -0.08f, 0.10f);
        pose.mulPose(Axis.XP.rotationDegrees(-18));
        box(pose, vc, -0.032f, -0.15f, -0.036f, 0.032f, 0.02f, 0.042f, T_POLYMER, light, overlay);
        pose.popPose();

        // Trigger guard + chrome trigger
        box(pose, vc, -0.012f, -0.12f, -0.01f, 0.012f, -0.108f, 0.065f, T_GUNMETAL, light, overlay);
        box(pose, vc, -0.008f, -0.105f, 0.032f, 0.008f, -0.075f, 0.044f, T_CHROME, light, overlay);

        // Detachable curved 30-round magazine (animated drop + tilt during reload!)
        pose.pushPose();
        pose.translate(0, -0.06f - magDrop * 0.42f, -0.10f + magDrop * 0.08f);
        pose.mulPose(Axis.XP.rotationDegrees(10 + magTilt));
        box(pose, vc, -0.028f, -0.21f, -0.048f, 0.028f, 0.02f, 0.045f, T_POLYMER, light, overlay);
        box(pose, vc, -0.030f, -0.222f, -0.052f, 0.030f, -0.205f, 0.048f, T_SCRATCH, light, overlay);
        pose.popPose();

        if (flash > 0.05f) {
            renderMuzzleFlash(pose, vc, 0.0f, 0.015f, -0.82f, flash * 0.24f);
        }
    }

    private static void renderM9A3(PoseStack pose, VertexConsumer vc, int light, int overlay,
                                   float slide, float magDrop, float magTilt, float flash) {
        // Reciprocating upper slide
        float sOff = slide * 0.08f;
        box(pose, vc, -0.034f, 0.005f, -0.24f + sOff, 0.034f, 0.068f, 0.14f + sOff, T_TAN, light, overlay);
        // Ejection port brass peek
        box(pose, vc, 0.028f, 0.035f, -0.08f + sOff, 0.036f, 0.062f, 0.02f + sOff, T_IRON, light, overlay);
        // Iron sights (front + rear)
        box(pose, vc, -0.009f, 0.068f, -0.225f + sOff, 0.009f, 0.088f, -0.205f + sOff, T_REDDOT, 0x00F000F0, overlay);
        box(pose, vc, -0.028f, 0.068f, 0.11f + sOff, -0.011f, 0.086f, 0.132f + sOff, T_SCRATCH, light, overlay);
        box(pose, vc, 0.011f, 0.068f, 0.11f + sOff, 0.028f, 0.086f, 0.132f + sOff, T_SCRATCH, light, overlay);

        // Exposed barrel tip
        box(pose, vc, -0.018f, 0.018f, -0.29f, 0.018f, 0.054f, -0.20f, T_BARREL, light, overlay);

        // Lower frame + under-barrel tactical rail
        box(pose, vc, -0.032f, -0.038f, -0.22f, 0.032f, 0.008f, 0.12f, T_GUNMETAL, light, overlay);
        box(pose, vc, -0.024f, -0.050f, -0.21f, 0.024f, -0.036f, -0.08f, T_RAIL, light, overlay);

        // Hammer
        box(pose, vc, -0.014f, 0.010f, 0.13f, 0.014f, 0.052f, 0.165f, T_CHROME, light, overlay);

        // Trigger guard + trigger
        box(pose, vc, -0.010f, -0.095f, -0.05f, 0.010f, -0.082f, 0.03f, T_GUNMETAL, light, overlay);
        box(pose, vc, -0.006f, -0.080f, -0.002f, 0.006f, -0.038f, 0.012f, T_CHROME, light, overlay);

        // Angled grip
        pose.pushPose();
        pose.translate(0, -0.035f, 0.075f);
        pose.mulPose(Axis.XP.rotationDegrees(-16));
        box(pose, vc, -0.030f, -0.18f, -0.044f, 0.030f, 0.01f, 0.048f, T_POLYMER, light, overlay);

        // Detachable pistol magazine
        pose.translate(0, -magDrop * 0.36f, 0);
        pose.mulPose(Axis.XP.rotationDegrees(magTilt));
        box(pose, vc, -0.022f, -0.205f, -0.032f, 0.022f, -0.02f, 0.032f, T_SCRATCH, light, overlay);
        pose.popPose();

        if (flash > 0.05f) {
            renderMuzzleFlash(pose, vc, 0.0f, 0.036f, -0.34f, flash * 0.18f);
        }
    }

    private static void renderM870(PoseStack pose, VertexConsumer vc, int light, int overlay,
                                   float bolt, float pump, float magDrop, float flash) {
        // Heavy steel receiver
        box(pose, vc, -0.052f, -0.048f, -0.18f, 0.052f, 0.056f, 0.16f, T_GUNMETAL, light, overlay);
        // Ejection port + red 12-gauge shell peek
        box(pose, vc, 0.048f, -0.01f, -0.09f, 0.058f, 0.032f, 0.04f, T_IRON, light, overlay);
        box(pose, vc, 0.044f, -0.004f, -0.08f + bolt * 0.06f, 0.055f, 0.026f, 0.00f + bolt * 0.06f, T_SHELL, light, overlay);

        // Long top barrel + brass bead sight
        box(pose, vc, -0.028f, 0.004f, -0.78f, 0.028f, 0.056f, -0.18f, T_BARREL, light, overlay);
        box(pose, vc, -0.008f, 0.056f, -0.76f, 0.008f, 0.072f, -0.74f, T_BRASS, light, overlay);

        // Under-barrel magazine tube
        box(pose, vc, -0.024f, -0.042f, -0.68f, 0.024f, 0.002f, -0.18f, T_SCRATCH, light, overlay);
        // Barrel clamp
        box(pose, vc, -0.032f, -0.046f, -0.64f, 0.032f, 0.058f, -0.60f, T_IRON, light, overlay);

        // Ribbed walnut pump forend (animates backward & forward!)
        float pOff = pump * 0.14f;
        box(pose, vc, -0.048f, -0.062f, -0.48f + pOff, 0.048f, 0.008f, -0.26f + pOff, T_WOOD, light, overlay);

        // Walnut stock sloping down realistically
        pose.pushPose();
        pose.translate(0, -0.02f, 0.16f);
        pose.mulPose(Axis.XP.rotationDegrees(-11));
        box(pose, vc, -0.042f, -0.095f, -0.02f, 0.042f, 0.035f, 0.36f, T_WOOD, light, overlay);
        box(pose, vc, -0.045f, -0.115f, 0.35f, 0.045f, 0.042f, 0.40f, T_POLYMER, light, overlay);
        pose.popPose();

        // Trigger guard
        box(pose, vc, -0.012f, -0.105f, 0.03f, 0.012f, -0.092f, 0.11f, T_GUNMETAL, light, overlay);
        box(pose, vc, -0.008f, -0.092f, 0.072f, 0.008f, -0.050f, 0.085f, T_CHROME, light, overlay);

        // Shell loading indicator on reload
        if (magDrop > 0.02f) {
            box(pose, vc, -0.018f, -0.06f - magDrop * 0.24f, -0.05f, 0.018f, -0.02f - magDrop * 0.24f, 0.04f,
                    T_SHELL, light, overlay);
        }

        if (flash > 0.05f) {
            renderMuzzleFlash(pose, vc, 0.0f, 0.028f, -0.84f, flash * 0.34f);
        }
    }

    private static void renderMuzzleFlash(PoseStack pose, VertexConsumer vc, float x, float y, float z, float size) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(Axis.ZP.rotationDegrees((System.nanoTime() % 360)));
        int full = 0x00F000F0;
        box(pose, vc, -size, -size * 0.22f, -size * 0.2f, size, size * 0.22f, size * 0.6f, T_FLASH, full, 0);
        box(pose, vc, -size * 0.22f, -size, -size * 0.2f, size * 0.22f, size, size * 0.6f, T_FLASH, full, 0);
        pose.popPose();
    }

    private static void box(PoseStack pose, VertexConsumer vc,
                            float x0, float y0, float z0, float x1, float y1, float z1,
                            int tile, int light, int overlay) {
        int tx = tile % 4;
        int ty = tile / 4;
        float u0 = (tx * 16.0f + 0.5f) / 64.0f;
        float u1 = ((tx + 1) * 16.0f - 0.5f) / 64.0f;
        float v0 = (ty * 16.0f + 0.5f) / 64.0f;
        float v1 = ((ty + 1) * 16.0f - 0.5f) / 64.0f;

        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        Matrix3f n = last.normal();

        // Subtle baked directional face shading for realistic crispness even on low-end GPUs
        quad(vc, m, n, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0, 255, 255, 255, u0, v0, u1, v1, light, overlay); // UP
        quad(vc, m, n, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, -1, 0, 175, 175, 185, u0, v0, u1, v1, light, overlay); // DOWN
        quad(vc, m, n, x0, y1, z0, x1, y1, z0, x1, y0, z0, x0, y0, z0, 0, 0, -1, 215, 215, 222, u0, v0, u1, v1, light, overlay); // NORTH (-Z)
        quad(vc, m, n, x1, y1, z1, x0, y1, z1, x0, y0, z1, x1, y0, z1, 0, 0, 1, 200, 200, 208, u0, v0, u1, v1, light, overlay); // SOUTH (+Z)
        quad(vc, m, n, x1, y1, z0, x1, y1, z1, x1, y0, z1, x1, y0, z0, 1, 0, 0, 232, 232, 238, u0, v0, u1, v1, light, overlay); // EAST (+X)
        quad(vc, m, n, x0, y1, z1, x0, y1, z0, x0, y0, z0, x0, y0, z1, -1, 0, 0, 195, 195, 205, u0, v0, u1, v1, light, overlay); // WEST (-X)
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f n,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             float x4, float y4, float z4,
                             float nx, float ny, float nz,
                             int r, int g, int b,
                             float u0, float v0, float u1, float v1,
                             int light, int overlay) {
        vc.vertex(m, x1, y1, z1).color(r, g, b, 255).uv(u0, v0).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, 255).uv(u0, v1).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, 255).uv(u1, v1).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x4, y4, z4).color(r, g, b, 255).uv(u1, v0).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
    }
}
