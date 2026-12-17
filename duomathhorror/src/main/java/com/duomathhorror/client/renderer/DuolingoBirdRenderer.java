package com.duomathhorror.client.renderer;

import com.duomathhorror.DuoMathHorrorMod;
import com.duomathhorror.client.model.DuolingoBirdModel;
import com.duomathhorror.entity.DuolingoBirdEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class DuolingoBirdRenderer extends MobRenderer<DuolingoBirdEntity, DuolingoBirdModel<DuolingoBirdEntity>> {
    private static final ResourceLocation NORMAL_TEX =
            new ResourceLocation(DuoMathHorrorMod.MODID, "textures/entity/duolingo_bird.png");
    private static final ResourceLocation ANGRY_TEX =
            new ResourceLocation(DuoMathHorrorMod.MODID, "textures/entity/duolingo_bird_angry.png");

    public DuolingoBirdRenderer(EntityRendererProvider.Context context) {
        super(context, new DuolingoBirdModel<>(context.bakeLayer(DuolingoBirdModel.LAYER_LOCATION)), 0.65F);
    }

    @Override
    public ResourceLocation getTextureLocation(DuolingoBirdEntity entity) {
        int p = entity.getPhase();
        return (p == DuolingoBirdEntity.PHASE_HUNT || p == DuolingoBirdEntity.PHASE_JUMPSCARE || entity.getAnger() >= 6)
                ? ANGRY_TEX : NORMAL_TEX;
    }
}
