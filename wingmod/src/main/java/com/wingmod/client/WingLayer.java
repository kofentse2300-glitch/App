package com.wingmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;

public class WingLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private final WingModel wings;

    public WingLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, WingModel wings) {
        super(parent);
        this.wings = wings;
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buf, int light, AbstractClientPlayer pl, float limbSwing,
                       float limbSwingAmount, float pt, float age, float headYaw, float headPitch) {
        PlayerFx fx = FxTracker.get(pl.getUUID());
        if (fx == null || fx.unfoldAt(pt) < 0.01f || pl.isInvisible() || pl.isSpectator()) return;
        wings.animate(fx, pt, age, pl.onGround());
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(WingModel.TEXTURE));
        ps.pushPose();
        wings.root.render(ps, vc, light, OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, 1f);
        ps.popPose();
    }
}
