package com.manhuntmod.client.render;

import com.manhuntmod.ManhuntMod;
import com.manhuntmod.item.RiotShieldItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

public class RiotShieldRenderer extends BlockEntityWithoutLevelRenderer {
    private static final ResourceLocation TEX = new ResourceLocation(ManhuntMod.MODID, "textures/item/riot_shield_3d.png");
    private static RiotShieldRenderer INSTANCE;

    private RiotShieldRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    public static RiotShieldRenderer getInstance() {
        if (INSTANCE == null) INSTANCE = new RiotShieldRenderer();
        return INSTANCE;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        ps.pushPose();
        ps.translate(0.5, 0.5, 0.5);

        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        boolean blocking = (p != null && p.isUsingItem() && p.getUseItem() == stack) || RiotShieldItem.isGuardActive(stack);
        boolean overloaded = RiotShieldItem.isOverloaded(stack);
        float hpRatio = RiotShieldItem.getShieldHp(stack) / RiotShieldItem.MAX_SHIELD_HP;

        if (ctx == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND) {
            if (blocking) {
                ps.translate(-0.26, 0.08, -0.05);
                ps.mulPose(new Quaternionf().rotationXYZ(0.05F, (float) Math.toRadians(14), (float) Math.toRadians(-6)));
            } else if (overloaded) {
                ps.translate(0.05, -0.35, 0.05);
                ps.mulPose(new Quaternionf().rotationX((float) Math.toRadians(45)));
            } else {
                ps.translate(0.08, -0.10, 0.05);
                ps.mulPose(new Quaternionf().rotationY((float) Math.toRadians(-18)));
            }
        } else if (ctx == ItemDisplayContext.FIRST_PERSON_LEFT_HAND) {
            if (blocking) {
                ps.translate(0.16, 0.02, -0.06);
                ps.mulPose(new Quaternionf().rotationXYZ(0.04F, (float) Math.toRadians(-16), (float) Math.toRadians(5)));
            } else if (overloaded) {
                ps.translate(-0.05, -0.35, 0.05);
                ps.mulPose(new Quaternionf().rotationX((float) Math.toRadians(45)));
            } else {
                ps.translate(-0.08, -0.10, 0.05);
                ps.mulPose(new Quaternionf().rotationY((float) Math.toRadians(18)));
            }
        } else if (ctx == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND || ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND) {
            if (blocking) {
                ps.translate(0.0, 0.0, -0.25);
                ps.mulPose(new Quaternionf().rotationY((float) Math.toRadians(75)));
            } else {
                ps.translate(0.0, -0.05, 0.0);
                ps.mulPose(new Quaternionf().rotationY((float) Math.toRadians(90)));
            }
        }

        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(TEX));

        // Lower ballistic steel body plate
        BoxMeshHelper.drawBox(ps, vc, light, overlay, -6.5F, -10.5F, -1.0F, 6.5F, 2.5F, 1.0F, 0, 0, 32, 32, 1, 1, 1, 1);
        // Upper steel brow & side armor rails flanking viewport
        BoxMeshHelper.drawBox(ps, vc, light, overlay, -6.5F, 8.2F, -1.1F, 6.5F, 10.8F, 1.1F, 0, 0, 32, 16, 1, 1, 1, 1);
        BoxMeshHelper.drawBox(ps, vc, light, overlay, -6.5F, 2.5F, -1.0F, -4.4F, 8.2F, 1.0F, 0, 0, 12, 32, 1, 1, 1, 1);
        BoxMeshHelper.drawBox(ps, vc, light, overlay, 4.4F, 2.5F, -1.0F, 6.5F, 8.2F, 1.0F, 20, 0, 32, 32, 1, 1, 1, 1);

        // Angled side wings (3D depth!)
        ps.pushPose();
        ps.translate(-6.5 / 16.0, 0, 0);
        ps.mulPose(new Quaternionf().rotationY((float) Math.toRadians(-28)));
        BoxMeshHelper.drawBox(ps, vc, light, overlay, -2.4F, -10.0F, -0.8F, 0.0F, 10.2F, 0.8F, 0, 0, 16, 32, 1, 1, 1, 1);
        ps.popPose();

        ps.pushPose();
        ps.translate(6.5 / 16.0, 0, 0);
        ps.mulPose(new Quaternionf().rotationY((float) Math.toRadians(28)));
        BoxMeshHelper.drawBox(ps, vc, light, overlay, 0.0F, -10.0F, -0.8F, 2.4F, 10.2F, 0.8F, 0, 0, 16, 32, 1, 1, 1, 1);
        ps.popPose();

        // Rear ergonomic grip bar & arm straps
        BoxMeshHelper.drawBox(ps, vc, light, overlay, -1.0F, -3.5F, 1.0F, 1.0F, 3.5F, 2.8F, 32, 32, 64, 64, 1, 1, 1, 1);
        BoxMeshHelper.drawBox(ps, vc, light, overlay, -4.2F, -1.5F, 0.9F, -2.8F, 2.2F, 2.5F, 32, 32, 64, 64, 1, 1, 1, 1);

        // Glowing integrity LED strip on top brow (Cyan >50%, Amber <=50%, Red=Overloaded)
        float ledU0 = overloaded ? 24 : (hpRatio > 0.5F ? 0 : 16);
        float ledU1 = overloaded ? 32 : (hpRatio > 0.5F ? 16 : 24);
        BoxMeshHelper.drawBox(ps, vc, 0xF000F0, overlay, -4.5F, 9.0F, -1.25F, 4.5F, 9.7F, 1.25F, ledU0, 32, ledU1, 48, 1, 1, 1, 1);

        // Semi-transparent polycarbonate ballistic glass viewport
        VertexConsumer tvc = buf.getBuffer(RenderType.entityTranslucent(TEX));
        BoxMeshHelper.drawBox(ps, tvc, light, overlay, -4.4F, 2.5F, -0.55F, 4.4F, 8.2F, 0.55F, 32, 0, 64, 32, 1, 1, 1, 0.68F);

        ps.popPose();
    }
}
