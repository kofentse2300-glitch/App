package dev.saint.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.saint.SaintFrontier;
import dev.saint.entity.Kind;
import dev.saint.entity.SfMonster;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class MonsterRenderer extends MobRenderer<SfMonster, EntityModel<SfMonster>> {
    private final ResourceLocation tex;
    private final float scale;

    @SuppressWarnings("unchecked")
    public MonsterRenderer(EntityRendererProvider.Context ctx, Kind k) {
        super(ctx, model(ctx, k), 0.5f * k.scale);
        this.tex = new ResourceLocation(SaintFrontier.ID, "textures/entity/monster/" + k.id() + ".png");
        this.scale = k.scale;
    }

    private static EntityModel<SfMonster> model(EntityRendererProvider.Context ctx, Kind k) {
        return switch (k.model) {
            case "quad" -> new MonsterModels.Quad(ctx.bakeLayer(ClientEvents.QUAD_LAYER));
            case "kraken" -> new MonsterModels.Kraken(ctx.bakeLayer(ClientEvents.KRAKEN_LAYER));
            case "floater" -> new MonsterModels.Floater(ctx.bakeLayer(ClientEvents.FLOAT_LAYER));
            default -> new MonsterModels.Biped(ctx.bakeLayer(ClientEvents.BIPED_LAYER));
        };
    }

    @Override
    protected void scale(SfMonster e, PoseStack ps, float pt) {
        ps.scale(scale, scale, scale);
    }

    @Override
    public ResourceLocation getTextureLocation(SfMonster e) {
        return tex;
    }
}
