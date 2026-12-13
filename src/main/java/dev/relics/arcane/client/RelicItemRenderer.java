package dev.relics.arcane.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.relics.arcane.ArcaneRelics;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Every relic is a live 3D model: spinning, floating parts that speed up while charging. */
public class RelicItemRenderer extends BlockEntityWithoutLevelRenderer {
    public RelicItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    private static void spin(PoseStack s, float deg) { s.mulPose(Axis.YP.rotationDegrees(deg)); }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack s, MultiBufferSource buf, int light, int overlay) {
        float t = (Util.getMillis() % 3_600_000L) / 50f;
        var p = Minecraft.getInstance().player;
        float c = p != null && p.isUsingItem() && p.getUseItem() == stack ? Math.min(1f, p.getTicksUsingItem() / 30f) : 0;
        float fast = t * (1 + c * 3);
        float pulse = (float) (Math.sin(t * 0.15f) * 0.5 + 0.5);
        s.pushPose();
        s.translate(0.5, 0.5, 0.5);
        VertexConsumer v = Draw.solid(buf);
        Item i = stack.getItem();
        if (i == ArcaneRelics.RIFT_EDGE.get()) {
            Draw.box(s, v, -.035, -.45, -.035, .035, -.18, .035, 0x221830, light);
            Draw.box(s, v, -.17, -.19, -.05, .17, -.12, .05, 0xE8B43C, light);
            s.pushPose(); s.translate(0, -.48, 0); Draw.gem(s, v, .06, .07, 0xE8B43C, light); s.popPose();
            // blade shards drift apart as it charges
            for (int k = 0; k < 4; k++) {
                s.pushPose();
                double gap = c * .05 * k + Math.sin(t * .2 + k) * .008;
                s.translate(Math.sin(k * 2.1) * c * .04, -.04 + k * .17 + gap, 0);
                Draw.box(s, v, -.075 + k * .012, -.07, -.018, .075 - k * .012, .075, .018, k % 2 == 0 ? 0xB050FF : 0xD9A0FF, Draw.FULL);
                s.popPose();
            }
            VertexConsumer g = Draw.glow(buf);
            Draw.gquad(s, g, new Vec3(-.12, -.1, 0), new Vec3(.12, -.1, 0), new Vec3(.01, .68 + c * .2, 0), new Vec3(-.01, .68 + c * .2, 0), 0x8020FF, 60 + (int) (c * 120));
        } else if (i == ArcaneRelics.AEGIS_GLOBE.get()) {
            Draw.box(s, v, -.28, -.45, -.28, .28, -.36, .28, 0xE8B43C, light);
            Draw.box(s, v, -.2, -.36, -.2, .2, -.3, .2, 0x3A2A55, light);
            s.pushPose(); spin(s, fast * 3); Draw.gem(s, v, .11, .16, 0x70E8FF, Draw.FULL); s.popPose();
            VertexConsumer g = Draw.glow(buf);
            s.pushPose(); s.translate(0, .02, 0); Draw.sphere(s, g, .3, 0x50C8FF, 35 + (int) (c * 60), 8, 12, false);
            s.mulPose(Axis.ZP.rotationDegrees(25)); spin(s, fast * 5); Draw.ring(s, g, .34, .38, 0xBEF5FF, 200, 24); s.popPose();
        } else if (i == ArcaneRelics.SINGULARITY_CORE.get()) {
            s.pushPose(); spin(s, fast * 4); s.mulPose(Axis.XP.rotationDegrees(fast * 3)); Draw.cube(s, v, .13 + pulse * .02, 0x08010F, light); s.popPose();
            VertexConsumer g = Draw.glow(buf);
            Draw.sphere(s, g, .2 + pulse * .02, 0x6010A0, 70, 8, 10, false);
            for (int k = 0; k < 3; k++) {
                s.pushPose(); s.mulPose(Axis.ZP.rotationDegrees(k * 60 - 60)); s.mulPose(Axis.XP.rotationDegrees(20 + k * 25));
                spin(s, fast * (6 + k * 2)); Draw.ring(s, g, .3 + k * .04, .34 + k * .04, 0xB050FF, 180, 20); s.popPose();
            }
        } else if (i == ArcaneRelics.TREMOR_MAUL.get()) {
            Draw.box(s, v, -.045, -.5, -.045, .045, .15, .045, 0x6E4A2C, light);
            Draw.box(s, v, -.07, -.52, -.07, .07, -.44, .07, 0xE8B43C, light);
            Draw.box(s, v, -.3, .12, -.15, .3, .45, .15, 0x7A828E, light);
            Draw.box(s, v, -.38, .09, -.18, -.28, .48, .18, 0x2E2A36, light);
            Draw.box(s, v, .28, .09, -.18, .38, .48, .18, 0x2E2A36, light);
            int rune = c > 0 ? 0xFF7A20 : 0xC89030;
            Draw.box(s, v, -.06, .23, -.165, .06, .35, .165, rune, Draw.FULL);
            VertexConsumer g = Draw.glow(buf);
            if (c > 0) { s.pushPose(); s.translate(0, .28, 0); spin(s, fast * 8); Draw.ring(s, g, .4, .4 + c * .14, 0xFF8020, 150, 16); s.popPose(); }
        } else if (i == ArcaneRelics.STASIS_HOURGLASS.get()) {
            Draw.box(s, v, -.27, -.46, -.27, .27, -.38, .27, 0xE8B43C, light);
            Draw.box(s, v, -.27, .38, -.27, .27, .46, .27, 0xE8B43C, light);
            for (int x = -1; x <= 1; x += 2) for (int z = -1; z <= 1; z += 2)
                Draw.box(s, v, x * .21 - .025, -.38, z * .21 - .025, x * .21 + .025, .38, z * .21 + .025, 0x6E4A2C, light);
            s.pushPose(); s.translate(0, -.22, 0); Draw.gem(s, v, .17, .15, 0xF0D078, light); s.popPose();
            s.pushPose(); s.translate(0, .16, 0); spin(s, t * 2); Draw.gem(s, v, .1, .12, 0xF0D078, light); s.popPose();
            for (int k = 0; k < 4; k++) {       // falling sand
                float y = .06f - ((t * .03f + k * .25f) % 1f) * .24f;
                Draw.box(s, v, -.012, y, -.012, .012, y + .025, .012, 0xFFE9A0, Draw.FULL);
            }
            VertexConsumer g = Draw.glow(buf);
            s.pushPose(); spin(s, t * 3); Draw.ring(s, g, .36, .39, 0xFFD040, 140, 12); s.popPose();
        } else if (i == ArcaneRelics.PRISM_LANCE.get()) {
            Draw.box(s, v, -.03, -.5, -.03, .03, .05, .03, 0x2A3A6E, light);
            s.pushPose(); s.translate(0, .24, 0); spin(s, fast * 3); Draw.gem(s, v, .11, .26, 0x50DCF5, Draw.FULL); s.popPose();
            for (int k = 0; k < 3; k++) {
                s.pushPose(); spin(s, fast * 5 + k * 120); s.translate(.22 - c * .08, .24 + Math.sin(t * .2 + k * 2) * .05, 0);
                Draw.gem(s, v, .035, .08, 0x4678FF, Draw.FULL); s.popPose();
            }
        } else if (i == ArcaneRelics.STAR_CALLER.get()) {
            Draw.box(s, v, -.03, -.5, -.03, .03, .14, .03, 0x3A2A55, light);
            Draw.box(s, v, -.06, .12, -.06, .06, .17, .06, 0xE8B43C, light);
            s.pushPose(); s.translate(0, .34, 0); spin(s, fast * 2);
            for (int k = 0; k < 3; k++) {
                s.pushPose();
                if (k == 1) s.mulPose(Axis.ZP.rotationDegrees(90));
                if (k == 2) s.mulPose(Axis.XP.rotationDegrees(90));
                Draw.gem(s, v, .05, .19 + c * .05, 0xFFB040, Draw.FULL);
                s.popPose();
            }
            VertexConsumer g = Draw.glow(buf);
            Draw.sphere(s, g, .15 + pulse * .03 + c * .08, 0xFF6010, 70, 6, 8, false);
            s.popPose();
        } else {                                                 // Titan Glove
            Draw.box(s, v, -.17, -.45, -.13, .17, -.18, .13, 0x3A3540, light);
            Draw.box(s, v, -.2, -.18, -.15, .2, .12, .15, 0x8A92A0, light);
            float curl = c * 45;
            for (int k = 0; k < 4; k++) {
                s.pushPose(); s.translate(-.15 + k * .1, .12, 0);
                s.mulPose(Axis.XP.rotationDegrees(curl + (float) Math.sin(t * .1 + k) * 4));
                Draw.box(s, v, -.04, 0, -.05, .04, .22, .05, 0x8A92A0, light);
                Draw.box(s, v, -.042, .2, -.052, .042, .27, .052, 0xE8B43C, light);
                s.popPose();
            }
            Draw.box(s, v, .2, -.12, -.06, .29, .08, .06, 0x8A92A0, light);
            s.pushPose(); s.translate(0, -.03, .17); s.mulPose(Axis.ZP.rotationDegrees(fast * 4)); Draw.cube(s, v, .06, 0x40FFB0, Draw.FULL); s.popPose();
        }
        s.popPose();
    }
}
