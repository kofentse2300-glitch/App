package dev.saint.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.saint.SaintFrontier;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Horns, fins, wings and a tint: what the three transformations look like. */
public class FormLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    static final ResourceLocation WHITE = new ResourceLocation(SaintFrontier.ID, "textures/entity/white.png");
    static final ResourceLocation[] TEX = {null,
            new ResourceLocation(SaintFrontier.ID, "textures/entity/form_oni.png"),
            new ResourceLocation(SaintFrontier.ID, "textures/entity/form_sea.png"),
            new ResourceLocation(SaintFrontier.ID, "textures/entity/form_dragon.png")};
    static final float[][] TINT = {null, {1f, 0.18f, 0.08f, 0.30f}, {0.1f, 0.85f, 0.95f, 0.30f}, {1f, 0.72f, 0.15f, 0.28f}};

    private final ModelPart root;

    public FormLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        root = models.bakeLayer(ClientEvents.FORM_LAYER);
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        CubeDeformation d = CubeDeformation.NONE;
        // oni horns: two stacked cubes each, leaning out and back
        for (int side = -1; side <= 1; side += 2) {
            String n = side < 0 ? "r" : "l";
            PartDefinition h = r.addOrReplaceChild("horn_" + n, CubeListBuilder.create().texOffs(0, 0).addBox(-1.2f, -3.2f, -1.2f, 2.4f, 3.2f, 2.4f, d),
                    PartPose.offsetAndRotation(side * 2.8f, -8f, -0.5f, -0.25f, 0, side * 0.35f));
            h.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(0, 8).addBox(-0.7f, -3.0f, -0.7f, 1.4f, 3.0f, 1.4f, d),
                    PartPose.offsetAndRotation(0, -3.0f, 0, -0.2f, 0, side * 0.3f));
            // dragon horns sweep further back
            PartDefinition dh = r.addOrReplaceChild("dhorn_" + n, CubeListBuilder.create().texOffs(0, 0).addBox(-1f, -1f, 0, 2f, 2f, 4f, d),
                    PartPose.offsetAndRotation(side * 2.6f, -7f, 1.5f, 0.35f, side * 0.2f, 0));
            dh.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(0, 8).addBox(-0.6f, -0.6f, 0, 1.2f, 1.2f, 3.5f, d),
                    PartPose.offsetAndRotation(0, 0, 4f, 0.3f, 0, 0));
            // sea beast gills on the cheeks
            r.addOrReplaceChild("gill_" + n, CubeListBuilder.create().texOffs(0, 0).addBox(0, -2.5f, -1.5f, 0.6f, 5f, 3f, d),
                    PartPose.offsetAndRotation(side * 4.1f, -3.5f, 0.5f, 0, side * 0.9f, 0));
            // wings: a bone and a membrane, folded by yRot
            PartDefinition w = r.addOrReplaceChild("wing_" + n, CubeListBuilder.create().texOffs(0, 0).addBox(side < 0 ? -11f : 0, -1f, -0.6f, 11f, 1.4f, 1.4f, d),
                    PartPose.offsetAndRotation(side * 1.5f, 1.5f, 2.2f, 0, 0, 0));
            w.addOrReplaceChild("membrane", CubeListBuilder.create().texOffs(0, 16).addBox(side < 0 ? -10.5f : 0.5f, 0.2f, 0f, 10f, 12f, 0.25f, d),
                    PartPose.offsetAndRotation(0, 0, 0.3f, 0, 0, side * 0.12f));
            w.addOrReplaceChild("spar", CubeListBuilder.create().texOffs(0, 8).addBox(side < 0 ? -6f : 5f, 0.2f, -0.4f, 1f, 11f, 1f, d),
                    PartPose.ZERO);
        }
        // a head fin and a spine fin for the sea beast
        r.addOrReplaceChild("fin_head", CubeListBuilder.create().texOffs(0, 0).addBox(-0.4f, -4.5f, -3f, 0.8f, 4.5f, 8f, d),
                PartPose.offsetAndRotation(0, -7.5f, 0, 0.25f, 0, 0));
        r.addOrReplaceChild("fin_back", CubeListBuilder.create().texOffs(0, 0).addBox(-0.4f, 0, 0, 0.8f, 11f, 4f, d),
                PartPose.offsetAndRotation(0, 0.5f, 2f, 0.1f, 0, 0));
        // a tail that follows the body
        PartDefinition t1 = r.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 0).addBox(-1.6f, -1.6f, 0, 3.2f, 3.2f, 6f, d),
                PartPose.offsetAndRotation(0, 11f, 2f, 0.9f, 0, 0));
        PartDefinition t2 = t1.addOrReplaceChild("t2", CubeListBuilder.create().texOffs(0, 8).addBox(-1.2f, -1.2f, 0, 2.4f, 2.4f, 6f, d),
                PartPose.offsetAndRotation(0, 0, 6f, 0.3f, 0, 0));
        t2.addOrReplaceChild("t3", CubeListBuilder.create().texOffs(0, 8).addBox(-0.7f, -0.7f, 0, 1.4f, 1.4f, 6f, d),
                PartPose.offsetAndRotation(0, 0, 6f, 0.3f, 0, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static void show(ModelPart root, boolean on, String... names) {
        for (String n : names) root.getChild(n).visible = on;
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buf, int light, AbstractClientPlayer p, float limb, float limbAmt, float pt, float age, float yaw, float pitch) {
        int f = Anims.form(p.getId());
        if (f <= 0 || f > 3 || p.isInvisible()) return;
        PlayerModel<AbstractClientPlayer> pm = getParentModel();
        // tint over the whole body
        float[] c = TINT[f];
        ps.pushPose();
        ps.scale(1.045f, 1.02f, 1.045f);
        pm.renderToBuffer(ps, buf.getBuffer(RenderType.entityTranslucent(WHITE)), light, OverlayTexture.NO_OVERLAY, c[0], c[1], c[2], c[3] * (0.8f + 0.2f * Mth.sin(age * 0.2f)));
        ps.popPose();

        boolean oni = f == 1, sea = f == 2, dragon = f == 3;
        show(root, oni, "horn_r", "horn_l");
        show(root, dragon, "dhorn_r", "dhorn_l", "wing_r", "wing_l", "tail");
        show(root, sea, "gill_r", "gill_l", "fin_head", "fin_back");
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(TEX[f]));
        int ov = OverlayTexture.NO_OVERLAY;
        // head pieces
        ps.pushPose();
        pm.head.translateAndRotate(ps);
        for (String n : new String[]{"horn_r", "horn_l", "dhorn_r", "dhorn_l", "gill_r", "gill_l", "fin_head"}) {
            ModelPart part = root.getChild(n);
            if (part.visible) part.render(ps, vc, light, ov);
        }
        ps.popPose();
        // body pieces
        ps.pushPose();
        pm.body.translateAndRotate(ps);
        boolean gl = Anims.gliding(p.getId()) || p.getAbilities().flying;
        float flap = gl ? Mth.sin(age * 0.35f) * 0.35f : Mth.sin(age * 0.08f) * 0.06f;
        float open = gl ? 0.05f : 0.85f;
        root.getChild("wing_r").yRot = open + flap;
        root.getChild("wing_l").yRot = -(open + flap);
        root.getChild("wing_r").zRot = -flap * 0.4f;
        root.getChild("wing_l").zRot = flap * 0.4f;
        root.getChild("tail").yRot = Mth.sin(age * 0.1f) * 0.25f;
        root.getChild("tail").xRot = 0.9f + Mth.sin(age * 0.07f) * 0.08f - limbAmt * 0.3f;
        for (String n : new String[]{"wing_r", "wing_l", "tail", "fin_back"}) {
            ModelPart part = root.getChild(n);
            if (part.visible) part.render(ps, vc, light, ov);
        }
        ps.popPose();
    }
}
