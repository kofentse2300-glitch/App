package dev.regen.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.regen.Body;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

/** Wounds, regrowing anatomy and scars, attached to the joints of the player model. */
public class RegrowLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public RegrowLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing,
                       float limbAmount, float partial, float age, float headYaw, float headPitch) {
        Body b = ClientState.get(player.getId());
        if (b == null || player.isInvisible() || !(getParentModel() instanceof RegenModel model)) return;
        VertexConsumer out = Shapes.buffer(buffers);
        for (int i = 0; i < Body.PARTS; i++) {
            if (!b.gone[i] && b.scars[i] == 0) continue;
            ModelPart part = model.part(i);
            float x = part.xScale, y = part.yScale, z = part.zScale;
            part.xScale = part.yScale = part.zScale = 1;
            pose.pushPose();
            part.translateAndRotate(pose);
            if (b.gone[i]) Anatomy.regrow(pose, out, i, model.slim, b.grow[i], age, light, true);
            else Anatomy.scars(pose, out, i, model.slim, b.scars[i], light);
            pose.popPose();
            part.xScale = x;
            part.yScale = y;
            part.zScale = z;
        }
    }
}
